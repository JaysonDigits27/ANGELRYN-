package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.ModalBottomSheet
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
import com.example.data.APP_TAGLINE
import com.example.data.AiTaskKind
import com.example.data.BRAND_IDENTITY
import com.example.data.Comment
import com.example.data.DeveloperProfile
import com.example.data.detectPostLanguage
import com.example.data.badgeTier
import com.example.data.clampVideoDurationSec
import com.example.data.formatPostDateLabel
import com.example.data.isCurrentlyOnline
import com.example.data.resolvePostBodyWithMediaFallback
import com.example.data.FOUNDER_DISPLAY_CREDIT
import com.example.data.FOUNDER_NAME
import com.example.data.FOUNDER_PRIMARY_EMAIL
import com.example.data.FOUNDER_ROLE
import com.example.data.FOUNDER_USERNAME
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.data.Post
import com.example.data.PostReaction
import com.example.data.PostType
import com.example.data.ReactionType
import com.example.data.UserProfile
import com.example.data.VerifiedBadgeTier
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
import com.example.data.DirectoryWriterEntry
import com.example.data.ExternalPoetryResource
import com.example.data.HELLO_POETRY_ALLOWED_HOSTS
import com.example.data.HELLO_POETRY_QUICK_TOPICS
import com.example.data.POETRY_WEB_RESOURCES
import com.example.data.WRITER_DIRECTORY_ENTRIES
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
    val style = remember(avatarKey, displayName) {
        com.example.data.resolveAvatarStyle(avatarKey, displayName)
    }
    val bgBrush = Brush.linearGradient(listOf(style.startColor, style.endColor))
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
            } else if (!style.emoji.isNullOrBlank()) {
                Text(
                    text = style.emoji,
                    fontSize = (sizeDp * 0.50f).sp,
                    style = androidx.compose.ui.text.TextStyle(
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                    )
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

val BlueVerifiedColor = Color(0xFF1D9BF0)
val GoldBadgeBg = Color(0xFFFFF3C4)
val BlueBadgeBg = Color(0xFFE0F2FE)

@Composable
fun VerifiedBadgeIcon(
    tier: VerifiedBadgeTier,
    sizeDp: Int = 18,
    showLabel: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    if (tier == VerifiedBadgeTier.NONE) return
    val isGold = tier == VerifiedBadgeTier.GOLD
    val iconColor = if (isGold) Color(0xFFD97706) else BlueVerifiedColor
    val pillBg = if (isGold) GoldBadgeBg else BlueBadgeBg
    val pillBorder = if (isGold) LiteraryGold else BlueVerifiedColor.copy(alpha = 0.6f)
    val labelText = if (isGold) "Founder" else "Verified"

    if (showLabel) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .testTag(if (isGold) "founder_gold_badge_pill" else "blue_verified_badge_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isGold) Icons.Default.WorkspacePremium else Icons.Default.Verified,
                    contentDescription = if (isGold) "Founder Gold Verified Badge" else "Blue Verified Badge",
                    tint = iconColor,
                    modifier = Modifier.size(sizeDp.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isGold) Color(0xFF92400E) else Color(0xFF0369A1)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isGold) LiteraryGold.copy(alpha = 0.22f) else BlueVerifiedColor.copy(alpha = 0.14f))
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(2.dp)
                .testTag(if (isGold) "founder_gold_badge_icon" else "blue_verified_badge_icon"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isGold) Icons.Default.WorkspacePremium else Icons.Default.Verified,
                contentDescription = if (isGold) "Official Founder Gold Verified Badge" else "Blue Verified Badge",
                tint = iconColor,
                modifier = Modifier.size(sizeDp.dp)
            )
        }
    }
}

