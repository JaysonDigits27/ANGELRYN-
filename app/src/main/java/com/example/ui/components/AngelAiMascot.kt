package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import com.example.R
import com.example.data.ANGEL_AI_BADGE_LABEL
import com.example.data.ANGEL_AI_DISPLAY_NAME
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite

/**
 * Official ANGEL AI mascot avatar (cartoon female angel with her cute cat companion).
 * Used consistently in the Chat Sya Ohh inbox, conversation header, floating shortcut,
 * and typing indicator.
 */
@Composable
fun AngelAiMascotAvatar(
    modifier: Modifier = Modifier,
    sizeDp: Int = 46,
    showStatusDot: Boolean = false,
    availabilityStatus: String = "ONLINE",
    enabled: Boolean = true,
    showHaloRing: Boolean = true,
    contentDescription: String = "$ANGEL_AI_DISPLAY_NAME mascot avatar"
) {
    val ringBrush = Brush.linearGradient(
        colors = listOf(LavenderAccent, LiteraryGold, LavenderAccent)
    )
    val dotColor = when {
        !enabled || availabilityStatus == "MAINTENANCE" -> Color(0xFF9AA3B5)
        availabilityStatus == "BUSY" -> LiteraryGold
        else -> EmeraldSuccess
    }

    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { sizeDp.dp.roundToPx().coerceAtLeast(64) }
    val avatarRequest = remember(context, targetPx) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_angel_ai_avatar_1797681702419)
            .size(targetPx, targetPx)
            .crossfade(false)
            .build()
    }

    Box(modifier = modifier.size(sizeDp.dp)) {
        AsyncImage(
            model = avatarRequest,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .then(
                    if (showHaloRing) Modifier.border(2.dp, ringBrush, CircleShape)
                    else Modifier
                )
        )
        if (showStatusDot) {
            val dotSize = (sizeDp * 0.27f).coerceIn(9f, 15f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(1.8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

/**
 * Compact AI assistant badge rendered beside the "ANGEL AI" contact name.
 */
@Composable
fun AngelAiBadge(
    modifier: Modifier = Modifier,
    label: String = ANGEL_AI_BADGE_LABEL
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = LavenderAccent.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, LavenderAccent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = LavenderAccent,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = LavenderAccent
            )
        }
    }
}

/**
 * Floating shortcut avatar inside Chat Sya Ohh that always opens the user's
 * single ANGEL AI conversation without creating duplicates.
 */
@Composable
fun AngelAiFloatingShortcut(
    onClick: () -> Unit,
    hasUnread: Boolean = false,
    enabled: Boolean = true,
    availabilityStatus: String = "ONLINE",
    modifier: Modifier = Modifier
) {
    var startGlow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(200L)
        startGlow = true
    }
    val glowAlpha = if (startGlow) {
        val transition = rememberInfiniteTransition(label = "angel_ai_float")
        val animated by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800),
                repeatMode = RepeatMode.Reverse
            ),
            label = "angel_ai_glow"
        )
        animated
    } else {
        0.7f
    }

    Box(
        modifier = modifier
            .size(62.dp)
            .shadow(elevation = 8.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LavenderAccent.copy(alpha = glowAlpha),
                        LiteraryGold.copy(alpha = glowAlpha)
                    )
                )
            )
            .padding(2.5.dp)
            .clip(CircleShape)
            .background(PureWhite)
            .clickable(onClick = onClick)
            .testTag("floating_angel_ai_button")
    ) {
        AngelAiMascotAvatar(
            sizeDp = 57,
            showHaloRing = false,
            showStatusDot = false,
            enabled = enabled,
            availabilityStatus = availabilityStatus,
            contentDescription = "Open $ANGEL_AI_DISPLAY_NAME conversation",
            modifier = Modifier.align(Alignment.Center)
        )
        // Small AI pill badge pinned to bottom-center edge
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 1.dp),
            shape = RoundedCornerShape(8.dp),
            color = if (!enabled || availabilityStatus == "MAINTENANCE") Color(0xFF6B7280) else LavenderAccent,
            border = BorderStroke(1.dp, PureWhite)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(8.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = ANGEL_AI_BADGE_LABEL,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = PureWhite
                )
            }
        }
        if (hasUnread) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(PureWhite)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE53935))
            )
        }
    }
}
