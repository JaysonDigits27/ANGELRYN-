package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NoteBorderStyle
import com.example.data.NoteFontStyle
import com.example.data.NoteMood
import com.example.data.NotePaperTexture
import com.example.data.NotePrivacy
import com.example.data.PrivateNote
import com.example.data.SharedNote
import com.example.data.formatNoteDateTimeShort
import com.example.data.isLightArgb
import com.example.data.resolveNoteAccentColor
import com.example.data.resolveNoteBgColor
import com.example.data.resolveNoteBgColorArgb
import com.example.data.resolveNoteInkColor
import com.example.ui.theme.DancingScriptFamily
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.util.MediaUtils
import kotlin.math.roundToInt

import com.example.data.NoteTemplateType
import com.example.data.displayTitleOrSnippet

fun resolveComposeNoteFont(fontStyleKey: String): FontFamily = when (NoteFontStyle.fromRaw(fontStyleKey)) {
    NoteFontStyle.TIMES_NEW_ROMAN -> FontFamily.Serif
    NoteFontStyle.CALIBRI -> FontFamily.SansSerif
    NoteFontStyle.SANS -> PlusJakartaSansFamily
    NoteFontStyle.SERIF -> PlayfairDisplayFamily
    NoteFontStyle.GEORGIA -> LoraSerifFamily
    NoteFontStyle.SCRIPT -> DancingScriptFamily
    NoteFontStyle.LORA -> LoraSerifFamily
    NoteFontStyle.MONO -> FontFamily.Monospace
}

/**
 * Lightweight animated sticky note visual surface supporting all 9 colors, custom hex,
 * 5 fonts, 6 paper textures, 6 borders, pushpin bounce, folded paper corner,
 * stick-on entrance animation, paper-flip animation, optional attached image,
 * and optional drag-to-reposition text (for the Design Studio).
 */