@Composable
fun FounderOfficialBadgeDialog(
    developerProfile: DeveloperProfile,
    founderAvatarData: String? = null,
    onOpenFullDeveloperProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerifiedBadgeIcon(tier = VerifiedBadgeTier.GOLD, sizeDp = 24)
                Column {
                    Text(
                        text = "OFFICIAL FOUNDER SEAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFB45309),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ANGELRYN • $BRAND_IDENTITY",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GoldBadgeBg.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, LiteraryGold)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WriterAvatar(
                            displayName = developerProfile.name.ifBlank { FOUNDER_NAME },
                            avatarKey = "sampaguita_gold",
                            avatarData = founderAvatarData ?: developerProfile.avatarData,
                            sizeDp = 58
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = FOUNDER_NAME,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavy
                            )
                            Text(
                                text = "Username: $FOUNDER_USERNAME",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = FOUNDER_ROLE,
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepNavy
                            )
                        }
                    }
                }

                Text(
                    text = "Official Origin: $BRAND_IDENTITY • Verified Founder Seal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Official ANGELRYN Identity: \"$APP_TAGLINE\" — ${developerProfile.aboutAngelryn}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Developer Info (${developerProfile.origin}): ${developerProfile.shortBio}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "This permanent Gold Verification Badge belongs exclusively to the official founder & publisher account.",
                    style = MaterialTheme.typography.labelSmall,
                    fontStyle = FontStyle.Italic,
                    color = Color(0xFF92400E)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenFullDeveloperProfile()
                },
                colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy)
            ) {
                Text("View Full Founder Story")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun BlueVerifiedInfoDialog(
    displayName: String,
    username: String,
    onOpenVerificationCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerifiedBadgeIcon(tier = VerifiedBadgeTier.BLUE, sizeDp = 22)
                Text("Blue Verified Account", style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "$displayName (@$username) holds an official ANGELRYN Blue Verified Badge.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Blue Badges are unlocked for recognized ANGELRYN writers and manually confirmed by the Founder after ₱49 GCash/StaPay review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenVerificationCenter()
                },
                modifier = Modifier.testTag("blue_verified_dialog_open_center")
            ) {
                Text("Open Verification Center")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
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
    val isSticky = backgroundKey.startsWith("sticky_")
    val stickyPreset = if (isSticky) {
        com.example.data.NoteColorPreset.fromRaw(backgroundKey.removePrefix("sticky_"))
    } else null
    val isLightBg = if (stickyPreset != null) {
        com.example.data.isLightArgb(stickyPreset.bgHex)
    } else {
        backgroundKey == "lavender_mist" || backgroundKey == "warm_parchment"
    }
    val contentColor = when {
        stickyPreset != null -> Color(stickyPreset.inkHex)
        isLightBg -> DeepNavy
        else -> PureWhite
    }
    val accentColor = when {
        stickyPreset != null -> Color(stickyPreset.accentHex)
        isLightBg -> LavenderAccent
        else -> Color(0xFFD5C9FF)
    }

    val bgBrush = when {
        stickyPreset != null -> Brush.linearGradient(
            listOf(Color(stickyPreset.bgHex), Color(stickyPreset.bgHex).copy(alpha = 0.92f))
        )
        backgroundKey == "lavender_mist" -> Brush.linearGradient(listOf(Color(0xFFEDE8FF), Color(0xFFD4C6FA)))
        backgroundKey == "warm_parchment" -> Brush.linearGradient(listOf(Color(0xFFFAF5EA), Color(0xFFEDE3CE)))
        backgroundKey == "twilight_plum" -> Brush.linearGradient(listOf(Color(0xFF1F163D), Color(0xFF422C73)))
        else -> Brush.linearGradient(listOf(Color(0xFF0A1630), Color(0xFF1C3566)))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isSticky) 14.dp else 18.dp))
            .background(bgBrush)
    ) {
        if (isSticky) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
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
                text = if (isSticky) "ANGELRYN • STICKY NOTE" else "ANGELRYN • QUOTE STUDIO",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                letterSpacing = 1.6.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (isSticky) quoteText else "“$quoteText”",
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
    authorAvatarKey: String? = null,
    authorAvatarData: String? = null,
    authorBadgeTier: VerifiedBadgeTier = VerifiedBadgeTier.NONE,
    originalAuthor: UserProfile? = null,
    originalPostTimestamp: com.google.firebase.Timestamp? = null,
    onBadgeClick: ((VerifiedBadgeTier) -> Unit)? = null,
    onAuthorClick: (String) -> Unit,
    onFollowAuthor: (() -> Unit)? = null,
    onCopyText: (() -> Unit)? = null,
    onReact: (ReactionType) -> Unit,
    onReactionsClick: (() -> Unit)? = null,
    onCommentClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
    onRepostClick: (() -> Unit)? = null,
    onReportClick: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    onChangeVisibility: ((String) -> Unit)? = null,
    onReadFullClick: (() -> Unit)? = null,
    onWatchReelClick: (() -> Unit)? = null,
    onTranslateClick: (() -> Unit)? = null,
    onSaveToCollectionClick: (() -> Unit)? = null,
    onPlayBrickGame: ((com.example.games.BrickGameType) -> Unit)? = null,
    onOpenQuizRoom: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val postType = PostType.fromRaw(post.postType)
    val decodedImage = MediaUtils.rememberBase64Bitmap(post.mediaData)
    var showReactionBar by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEngagementSummary by remember { mutableStateOf(false) }
    val reactionScale by animateFloatAsState(
        targetValue = if (userReaction != null) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "post_reaction_scale"
    )
    val isPrivate = post.visibility == "PRIVATE"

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
                    avatarKey = com.example.data.resolveLiveAvatarKey(authorAvatarKey, post.authorAvatarKey),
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
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (authorBadgeTier != VerifiedBadgeTier.NONE) {
                            Spacer(modifier = Modifier.width(5.dp))
                            VerifiedBadgeIcon(
                                tier = authorBadgeTier,
                                sizeDp = 15,
                                onClick = onBadgeClick?.let { handler -> { handler(authorBadgeTier) } }
                            )
                        }
                        if (post.featured) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Featured",
                                tint = LiteraryGold,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    val detectedLang = remember(post.title, post.body) {
                        detectPostLanguage("${post.title} ${post.body}")
                    }
                    Text(
                        text = "@${post.authorUsername} • ${post.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatPostDateLabel(post.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("post_datetime_${post.id}")
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = "${detectedLang.flag} ${detectedLang.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                if (post.authorId != currentUserId && !isFollowingAuthor && onFollowAuthor != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onFollowAuthor() }
                    ) {
                        Text(
                            text = "+ Follow",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = when {
                            isPrivate -> "🔒 Private"
                            post.visibility.equals("FOLLOWERS", ignoreCase = true) -> "👥 Friends"
                            !post.repostedFromPostId.isNullOrBlank() -> "↻ Repost"
                            else -> postType.label
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_more_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Post options"
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        if (post.authorId == currentUserId) {
                            if (onEditClick != null) {
                                DropdownMenuItem(
                                    text = { Text("Edit Post") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onEditClick()
                                    }
                                )
                            }
                            if (onChangeVisibility != null) {
                                val currentVis = post.visibility.uppercase()
                                listOf(
                                    Triple("PUBLIC", "Public (Everyone)", Icons.Default.Public),
                                    Triple("FOLLOWERS", "Friends Only", Icons.Default.People),
                                    Triple("PRIVATE", "Private (Only Me)", Icons.Default.Lock)
                                ).filter { it.first != currentVis }.forEach { (visKey, visLabel, visIcon) ->
                                    DropdownMenuItem(
                                        text = { Text("Set to $visLabel") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = visIcon,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onChangeVisibility(visKey)
                                        }
                                    )
                                }
                            }
                            if (onDeleteClick != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Delete Post",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        } else {
                            if (onFollowAuthor != null) {
                                DropdownMenuItem(
                                    text = { Text(if (isFollowingAuthor) "Unfollow Author" else "Follow Author") },
                                    onClick = {
                                        showMoreMenu = false
                                        onFollowAuthor()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text("Report Post", color = MaterialTheme.colorScheme.error)
                                        Text(
                                            "Violence, Scam, Spam & more",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Flag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onReportClick()
                                }
                            )
                        }
                        if (onSaveToCollectionClick != null) {
                            DropdownMenuItem(
                                text = { Text("Save to Collection") },
                                leadingIcon = { Icon(Icons.Default.BookmarkBorder, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    onSaveToCollectionClick()
                                }
                            )
                        }
                        if (onTranslateClick != null) {
                            DropdownMenuItem(
                                text = { Text("Translate Poem") },
                                leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.AutoAwesome, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    onTranslateClick()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Copy Text") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                val copyBlock = buildString {
                                    if (post.title.isNotBlank()) append("${post.title}\n\n")
                                    append(post.body)
                                    append("\n\n— ${post.authorName} on ANGELRYN")
                                }
                                clipboard.setText(AnnotatedString(copyBlock))
                                onCopyText?.invoke()
                            }
                        )
                    }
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

            val isRepost = !post.repostedFromPostId.isNullOrBlank()
            if (isRepost) {
                val hasCustomCaption = post.body.isNotBlank() && !post.body.startsWith("Reposted from @")
                if (hasCustomCaption) {
                    Text(
                        text = post.body,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                val origName = originalAuthor?.displayName?.takeIf { it.isNotBlank() }
                    ?: post.repostedFromAuthorName.ifBlank { "Writer" }
                val origUsername = originalAuthor?.username?.takeIf { it.isNotBlank() }
                    ?: post.repostedFromAuthorUsername.ifBlank { "writer" }
                val origAvatarKey = originalAuthor?.avatarKey.orEmpty().ifBlank { "quill_navy" }
                val origAvatarData = originalAuthor?.avatarData
                val origBadgeTier = originalAuthor?.badgeTier() ?: VerifiedBadgeTier.NONE

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Original post author's profile header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (post.repostedFromAuthorId.isNotBlank()) {
                                        Modifier.clickable { onAuthorClick(post.repostedFromAuthorId) }
                                    } else Modifier
                                )
                                .testTag("repost_original_author_${post.id}")
                        ) {
                            WriterAvatar(
                                displayName = origName,
                                avatarKey = origAvatarKey,
                                avatarData = origAvatarData,
                                sizeDp = 34,
                                isOnline = originalAuthor?.isCurrentlyOnline() == true
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = origName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (origBadgeTier != VerifiedBadgeTier.NONE) {
                                        Spacer(Modifier.width(4.dp))
                                        VerifiedBadgeIcon(tier = origBadgeTier, sizeDp = 13)
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("@$origUsername")
                                        if (originalPostTimestamp != null) {
                                            append(" • ${formatPostDateLabel(originalPostTimestamp)}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = "Original post",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Original",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Original post content
                        if (postType == PostType.QUOTE_CARD) {
                            QuoteCardVisual(
                                quoteText = post.repostedFromBody.ifBlank { post.body },
                                authorName = origName,
                                backgroundKey = post.quoteBackground,
                                fontStyleKey = post.quoteFontStyle
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (onReadFullClick != null) Modifier.clickable { onReadFullClick() } else Modifier
                                    )
                            ) {
                                if (post.repostedFromTitle.isNotBlank()) {
                                    Text(
                                        text = post.repostedFromTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                val origText = post.repostedFromBody.ifBlank { post.body }
                                Text(
                                    text = origText,
                                    fontFamily = LoraSerifFamily,
                                    fontSize = 14.5.sp,
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = if (onReadFullClick != null) 6 else Int.MAX_VALUE,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else if (postType == PostType.QUOTE_CARD) {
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

            val brickGame = remember(post.id, post.gameType, post.category, post.title, post.body) {
                com.example.ui.screens.resolvePostBrickGame(post)
            }
            if (brickGame != null && onPlayBrickGame != null) {
                Spacer(modifier = Modifier.height(12.dp))
                com.example.ui.screens.BrickFeedResultCard(
                    post = post,
                    gameType = brickGame,
                    onPlayGame = onPlayBrickGame
                )
            }

            val parsedQuizLink = remember(post.id, post.title, post.body) {
                com.example.data.parseQuizShareMessage("${post.title}\n${post.body}")
            }
            if (parsedQuizLink != null && onOpenQuizRoom != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenQuizRoom(parsedQuizLink.roomId) }
                        .testTag("post_quiz_invite_card_${parsedQuizLink.roomId}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🏆 Join 2D Quiz Race",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Room ID: ${parsedQuizLink.roomId} • Tap to enter Lobby",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Join",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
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
                                text = if (post.videoDurationSec > 0L) "▶ REEL • ${post.videoDurationSec.formatMmSs()}" else "▶ REEL",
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
                                    text = if (post.videoDurationSec > 0L) "Duration ${post.videoDurationSec.formatMmSs()} • Tap to watch in Reels" else "Tap to watch video",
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

            AnimatedVisibility(
                visible = showReactionBar,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 3.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReactionType.feedPickerReactions.forEach { r ->
                                val isSelected = userReaction == r.name
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            onReact(r)
                                            showReactionBar = false
                                        }
                                        .testTag("reaction_pick_${r.name}_${post.id}")
                                ) {
                                    Text(
                                        text = "${r.emoji} ${r.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(ReactionType.INSPIRED, ReactionType.TEARS, ReactionType.APPLAUSE).forEach { r ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (userReaction == r.name) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        onReact(r)
                                        showReactionBar = false
                                    }
                            ) {
                                Text(
                                    text = "${r.emoji} ${r.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            val displayReactionCount = if (post.likesCount == 0L && userReaction != null) 1L else post.likesCount
            val hasEngagement = displayReactionCount > 0L || post.commentsCount > 0L || post.sharesCount > 0L || post.viewsCount > 0L
            if (hasEngagement) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (displayReactionCount > 0L && onReactionsClick != null) {
                                onReactionsClick()
                            } else {
                                showEngagementSummary = true
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("post_engagement_summary_${post.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeEmoji = userReaction?.let { ReactionType.fromRaw(it).emoji } ?: "❤️"
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = if (displayReactionCount > 0L) {
                                "$activeEmoji $displayReactionCount like${if (displayReactionCount == 1L) "" else "s"} / reaction${if (displayReactionCount == 1L) "" else "s"}"
                            } else {
                                "🤍 0 reactions"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (displayReactionCount > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (displayReactionCount > 0L && onReactionsClick != null) {
                            Text(
                                text = "• See who",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (post.viewsCount > 0L) {
                        Text(
                            text = "${post.viewsCount} view${if (post.viewsCount == 1L) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeReaction = userReaction?.let { ReactionType.fromRaw(it) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (activeReaction != null) RosePoetry.copy(alpha = 0.12f) else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onReact(activeReaction ?: ReactionType.HEART) }
                            .testTag("post_react_button_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeReaction != null) {
                                Text(
                                    text = activeReaction.emoji,
                                    fontSize = 16.sp,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = reactionScale
                                        scaleY = reactionScale
                                    }
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.FavoriteBorder,
                                    contentDescription = "React to post",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = buildString {
                                    append(activeReaction?.label ?: "Like")
                                    if (displayReactionCount > 0L) {
                                        append(" • $displayReactionCount")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (displayReactionCount > 0L) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (activeReaction != null) RosePoetry else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showReactionBar = !showReactionBar }
                            .testTag("post_reaction_picker_toggle_${post.id}")
                    ) {
                        Text(
                            text = if (showReactionBar) "Close" else "Mood+",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
                }

                if (showEngagementSummary) {
                    AlertDialog(
                        onDismissRequest = { showEngagementSummary = false },
                        title = { Text("Post Activity", style = MaterialTheme.typography.titleLarge) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Real recorded totals for this post:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("Reactions: ${post.likesCount}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Comments: ${post.commentsCount}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Reposts & Shares: ${post.sharesCount}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Views: ${post.viewsCount}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                if (activeReaction != null) {
                                    Text(
                                        text = "Your reaction: ${activeReaction.emoji} ${activeReaction.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showEngagementSummary = false }) { Text("Close") }
                        }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onCommentClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${post.commentsCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (onRepostClick != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onRepostClick() }
                            .testTag("post_repost_button_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = "Repost post",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            if (post.sharesCount > 0) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${post.sharesCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onBookmarkClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark poem",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { showShareMenu = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_share_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share or repost",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showShareMenu,
                        onDismissRequest = { showShareMenu = false }
                    ) {
                        if (onRepostClick != null) {
                            DropdownMenuItem(
                                text = { Text("Repost to Feed") },
                                leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null) },
                                onClick = {
                                    showShareMenu = false
                                    onRepostClick()
                                },
                                modifier = Modifier.testTag("share_menu_repost_${post.id}")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Share Outside App") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = {
                                showShareMenu = false
                                onShareClick()
                                val origAuthorLabel = if (!post.repostedFromPostId.isNullOrBlank()) {
                                    post.repostedFromAuthorName.ifBlank { post.authorName }
                                } else {
                                    post.authorName
                                }
                                val origTitle = if (!post.repostedFromPostId.isNullOrBlank()) {
                                    post.repostedFromTitle.ifBlank { "ANGELRYN Verse" }
                                } else {
                                    post.title.ifBlank { "ANGELRYN Verse" }
                                }
                                val origBody = if (!post.repostedFromPostId.isNullOrBlank()) {
                                    post.repostedFromBody.ifBlank { post.body }
                                } else {
                                    post.body
                                }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "$origTitle\n\n$origBody\n\n— $origAuthorLabel on ANGELRYN"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                            },
                            modifier = Modifier.testTag("share_menu_external_${post.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Text") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                showShareMenu = false
                                val copyBlock = buildString {
                                    val t = if (!post.repostedFromPostId.isNullOrBlank()) post.repostedFromTitle else post.title
                                    val b = if (!post.repostedFromPostId.isNullOrBlank()) post.repostedFromBody.ifBlank { post.body } else post.body
                                    val a = if (!post.repostedFromPostId.isNullOrBlank()) post.repostedFromAuthorName.ifBlank { post.authorName } else post.authorName
                                    if (t.isNotBlank()) append("$t\n\n")
                                    append(b)
                                    append("\n\n— $a on ANGELRYN")
                                }
                                clipboard.setText(AnnotatedString(copyBlock))
                                onCopyText?.invoke()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && onDeleteClick != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Post?") },
            text = {
                Text("Are you sure you want to permanently delete \"${post.title.ifBlank { postType.label }}\"? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_post_${post.id}")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostReactionsBottomSheet(
    post: Post,
    reactions: List<PostReaction>,
    writersById: Map<String, UserProfile> = emptyMap(),
    onDismiss: () -> Unit,
    onUserClick: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    val groupedCounts = remember(reactions) {
        reactions.groupingBy { ReactionType.fromRaw(it.reactionType).name }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }
    val filtered = remember(reactions, selectedFilter) {
        if (selectedFilter == "ALL") reactions
        else reactions.filter { ReactionType.fromRaw(it.reactionType).name == selectedFilter }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reactions",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${post.likesCount.coerceAtLeast(reactions.size.toLong())} total reaction${if (post.likesCount == 1L && reactions.size <= 1) "" else "s"} • Tap a name to visit profile",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close reactions")
                }
            }

            if (groupedCounts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == "ALL",
                        onClick = { selectedFilter = "ALL" },
                        label = { Text("All (${reactions.size})") },
                        modifier = Modifier.testTag("reaction_filter_ALL")
                    )
                    groupedCounts.forEach { (typeKey, count) ->
                        val rt = ReactionType.fromRaw(typeKey)
                        FilterChip(
                            selected = selectedFilter == typeKey,
                            onClick = { selectedFilter = typeKey },
                            label = { Text("${rt.emoji} $count") },
                            modifier = Modifier.testTag("reaction_filter_$typeKey")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (post.likesCount > 0L) {
                            "Earlier reactions were counted before reaction profiles were enabled. New reactions will appear right here with clickable accounts."
                        } else {
                            "No reactions yet on this post."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { "rx_${it.userId.ifBlank { it.id }}" }) { item ->
                        val profile = writersById[item.userId]
                        val displayName = profile?.displayName?.ifBlank { item.userName } ?: item.userName.ifBlank { "Writer" }
                        val username = profile?.username?.ifBlank { item.userUsername } ?: item.userUsername.ifBlank { "writer" }
                        val rt = ReactionType.fromRaw(item.reactionType)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.userId.isNotBlank()) {
                                    onDismiss()
                                    onUserClick(item.userId)
                                }
                                .testTag("reaction_user_row_${item.userId}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box {
                                    WriterAvatar(
                                        displayName = displayName,
                                        avatarKey = com.example.data.resolveLiveAvatarKey(profile?.avatarKey, item.userAvatarKey),
                                        avatarData = com.example.data.resolveLiveAvatarData(
                                            hasLiveProfile = profile != null,
                                            liveAvatarData = profile?.avatarData,
                                            snapshotAvatarData = item.userAvatarData
                                        ),
                                        sizeDp = 42
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(20.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(rt.emoji, fontSize = 11.sp)
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@$username • ${rt.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "View",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
            if (post.likesCount > reactions.size.toLong() && reactions.isNotEmpty()) {
                Text(
                    text = "Showing ${reactions.size} of ${post.likesCount} reactions (older likes don't store profiles).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    comments: List<Comment>,
    highlightedCommentId: String? = null,
    writersById: Map<String, UserProfile> = emptyMap(),
    currentUserId: String = "",
    onAuthorClick: (String) -> Unit = {},
    onDeleteComment: ((Comment) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSendComment: (String, String?, String?) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<Comment?>(null) }
    var replyingRootId by remember { mutableStateOf<String?>(null) }
    val expandedThreadIds = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    val listState = rememberLazyListState()

    val rootComments = remember(comments) {
        val allIds = comments.map { it.id }.toSet()
        comments
            .filter { it.parentCommentId.isNullOrBlank() || it.parentCommentId !in allIds }
            .distinctBy { it.id }
            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
    }
    val repliesByRoot = remember(comments, rootComments) {
        val rootSet = rootComments.map { it.id }.toSet()
        val parentMap = comments.associate { it.id to it.parentCommentId }
        fun findRoot(comment: Comment): String {
            var cur: String? = comment.parentCommentId
            var guard = 0
            while (!cur.isNullOrBlank() && guard < 10) {
                if (cur in rootSet) return cur
                cur = parentMap[cur]
                guard++
            }
            return comment.parentCommentId.orEmpty()
        }
        comments
            .filter { it.id !in rootSet && !it.parentCommentId.isNullOrBlank() }
            .distinctBy { it.id }
            .groupBy { findRoot(it) }
            .mapValues { (_, list) -> list.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE } }
    }

    LaunchedEffect(highlightedCommentId, rootComments.size, repliesByRoot.size) {
        if (!highlightedCommentId.isNullOrBlank() && rootComments.isNotEmpty()) {
            val rootIdx = rootComments.indexOfFirst { root ->
                root.id == highlightedCommentId ||
                    repliesByRoot[root.id].orEmpty().any { it.id == highlightedCommentId }
            }
            if (rootIdx >= 0) {
                val targetRoot = rootComments[rootIdx]
                expandedThreadIds[targetRoot.id] = true
                listState.animateScrollToItem(rootIdx)
            }
        }
    }

    fun startReply(comment: Comment, rootId: String) {
        replyingTo = comment
        replyingRootId = rootId
        val firstTag = "@${comment.authorName.substringBefore(' ').ifBlank { comment.authorUsername }} "
        if (!draft.startsWith("@")) {
            draft = firstTag
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Comments (${comments.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any profile to visit • Tap Reply to chat in a thread",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close comments")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (rootComments.isEmpty()) {
                Text(
                    text = "Be the first reader to leave a thoughtful reflection.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 390.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(rootComments, key = { it.id }) { root ->
                        val threadReplies = repliesByRoot[root.id].orEmpty()
                        val showAllReplies = expandedThreadIds[root.id] == true || threadReplies.size <= 2
                        val visibleReplies = if (showAllReplies) threadReplies else threadReplies.takeLast(2)
                        val hiddenCount = (threadReplies.size - visibleReplies.size).coerceAtLeast(0)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreadedCommentItem(
                                comment = root,
                                isReply = false,
                                isHighlighted = !highlightedCommentId.isNullOrBlank() && root.id == highlightedCommentId,
                                writerProfile = writersById[root.authorId],
                                canDelete = onDeleteComment != null && (root.authorId == currentUserId || post.authorId == currentUserId),
                                onProfileClick = {
                                    if (root.authorId.isNotBlank()) {
                                        onDismiss()
                                        onAuthorClick(root.authorId)
                                    }
                                },
                                onReplyClick = { startReply(root, root.id) },
                                onDeleteClick = { onDeleteComment?.invoke(root) }
                            )

                            if (threadReplies.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp)
                                ) {
                                    // Subtle vertical thread connector line
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .heightIn(min = 28.dp)
                                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (hiddenCount > 0) {
                                            Text(
                                                text = "View $hiddenCount earlier repl${if (hiddenCount == 1) "y" else "ies"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { expandedThreadIds[root.id] = true }
                                                    .padding(vertical = 4.dp)
                                            )
                                        }
                                        visibleReplies.forEach { reply ->
                                            ThreadedCommentItem(
                                                comment = reply,
                                                isReply = true,
                                                isHighlighted = !highlightedCommentId.isNullOrBlank() && reply.id == highlightedCommentId,
                                                writerProfile = writersById[reply.authorId],
                                                canDelete = onDeleteComment != null && (reply.authorId == currentUserId || post.authorId == currentUserId),
                                                onProfileClick = {
                                                    if (reply.authorId.isNotBlank()) {
                                                        onDismiss()
                                                        onAuthorClick(reply.authorId)
                                                    }
                                                },
                                                onReplyClick = { startReply(reply, root.id) },
                                                onDeleteClick = { onDeleteComment?.invoke(reply) }
                                            )
                                        }
                                        if (threadReplies.size > 2 && showAllReplies) {
                                            Text(
                                                text = "Hide earlier replies",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .clickable { expandedThreadIds[root.id] = false }
                                                    .padding(vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            replyingTo?.let { target ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Replying to ${target.authorName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = {
                                replyingTo = null
                                replyingRootId = null
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            if (replyingTo != null) "Write a reply to ${replyingTo?.authorName}..."
                            else "Write a comment..."
                        )
                    },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_draft_input"),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val trimmed = draft.trim()
                        if (trimmed.isNotEmpty()) {
                            val targetParentId = replyingRootId ?: replyingTo?.id
                            onSendComment(trimmed, targetParentId, replyingTo?.authorId)
                            draft = ""
                            replyingTo = null
                            replyingRootId = null
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("comment_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Post comment",
                        tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ThreadedCommentItem(
    comment: Comment,
    isReply: Boolean,
    isHighlighted: Boolean,
    writerProfile: UserProfile?,
    canDelete: Boolean,
    onProfileClick: () -> Unit,
    onReplyClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val displayName = writerProfile?.displayName?.ifBlank { comment.authorName } ?: comment.authorName.ifBlank { "Reader" }
    val avatarKey = com.example.data.resolveLiveAvatarKey(writerProfile?.avatarKey, comment.authorAvatarKey)
    val avatarData = com.example.data.resolveLiveAvatarData(
        hasLiveProfile = writerProfile != null,
        liveAvatarData = writerProfile?.avatarData,
        snapshotAvatarData = comment.authorAvatarData
    )
    val mentionColor = MaterialTheme.colorScheme.primary

    val formattedBody = remember(comment.body, mentionColor) {
        buildAnnotatedString {
            val regex = Regex("""(@[A-Za-z0-9_]+)""")
            var lastIdx = 0
            regex.findAll(comment.body).forEach { match ->
                append(comment.body.substring(lastIdx, match.range.first))
                withStyle(SpanStyle(color = mentionColor, fontWeight = FontWeight.SemiBold)) {
                    append(match.value)
                }
                lastIdx = match.range.last + 1
            }
            if (lastIdx < comment.body.length) {
                append(comment.body.substring(lastIdx))
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .clickable { onProfileClick() }
        ) {
            WriterAvatar(
                displayName = displayName,
                avatarKey = avatarKey,
                avatarData = avatarData,
                sizeDp = if (isReply) 28 else 36
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isHighlighted) {
                    LavenderAccent.copy(alpha = 0.22f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isReply) 0.72f else 0.92f)
                },
                border = if (isHighlighted) BorderStroke(1.5.dp, LavenderAccent) else null
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (isHighlighted) {
                        Text(
                            text = "★ Highlighted comment",
                            style = MaterialTheme.typography.labelSmall,
                            color = LavenderAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable { onProfileClick() }
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formattedBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Row(
                modifier = Modifier.padding(start = 8.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = comment.createdAt.relativeTimeLabel(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Reply",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onReplyClick() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("comment_reply_${comment.id}")
                )
                if (canDelete) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onDeleteClick() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

val REPORT_REASON_OPTIONS: List<String> = listOf(
    "Violence or dangerous threats",
    "Scam, fraud, or fake giveaway",
    "Harassment or bullying",
    "Hate speech or discrimination",
    "Nudity or inappropriate content",
    "Spam or misleading promotion",
    "False information",
    "Plagiarism or copyright violation",
    "Impersonation / fake account",
    "Other"
)

@Composable
fun ReportDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var selectedReason by remember { mutableStateOf(REPORT_REASON_OPTIONS.first()) }
    var customDetails by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report $targetLabel") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Help keep ANGELRYN safe. Select a reason for reporting this content.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                REPORT_REASON_OPTIONS.forEach { reason ->
                    val isSelected = selectedReason == reason
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedReason = reason },
                        label = {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_reason_${reason.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')}")
                    )
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = customDetails,
                    onValueChange = { if (it.length <= 500) customDetails = it },
                    label = { Text("Additional details (optional)") },
                    placeholder = { Text("Explain what happened...") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combined = if (customDetails.isNotBlank()) "$selectedReason: ${customDetails.trim()}" else selectedReason
                    onSubmit(combined)
                },
                modifier = Modifier.testTag("submit_report_button")
            ) {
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
    currentUserId: String = "",
    initialPostType: PostType = PostType.POEM,
    initialTitle: String = "",
    initialBody: String = "",
    initialAiAssisted: Boolean = false,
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
        quoteBackground: String,
        quoteFontStyle: String,
        mediaType: String,
        mediaData: String?,
        mediaUri: String?,
        videoDurationSec: Long,
        bookTitle: String?,
        aiAssisted: Boolean,
        visibility: String,
        onResult: (Result<String>) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val savedDraft = remember(currentUserId, initialTitle, initialBody, initialChallengeId) {
        if (initialTitle.isBlank() && initialBody.isBlank() && initialChallengeId == null) {
            PoemDraftStore.load(context, currentUserId)
        } else null
    }

    var postType by remember {
        mutableStateOf(
            savedDraft?.postTypeName?.let { name -> PostType.entries.firstOrNull { it.name == name } }
                ?: initialPostType
        )
    }
    var category by remember {
        mutableStateOf(
            savedDraft?.category?.takeIf { it.isNotBlank() && it in categories }
                ?: categories.firstOrNull()
                ?: "Love Poems"
        )
    }
    var title by remember(initialTitle) {
        mutableStateOf(if (initialTitle.isNotBlank()) initialTitle else savedDraft?.title.orEmpty())
    }
    var body by remember(initialBody) {
        mutableStateOf(if (initialBody.isNotBlank()) initialBody else savedDraft?.body.orEmpty())
    }
    var hashtagsInput by remember {
        mutableStateOf(savedDraft?.hashtags?.ifBlank { "#ANGELRYN #Poetry" } ?: "#ANGELRYN #Poetry")
    }
    var quoteBackground by remember { mutableStateOf(savedDraft?.quoteBackground?.ifBlank { "midnight_navy" } ?: "midnight_navy") }
    var quoteFontStyle by remember { mutableStateOf(savedDraft?.quoteFontStyle?.ifBlank { "SERIF" } ?: "SERIF") }
    var bookTitle by remember { mutableStateOf("") }
    var aiAssisted by remember(initialAiAssisted) { mutableStateOf(initialAiAssisted) }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var pickedMediaType by remember { mutableStateOf("NONE") }
    var pickedMediaData by remember { mutableStateOf<String?>(null) }
    var pickedVideoUri by remember { mutableStateOf<String?>(null) }
    var pickedVideoDurationSec by remember { mutableStateOf(0L) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var showAiPanel by remember { mutableStateOf(false) }
    var selectedAiTask by remember { mutableStateOf(AiTaskKind.IMPROVE_GRAMMAR) }
    var translateLang by remember { mutableStateOf("Tagalog") }
    var previousBodyBeforeAi by remember { mutableStateOf<String?>(null) }
    var previousTitleBeforeAi by remember { mutableStateOf<String?>(null) }
    var publishError by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(postType, category, title, body, hashtagsInput, quoteBackground, quoteFontStyle, initialChallengeId) {
        if (initialChallengeId == null && (title.isNotBlank() || body.isNotBlank())) {
            PoemDraftStore.save(
                context,
                currentUserId,
                SavedPoemDraft(
                    postTypeName = postType.name,
                    category = category,
                    title = title,
                    body = body,
                    hashtags = hashtagsInput,
                    quoteBackground = quoteBackground,
                    quoteFontStyle = quoteFontStyle
                )
            )
        }
    }

    val wordCount = remember(body) {
        body.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }
    val lineCount = remember(body) {
        if (body.isBlank()) 0 else body.lines().count { it.isNotBlank() }
    }
    val stanzaCount = remember(body) {
        if (body.isBlank()) 0 else body.trim().split(Regex("\\n\\s*\\n+")).count { it.isNotBlank() }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                publishError = null
                val base64 = MediaUtils.uriToCompressedBase64(context, uri)
                if (base64 != null) {
                    if (base64.length > 640_000) {
                        publishError = "Selected photo is too large. Please pick a smaller image."
                    } else {
                        pickedMediaType = "IMAGE"
                        pickedMediaData = base64
                        pickedVideoUri = null
                        pickedVideoDurationSec = 0L
                    }
                } else {
                    publishError = "Could not load selected photo. Please try another."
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
                publishError = null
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

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState
    ) {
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
                Column(modifier = Modifier.weight(1f)) {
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
                    } else if (savedDraft != null) {
                        Text(
                            text = "Draft restored automatically",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess
                        )
                    }
                }
                if ((title.isNotBlank() || body.isNotBlank()) && !isSubmitting) {
                    TextButton(
                        onClick = {
                            title = ""
                            body = ""
                            hashtagsInput = "#ANGELRYN #Poetry"
                            aiAssisted = false
                            previousBodyBeforeAi = null
                            previousTitleBeforeAi = null
                            publishError = null
                            PoemDraftStore.clear(context, currentUserId)
                            statusNotice = "Draft cleared."
                        },
                        modifier = Modifier.testTag("composer_clear_draft_button")
                    ) {
                        Text("Clear")
                    }
                }
                IconButton(onClick = { if (!isSubmitting) onDismiss() }) {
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
                onValueChange = { if (it.length <= 160) title = it },
                label = { Text("Title (optional for quotes/thoughts)") },
                supportingText = { Text("${title.length}/160") },
                modifier = Modifier.fillMaxWidth().testTag("composer_title_input"),
                singleLine = true
            )

            if (postType == PostType.BOOK_REC) {
                OutlinedTextField(
                    value = bookTitle,
                    onValueChange = { if (it.length <= 160) bookTitle = it },
                    label = { Text("Recommended Book Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = body,
                onValueChange = {
                    if (it.length <= 10_000) {
                        body = it
                        publishError = null
                    }
                },
                label = {
                    Text(
                        when (postType) {
                            PostType.VIDEO -> "Spoken poetry verse / reel caption..."
                            PostType.POEM -> "Write your poem here (use blank lines between stanzas)..."
                            else -> "Pour your words here..."
                        }
                    )
                },
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$wordCount words • $lineCount lines • $stanzaCount stanzas")
                        Text("${body.length}/10000")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
                    .testTag("composer_body_input"),
                maxLines = 14
            )

            if (body.isNotBlank() && (postType == PostType.POEM || postType == PostType.QUOTE || postType == PostType.CHALLENGE_ENTRY)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = {
                            body = formatPoemStanzas(body)
                            statusNotice = "Stanza spacing cleaned."
                        },
                        label = { Text("Clean Stanzas") },
                        modifier = Modifier.testTag("composer_clean_stanzas_button")
                    )
                    listOf("SERIF" to "Serif", "SANS" to "Modern", "CURSIVE" to "Script").forEach { (key, label) ->
                        FilterChip(
                            selected = quoteFontStyle == key,
                            onClick = { quoteFontStyle = key },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Style:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(
                        "midnight_navy" to "Midnight",
                        "lavender_twilight" to "Twilight",
                        "rose_dusk" to "Rose Dusk",
                        "warm_parchment" to "Parchment",
                        "ocean_mist" to "Ocean"
                    ).forEach { (bgKey, bgLabel) ->
                        FilterChip(
                            selected = quoteBackground == bgKey,
                            onClick = { quoteBackground = bgKey },
                            label = { Text(bgLabel) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = hashtagsInput,
                onValueChange = { if (it.length <= 240) hashtagsInput = it },
                label = { Text("Hashtags (space or comma separated)") },
                modifier = Modifier.fillMaxWidth().testTag("composer_hashtags_input"),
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
                    modifier = Modifier.weight(1f).testTag("composer_toggle_ai_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("AI Angel")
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
                                        "Duration ${pickedVideoDurationSec.formatMmSs()} (no cap up to 24h)"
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
                PostComposerAiPanel(
                    selectedAiTask = selectedAiTask,
                    translateLang = translateLang,
                    aiState = aiState,
                    canUndoAi = previousBodyBeforeAi != null || previousTitleBeforeAi != null,
                    hasBodyText = body.isNotBlank(),
                    onSelectTask = { selectedAiTask = it },
                    onSelectTranslateLang = { translateLang = it },
                    onRunAi = {
                        val seed = buildString {
                            if (selectedAiTask == AiTaskKind.GENERATE_POEM || selectedAiTask == AiTaskKind.WRITING_PROMPT) {
                                append("Category: $category. ")
                            }
                            append(body.ifBlank { title })
                        }.trim()
                        onRunAi(selectedAiTask, seed, translateLang)
                    },
                    onStopOrClear = onResetAi,
                    onApplyTitle = { chosen ->
                        previousTitleBeforeAi = title
                        title = chosen.take(160)
                        aiAssisted = true
                        statusNotice = "Applied AI title."
                        onResetAi()
                    },
                    onReplaceBody = { suggestion ->
                        previousBodyBeforeAi = body
                        body = suggestion.take(10_000)
                        aiAssisted = true
                        statusNotice = "Applied AI draft. Tap Undo anytime."
                        onResetAi()
                    },
                    onAppendBody = { suggestion ->
                        previousBodyBeforeAi = body
                        body = (if (body.isBlank()) suggestion else "$body\n\n$suggestion").take(10_000)
                        aiAssisted = true
                        statusNotice = "Appended AI lines. Tap Undo anytime."
                        onResetAi()
                    },
                    onMergeHashtags = { newTags ->
                        val existing = hashtagsInput.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
                        val merged = (existing + newTags).map { if (it.startsWith("#")) it else "#$it" }.distinct().take(10)
                        hashtagsInput = merged.joinToString(" ")
                        statusNotice = "Hashtags added."
                        onResetAi()
                    },
                    onUndoLastAi = {
                        previousBodyBeforeAi?.let { body = it; previousBodyBeforeAi = null }
                        previousTitleBeforeAi?.let { title = it; previousTitleBeforeAi = null }
                        statusNotice = "Reverted last AI edit."
                    },
                    onCopied = { statusNotice = "Copied AI suggestion to clipboard." }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Audience:", style = MaterialTheme.typography.labelLarge)
                FilterChip(
                    selected = visibility == "PUBLIC",
                    onClick = { visibility = "PUBLIC" },
                    leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Public") }
                )
                FilterChip(
                    selected = visibility == "FOLLOWERS",
                    onClick = { visibility = "FOLLOWERS" },
                    label = { Text("Followers") }
                )
                FilterChip(
                    selected = visibility == "PRIVATE",
                    onClick = { visibility = "PRIVATE" },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Private") }
                )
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

            statusNotice?.let { notice ->
                Text(
                    text = notice,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess
                )
            }

            publishError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            var showFeedPreview by remember { mutableStateOf(false) }
            if (body.trim().isNotEmpty()) {
                OutlinedButton(
                    onClick = { showFeedPreview = !showFeedPreview },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_preview_toggle_button")
                ) {
                    Text(if (showFeedPreview) "Hide Feed Preview" else "Preview in News Feed")
                }
                if (showFeedPreview) {
                    val previewBitmap = MediaUtils.rememberBase64Bitmap(pickedMediaData)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("composer_feed_preview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${postType.label} • $category",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when (visibility) {
                                        "PRIVATE" -> "Only Me"
                                        "FOLLOWERS" -> "Followers"
                                        else -> "Public"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (title.isNotBlank()) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 10,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap.asImageBitmap(),
                                    contentDescription = "Preview image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            if (hashtagsInput.isNotBlank()) {
                                Text(
                                    text = hashtagsInput,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    publishError = null
                    isSubmitting = true
                    val tags = hashtagsInput.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
                    val resolvedBody = resolvePostBodyWithMediaFallback(body, title, pickedMediaType)
                    val finalDuration = clampVideoDurationSec(
                        durationSec = if (pickedMediaType == "VIDEO") pickedVideoDurationSec else 0L,
                        mediaType = pickedMediaType,
                        postTypeName = postType.name
                    )
                    onPublish(
                        postType,
                        category,
                        title,
                        resolvedBody,
                        tags,
                        quoteBackground,
                        quoteFontStyle,
                        pickedMediaType,
                        pickedMediaData,
                        pickedVideoUri,
                        finalDuration,
                        bookTitle.takeIf { it.isNotBlank() },
                        aiAssisted,
                        visibility
                    ) { res ->
                        isSubmitting = false
                        res.onSuccess {
                            PoemDraftStore.clear(context, currentUserId)
                            onResetAi()
                        }.onFailure { err ->
                            publishError = err.localizedMessage ?: "Failed to publish. Your draft is saved safely."
                        }
                    }
                },
                enabled = (body.trim().isNotEmpty() || pickedMediaType in setOf("IMAGE", "VIDEO")) &&
                    !isProcessingMedia &&
                    !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("publish_post_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Publishing...")
                } else {
                    Text("Publish ${postType.label}")
                }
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

@Composable
fun RepostPostDialog(
    post: Post,
    onDismiss: () -> Unit,
    onConfirmRepost: (commentary: String, visibility: String) -> Unit
) {
    var commentary by remember(post.id) { mutableStateOf("") }
    var visibility by remember(post.id) { mutableStateOf("PUBLIC") }
    val origTitle = if (!post.repostedFromPostId.isNullOrBlank()) {
        post.repostedFromTitle
    } else post.title
    val origAuthor = if (!post.repostedFromPostId.isNullOrBlank()) {
        post.repostedFromAuthorName.ifBlank { post.authorName }
    } else post.authorName
    val origBody = if (!post.repostedFromPostId.isNullOrBlank()) {
        post.repostedFromBody.ifBlank { post.body }
    } else post.body

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Repost to Feed")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = commentary,
                    onValueChange = { if (it.length <= 500) commentary = it },
                    label = { Text("Add your thoughts (optional)") },
                    placeholder = { Text("Share why this piece resonates with you...") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("repost_commentary_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Original by $origAuthor",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (origTitle.isNotBlank()) {
                            Text(
                                text = origTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = origBody,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = visibility == "PUBLIC",
                        onClick = { visibility = "PUBLIC" },
                        leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Public Feed") }
                    )
                    FilterChip(
                        selected = visibility == "PRIVATE",
                        onClick = { visibility = "PRIVATE" },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Only Me") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRepost(commentary, visibility) },
                modifier = Modifier.testTag("confirm_repost_button")
            ) {
                Text(if (visibility == "PUBLIC") "Repost Publicly" else "Save Repost")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CircularMessengerIcon(
    tint: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.095f
        val r = w * 0.36f
        val cx = w * 0.46f
        val cy = h * 0.54f

        // Circular chat bubble body with subtle tail near upper-right
        val path = Path().apply {
            moveTo(cx + r * 0.55f, cy - r * 0.84f)
            cubicTo(
                cx + r * 0.92f, cy - r * 1.12f,
                w * 0.96f, h * 0.14f,
                w * 0.92f, h * 0.22f
            )
            cubicTo(
                w * 0.92f, h * 0.28f,
                cx + r * 0.96f, cy - r * 0.34f,
                cx + r * 0.96f, cy - r * 0.20f
            )
            cubicTo(
                cx + r * 1.05f, cy + r * 0.55f,
                cx + r * 0.55f, cy + r * 1.02f,
                cx, cy + r * 1.02f
            )
            cubicTo(
                cx - r * 0.60f, cy + r * 1.02f,
                cx - r * 1.02f, cy + r * 0.58f,
                cx - r * 1.02f, cy
            )
            cubicTo(
                cx - r * 1.02f, cy - r * 0.60f,
                cx - r * 0.58f, cy - r * 1.02f,
                cx, cy - r * 1.02f
            )
            cubicTo(
                cx + r * 0.22f, cy - r * 1.02f,
                cx + r * 0.42f, cy - r * 0.95f,
                cx + r * 0.55f, cy - r * 0.84f
            )
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Minimalist literary rhythm dots inside bubble
        val dotR = w * 0.048f
        drawCircle(color = tint, radius = dotR, center = Offset(cx - w * 0.13f, cy))
        drawCircle(color = tint, radius = dotR, center = Offset(cx, cy))
        drawCircle(color = tint, radius = dotR, center = Offset(cx + w * 0.13f, cy))
    }
}

@Composable
fun PoetryAroundWebSection(
    resources: List<ExternalPoetryResource> = POETRY_WEB_RESOURCES,
    compact: Boolean = false
) {
    var activeReader by remember { mutableStateOf<ExternalPoetryResource?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HELLO POETRY • DIRECT READ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Read Hello Poetry posts right inside ANGELRYN — no switching apps or browsers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val displayed = if (compact) resources.take(3) else resources
        displayed.forEach { res ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { activeReader = res }
                    .testTag("hello_poetry_card_${res.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LavenderAccent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${res.websiteName} • ${res.language}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LavenderAccent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = res.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = LiteraryGold
                        )
                    }
                    Text(res.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = res.poetOrCurator,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = res.shortDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Opens inside ANGELRYN Reader",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { activeReader = res },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hello_poetry_read_button_${res.id}")
                        ) {
                            Text("Read Here")
                        }
                    }
                }
            }
        }
    }

    activeReader?.let { res ->
        InAppWebReaderDialog(
            title = "Hello Poetry",
            initialUrl = res.sourceUrl,
            allowedHosts = HELLO_POETRY_ALLOWED_HOSTS,
            quickTopics = HELLO_POETRY_QUICK_TOPICS,
            onDismiss = { activeReader = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WritersDirectorySection(
    entries: List<DirectoryWriterEntry> = WRITER_DIRECTORY_ENTRIES
) {
    val uriHandler = LocalUriHandler.current
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember {
        listOf("All", "Filipino Writers", "Tagalog Poets", "English Poets", "Ilocano Writers", "Classic Authors", "Contemporary Writers")
    }
    val filtered = remember(entries, selectedCategory) {
        if (selectedCategory == "All") entries
        else entries.filter {
            it.literaryCategory.contains(selectedCategory, ignoreCase = true) ||
                it.language.contains(selectedCategory.removeSuffix(" Writers").removeSuffix(" Poets"), ignoreCase = true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Writers Discovery Directory", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            text = "External directory of Filipino, Tagalog, Ilocano, English & classic literary figures (marked as public external references).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }
        filtered.forEach { writer ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WriterAvatar(displayName = writer.name, avatarKey = "sampaguita_gold", sizeDp = 42)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(writer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${writer.eraOrLabel} • ${writer.language}", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = LiteraryGold.copy(alpha = 0.16f)) {
                            Text(
                                text = "External Directory",
                                style = MaterialTheme.typography.labelSmall,
                                color = LiteraryGold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(writer.shortBio, style = MaterialTheme.typography.bodySmall)
                    Text("Source: ${writer.sourceName} • ${writer.literaryCategory}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { runCatching { uriHandler.openUri(writer.profileUrl) } }) {
                            Text("Public Profile")
                        }
                        Button(onClick = { runCatching { uriHandler.openUri(writer.readingUrl) } }) {
                            Text(writer.readingTitle)
                        }
                    }
                }
            }
        }
    }
}

