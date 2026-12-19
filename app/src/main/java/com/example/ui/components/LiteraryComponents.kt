package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.data.FOUNDER_DISPLAY_CREDIT
import com.example.data.FOUNDER_NAME
import com.example.data.FOUNDER_PRIMARY_EMAIL
import com.example.data.FOUNDER_ROLE
import com.example.data.FOUNDER_USERNAME
import com.example.data.Post
import com.example.data.PostType
import com.example.data.ReactionType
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
    authorBadgeTier: VerifiedBadgeTier = VerifiedBadgeTier.NONE,
    onBadgeClick: ((VerifiedBadgeTier) -> Unit)? = null,
    onAuthorClick: (String) -> Unit,
    onFollowAuthor: (() -> Unit)? = null,
    onCopyText: (() -> Unit)? = null,
    onReact: (ReactionType) -> Unit,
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val postType = PostType.fromRaw(post.postType)
    val decodedImage = MediaUtils.rememberBase64Bitmap(post.mediaData)
    var showReactionBar by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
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
                    Text(
                        text = "@${post.authorUsername} • ${post.category} • ${post.createdAt.relativeTimeLabel()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                                val nextVis = if (isPrivate) "PUBLIC" else "PRIVATE"
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isPrivate) "Make Public (Everyone)" else "Make Private (Only Me)"
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isPrivate) Icons.Default.Public else Icons.Default.Lock,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onChangeVisibility(nextVis)
                                    }
                                )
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
                                text = { Text("Report Post", color = MaterialTheme.colorScheme.error) },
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
                        if (onRepostClick != null) {
                            DropdownMenuItem(
                                text = { Text("Repost to Feed") },
                                leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    onRepostClick()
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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .then(
                            if (post.repostedFromAuthorId.isNotBlank()) {
                                Modifier.clickable { onAuthorClick(post.repostedFromAuthorId) }
                            } else Modifier
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Reposted",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Reposted from ${post.repostedFromAuthorName.ifBlank { "Writer" }} (@${post.repostedFromAuthorUsername.ifBlank { "writer" }})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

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

                if (postType == PostType.QUOTE_CARD) {
                    QuoteCardVisual(
                        quoteText = post.repostedFromBody.ifBlank { post.body },
                        authorName = post.repostedFromAuthorName.ifBlank { post.authorName },
                        backgroundKey = post.quoteBackground,
                        fontStyleKey = post.quoteFontStyle
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (onReadFullClick != null) Modifier.clickable { onReadFullClick() } else Modifier
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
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
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ReactionType.entries.forEach { r ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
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
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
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
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (activeReaction != null) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Like post",
                                tint = if (activeReaction != null) RosePoetry else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (activeReaction != null) "${activeReaction.emoji} ${post.likesCount}" else "${post.likesCount}",
                                style = MaterialTheme.typography.labelMedium,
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
                    ) {
                        Text(
                            text = if (showReactionBar) "Close" else "Mood+",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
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
                        contentDescription = "Share post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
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
fun CommentsBottomSheet(
    post: Post,
    comments: List<Comment>,
    highlightedCommentId: String? = null,
    onDismiss: () -> Unit,
    onSendComment: (String, String?) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<Comment?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(highlightedCommentId, comments.size) {
        if (!highlightedCommentId.isNullOrBlank() && comments.isNotEmpty()) {
            val idx = comments.indexOfFirst { it.id == highlightedCommentId }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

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
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        val isReply = !comment.parentCommentId.isNullOrBlank()
                        val isHighlighted = !highlightedCommentId.isNullOrBlank() && comment.id == highlightedCommentId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = if (isReply) 24.dp else 0.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isHighlighted) {
                                LavenderAccent.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = if (isHighlighted) BorderStroke(1.5.dp, LavenderAccent) else null
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (isHighlighted) {
                                    Text(
                                        text = "★ Highlighted comment",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LavenderAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                }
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
    initialTitle: String = "",
    initialBody: String = "",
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
        aiAssisted: Boolean,
        visibility: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var postType by remember { mutableStateOf(initialPostType) }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: "Love Poems") }
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var body by remember(initialBody) { mutableStateOf(initialBody) }
    var hashtagsInput by remember { mutableStateOf("#ANGELRYN #Poetry") }
    var bookTitle by remember { mutableStateOf("") }
    var aiAssisted by remember { mutableStateOf(false) }
    var visibility by remember { mutableStateOf("PUBLIC") }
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
                            text = "AI Assistant (Angel)",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy
                        )
                        Text(
                            text = "Optional literary companion. Angel's suggestions are clearly labeled to distinguish from original human writing.",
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
                            Text("Ask Angel (${selectedAiTask.label})")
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
                        aiAssisted,
                        visibility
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