@Composable
fun AnimatedStickyNoteSurface(
    title: String,
    body: String,
    colorKey: String,
    customColorHex: String = "",
    fontStyleKey: String = NoteFontStyle.SANS.name,
    paperTextureKey: String = NotePaperTexture.LINED.name,
    borderStyleKey: String = NoteBorderStyle.WASHI_TAPE.name,
    shadowLevel: Int = 2,
    textSizeSp: Float = 15f,
    textOffsetX: Float = 0f,
    textOffsetY: Float = 0f,
    stickers: List<String> = emptyList(),
    emoji: String = "",
    dateLabel: String = "",
    imageData: String? = null,
    moodKey: String = NoteMood.NONE.name,
    isPinned: Boolean = false,
    isDraft: Boolean = false,
    privacyLabel: String? = null,
    subtitleBadge: String? = null,
    tiltDegrees: Float = 0f,
    flipped: Boolean = false,
    entranceIndex: Int = 0,
    maxBodyLines: Int = 6,
    enableDragText: Boolean = false,
    onTextOffsetDragged: ((dx: Float, dy: Float) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    backContent: (@Composable (inkColor: Color, mutedInk: Color) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bgColor = remember(colorKey, customColorHex) { resolveNoteBgColor(colorKey, customColorHex) }
    val bgArgb = remember(colorKey, customColorHex) { resolveNoteBgColorArgb(colorKey, customColorHex) }
    val isLight = remember(bgArgb) { isLightArgb(bgArgb) }
    val inkColor = remember(colorKey, customColorHex) { resolveNoteInkColor(colorKey, customColorHex) }
    val accentColor = remember(colorKey, customColorHex) { resolveNoteAccentColor(colorKey, customColorHex) }
    val mutedInk = remember(inkColor) { inkColor.copy(alpha = 0.68f) }
    val texture = remember(paperTextureKey) { NotePaperTexture.fromRaw(paperTextureKey) }
    val borderStyle = remember(borderStyleKey) { NoteBorderStyle.fromRaw(borderStyleKey) }
    val fontFamily = remember(fontStyleKey) { resolveComposeNoteFont(fontStyleKey) }
    val mood = remember(moodKey) { NoteMood.fromRaw(moodKey) }
    val decodedImage = MediaUtils.rememberBase64Bitmap(imageData)

    // Stick-on entrance animation (lightweight, runs once)
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "sticky_scale_$entranceIndex"
    )
    val rotationZ by animateFloatAsState(
        targetValue = if (entered) tiltDegrees else tiltDegrees + (if (entranceIndex % 2 == 0) -3.5f else 3.5f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "sticky_tilt_$entranceIndex"
    )
    val flipRotation by animateFloatAsState(
        targetValue = if (flipped && backContent != null) 180f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "sticky_flip"
    )
    val pinScale by animateFloatAsState(
        targetValue = if (isPinned) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "sticky_pin"
    )

    val shape = RoundedCornerShape(
        topStart = if (borderStyle == NoteBorderStyle.POLAROID) 6.dp else 14.dp,
        topEnd = if (borderStyle == NoteBorderStyle.POLAROID) 6.dp else 14.dp,
        bottomStart = if (borderStyle == NoteBorderStyle.POLAROID) 6.dp else 14.dp,
        bottomEnd = 22.dp
    )
    val elevationDp = (2 + shadowLevel * 3).coerceIn(1, 14).dp

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.rotationZ = rotationZ
                rotationY = flipRotation
                cameraDistance = 14f * density
            }
            .shadow(elevation = elevationDp, shape = shape, clip = false)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        val showBack = flipRotation > 90f && backContent != null

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    brush = if (texture == NotePaperTexture.GRADIENT) {
                        Brush.linearGradient(
                            colors = listOf(bgColor, accentColor.copy(alpha = if (isLight) 0.34f else 0.48f))
                        )
                    } else {
                        Brush.linearGradient(listOf(bgColor, bgColor))
                    }
                )
                .then(
                    when (borderStyle) {
                        NoteBorderStyle.THIN -> Modifier.border(1.5.dp, inkColor.copy(alpha = 0.32f), shape)
                        NoteBorderStyle.DOUBLE -> Modifier
                            .border(2.dp, inkColor.copy(alpha = 0.38f), shape)
                            .padding(3.dp)
                            .border(1.dp, inkColor.copy(alpha = 0.28f), shape)
                        NoteBorderStyle.POLAROID -> Modifier.border(6.dp, Color.White, shape)
                        else -> Modifier
                    }
                )
        ) {
            // Lightweight paper texture & folded corner canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val lineColor = inkColor.copy(alpha = if (isLight) 0.10f else 0.14f)
                when (texture) {
                    NotePaperTexture.LINED -> {
                        val step = 28.dp.toPx()
                        var y = 44.dp.toPx()
                        while (y < size.height - 12.dp.toPx()) {
                            drawLine(lineColor, Offset(12.dp.toPx(), y), Offset(size.width - 12.dp.toPx(), y), strokeWidth = 1.2f)
                            y += step
                        }
                    }
                    NotePaperTexture.GRID -> {
                        val step = 22.dp.toPx()
                        var x = step
                        while (x < size.width) {
                            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += step
                        }
                        var y = step
                        while (y < size.height) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += step
                        }
                    }
                    NotePaperTexture.DOTS -> {
                        val step = 20.dp.toPx()
                        var y = step
                        while (y < size.height - 8f) {
                            var x = step
                            while (x < size.width - 8f) {
                                drawCircle(lineColor.copy(alpha = lineColor.alpha * 1.6f), radius = 2.2f, center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                    NotePaperTexture.TORN -> {
                        val p = Path()
                        val seg = 14.dp.toPx()
                        p.moveTo(0f, size.height - 6.dp.toPx())
                        var x = 0f
                        var flip = true
                        while (x < size.width) {
                            x += seg
                            p.lineTo(x, size.height - if (flip) 2.dp.toPx() else 9.dp.toPx())
                            flip = !flip
                        }
                        drawPath(p, color = inkColor.copy(alpha = 0.18f), style = Stroke(width = 2f))
                    }
                    else -> Unit
                }

                if (borderStyle == NoteBorderStyle.DASHED) {
                    drawRoundRect(
                        color = inkColor.copy(alpha = 0.35f),
                        style = Stroke(
                            width = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }

                // Folded paper corner triangle on bottom-right
                val fold = 20.dp.toPx()
                val foldPath = Path().apply {
                    moveTo(size.width - fold, size.height)
                    lineTo(size.width, size.height - fold)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(foldPath, color = if (isLight) Color(0x280F172A) else Color(0x38FFFFFF))
            }

            if (showBack) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { rotationY = 180f }
                        .padding(14.dp)
                ) {
                    backContent?.invoke(inkColor, mutedInk)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 22.dp, bottom = 14.dp)
                ) {
                    // Top status row (draft / privacy / mood / pinned)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (mood != NoteMood.NONE) {
                                Text(text = mood.emoji, fontSize = 14.sp)
                            }
                            if (emoji.isNotBlank() && emoji != mood.emoji) {
                                Text(text = emoji, fontSize = 14.sp)
                            }
                            if (isDraft) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = inkColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "DRAFT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            } else if (!subtitleBadge.isNullOrBlank()) {
                                Text(
                                    text = subtitleBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (!privacyLabel.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = privacyLabel,
                                tint = mutedInk,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Optional attached photo
                    if (decodedImage != null) {
                        Image(
                            bitmap = decodedImage.asImageBitmap(),
                            contentDescription = "Note attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    // Draggable text block (only active when enableDragText == true in Design Studio)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(textOffsetX.roundToInt(), textOffsetY.roundToInt()) }
                            .then(
                                if (enableDragText && onTextOffsetDragged != null) {
                                    Modifier.pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            onTextOffsetDragged(dragAmount.x, dragAmount.y)
                                        }
                                    }
                                } else Modifier
                            )
                    ) {
                        if (title.isNotBlank()) {
                            Text(
                                text = title,
                                fontFamily = fontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (textSizeSp + 2f).coerceIn(13f, 26f).sp,
                                lineHeight = (textSizeSp + 6f).coerceIn(18f, 32f).sp,
                                color = inkColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = body.ifBlank { "Tap to write..." },
                            fontFamily = fontFamily,
                            fontSize = textSizeSp.coerceIn(11f, 24f).sp,
                            lineHeight = (textSizeSp + 6f).coerceIn(16f, 30f).sp,
                            color = inkColor.copy(alpha = if (body.isBlank()) 0.48f else 0.92f),
                            maxLines = maxBodyLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (stickers.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stickers.take(6).joinToString(" "),
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (dateLabel.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Top Washi Tape or Animated Pushpin decoration
        if (borderStyle == NoteBorderStyle.WASHI_TAPE) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-8).dp)
                    .rotate(-2.5f)
                    .width(68.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor.copy(alpha = 0.55f))
            )
        }
        if (isPinned || borderStyle != NoteBorderStyle.WASHI_TAPE) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-5).dp)
                    .graphicsLayer {
                        scaleX = pinScale
                        scaleY = pinScale
                    }
                    .size(if (isPinned) 20.dp else 12.dp)
                    .clip(CircleShape)
                    .background(if (isPinned) Color(0xFFE11D48) else accentColor),
                contentAlignment = Alignment.Center
            ) {
                if (isPinned) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PrivateNoteGridCard(
    note: PrivateNote,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val privacy = NotePrivacy.fromRaw(note.privacy)
    val template = NoteTemplateType.fromRaw(note.templateType)
    val tilt = when (index % 4) {
        0 -> -1.1f
        1 -> 0.9f
        2 -> 0.6f
        else -> -0.7f
    }
    val checklistSummary = if (note.checklistItems.isNotEmpty()) {
        val done = note.checklistItems.count { it.checked }
        val preview = note.checklistItems.take(3).joinToString("\n") {
            "${if (it.checked) "☑" else "☐"} ${it.text}"
        }
        "($done/${note.checklistItems.size} done)\n$preview"
    } else ""
    val cardTitle = note.title.trim()
    val cardBody = when {
        note.body.isNotBlank() && checklistSummary.isNotBlank() -> "${note.body.trim()}\n$checklistSummary"
        note.body.isNotBlank() -> note.body.trim()
        checklistSummary.isNotBlank() -> checklistSummary
        else -> ""
    }
    val displayDate = formatNoteDateTimeShort(
        note.createdAtMs.takeIf { it > 0L } ?: note.updatedAtMs
    ).ifBlank { note.noteDateLabel }

    AnimatedStickyNoteSurface(
        title = cardTitle,
        body = if (cardTitle.isEmpty() && cardBody.isNotEmpty()) displayTitleOrSnippet("", cardBody) else cardBody,
        colorKey = note.colorKey,
        customColorHex = note.customColorHex,
        fontStyleKey = note.fontStyle,
        paperTextureKey = note.paperTexture,
        borderStyleKey = note.borderStyle,
        shadowLevel = note.shadowLevel,
        textSizeSp = note.textSizeSp.coerceAtMost(15.5f),
        stickers = note.stickers,
        emoji = note.emoji,
        dateLabel = displayDate,
        imageData = note.imageData,
        moodKey = note.mood,
        isPinned = note.isPinned,
        isDraft = note.isDraft,
        privacyLabel = if (privacy == NotePrivacy.ONLY_ME) "Private" else null,
        subtitleBadge = "${template.emoji} ${note.collectionName.ifBlank { template.label }}",
        tiltDegrees = tilt,
        entranceIndex = index,
        maxBodyLines = if (template == NoteTemplateType.STICKY_NOTE) 5 else 6,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun SharedNoteGridCard(
    share: SharedNote,
    isOwnerView: Boolean,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accessLabel = when {
        share.revoked -> "Access revoked"
        isOwnerView -> {
            val editors = share.editorIds.size
            if (editors > 0) "Shared • $editors can edit" else "View-only for friends"
        }
        share.editorIds.isNotEmpty() -> "Shared • Collaborative"
        else -> "View-only • Live updates"
    }
    val badge = if (isOwnerView) {
        "Shared (${share.recipientIds.size}) • ${share.viewedBy.size} seen"
    } else {
        "From @${share.ownerUsername.ifBlank { share.ownerName }}"
    }
    val cardTitle = share.title.trim()
    val cardBody = share.body.trim().ifBlank {
        if (share.checklistItems.isNotEmpty()) share.checklistItems.joinToString("\n") { "${if (it.checked) "☑" else "☐"} ${it.text}" } else ""
    }
    AnimatedStickyNoteSurface(
        title = cardTitle,
        body = cardBody,
        colorKey = share.colorKey,
        customColorHex = share.customColorHex,
        fontStyleKey = share.fontStyle,
        paperTextureKey = share.paperTexture,
        borderStyleKey = share.borderStyle,
        shadowLevel = share.shadowLevel,
        textSizeSp = share.textSizeSp.coerceAtMost(15.5f),
        stickers = share.stickers,
        emoji = share.emoji,
        dateLabel = accessLabel,
        imageData = share.imageData,
        moodKey = share.mood,
        subtitleBadge = badge,
        tiltDegrees = if (index % 2 == 0) -0.8f else 0.8f,
        entranceIndex = index,
        maxBodyLines = 5,
        onClick = onClick,
        modifier = modifier
    )
}
