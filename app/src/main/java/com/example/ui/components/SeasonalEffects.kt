package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActiveCelebration
import com.example.data.SeasonalThemeKey
import com.example.data.UserProfile
import com.example.data.birthdayDisplayLabel
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ParticleSpec(
    val xFraction: Float,
    val yOffset: Float,
    val sizePx: Float,
    val speed: Float,
    val drift: Float,
    val colorIndex: Int
)

/**
 * Subtle, normal top-only seasonal decoration strip (never covers feeds or posts).
 * Draws delicate, low-opacity holiday lights, tiny snow dots, sparkles, or hearts in a slim header band.
 */
@Composable
fun SeasonalHeaderStrip(
    themeKey: SeasonalThemeKey,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!enabled || themeKey == SeasonalThemeKey.NONE) return

    val particles = remember(themeKey) {
        val rng = Random(themeKey.ordinal * 7919 + 42)
        val count = when (themeKey) {
            SeasonalThemeKey.CHRISTMAS -> 12
            SeasonalThemeKey.NEW_YEAR -> 8
            SeasonalThemeKey.VALENTINE -> 8
            SeasonalThemeKey.HALLOWEEN -> 8
            SeasonalThemeKey.BIRTHDAY -> 12
            SeasonalThemeKey.BONIFACIO,
            SeasonalThemeKey.INDEPENDENCE,
            SeasonalThemeKey.RIZAL,
            SeasonalThemeKey.LABOR,
            SeasonalThemeKey.HEROES -> 10
            SeasonalThemeKey.HOLY_WEEK -> 6
            SeasonalThemeKey.FESTIVE -> 10
            SeasonalThemeKey.NONE -> 0
        }
        List(count) { i ->
            ParticleSpec(
                xFraction = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                sizePx = 2.5f + rng.nextFloat() * 2.5f,
                speed = 0.25f + rng.nextFloat() * 0.35f,
                drift = (rng.nextFloat() - 0.5f) * 8f,
                colorIndex = i
            )
        }
    }

    var startLoop by remember(themeKey) { mutableStateOf(false) }
    LaunchedEffect(themeKey) {
        withFrameNanos { }
        delay(250L)
        startLoop = true
    }

    val phase: Float
    val twinkle: Float
    if (startLoop) {
        val transition = rememberInfiniteTransition(label = "seasonal_top_strip")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "seasonal_top_phase"
        )
        val animatedTwinkle by transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "seasonal_top_twinkle"
        )
        phase = animatedPhase
        twinkle = animatedTwinkle
    } else {
        phase = 0f
        twinkle = 0.7f
    }

    val reusablePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        when (themeKey) {
            SeasonalThemeKey.CHRISTMAS -> {
                drawChristmasLights(twinkle, reusablePath)
                drawSnowflakes(particles, phase)
            }
            SeasonalThemeKey.NEW_YEAR -> {
                drawTopSparkles(particles, twinkle, listOf(Color(0xFFFCD116), Color(0xFFFF6B9D), Color(0xFF38BDF8)))
            }
            SeasonalThemeKey.VALENTINE -> {
                drawTopHearts(particles, twinkle, reusablePath)
            }
            SeasonalThemeKey.HALLOWEEN -> {
                drawTopSparkles(particles, twinkle, listOf(Color(0xFFF97316), Color(0xFFA855F7)))
            }
            SeasonalThemeKey.BIRTHDAY -> {
                drawTopSparkles(particles, twinkle, listOf(Color(0xFFFF6B9D), Color(0xFFFFD166), Color(0xFF7B61FF), Color(0xFF06D6A0)))
            }
            SeasonalThemeKey.BONIFACIO,
            SeasonalThemeKey.INDEPENDENCE -> {
                drawTopSparkles(particles, twinkle, listOf(Color(0xFF0038A8), Color(0xFFCE1126), Color(0xFFFCD116)))
            }
            SeasonalThemeKey.RIZAL,
            SeasonalThemeKey.HEROES,
            SeasonalThemeKey.LABOR -> {
                drawTopSparkles(particles, twinkle, listOf(Color(0xFFFCD116), Color(0xFFCE1126), Color(0xFF0038A8)))
            }
            SeasonalThemeKey.HOLY_WEEK -> {
                drawTopSparkles(particles, twinkle, listOf(Color(0xFFFDE68A)))
            }
            SeasonalThemeKey.FESTIVE -> {
                drawTopSparkles(particles, twinkle, listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFA78BFA)))
            }
            SeasonalThemeKey.NONE -> Unit
        }
    }
}

/**
 * Kept as an alias that delegates strictly to the slim top-only SeasonalHeaderStrip
 * so no caller ever covers the feed with full-screen particles.
 */
@Composable
fun SeasonalAnimationOverlay(
    themeKey: SeasonalThemeKey,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    SeasonalHeaderStrip(themeKey = themeKey, enabled = enabled, modifier = modifier)
}

private fun DrawScope.drawTopSparkles(
    particles: List<ParticleSpec>,
    twinkle: Float,
    colors: List<Color>
) {
    particles.forEachIndexed { idx, p ->
        val cx = (p.xFraction * size.width).coerceIn(8f, (size.width - 8f).coerceAtLeast(8f))
        val cy = (0.3f + (p.yOffset * 0.45f)) * size.height
        val alpha = if (idx % 2 == 0) twinkle else (1.3f - twinkle).coerceIn(0.35f, 0.9f)
        val col = colors[p.colorIndex % colors.size]
        drawCircle(color = col.copy(alpha = alpha * 0.7f), radius = p.sizePx, center = Offset(cx, cy))
    }
}

private fun DrawScope.drawTopHearts(
    particles: List<ParticleSpec>,
    twinkle: Float,
    heartPath: Path
) {
    val colors = listOf(Color(0xFFF43F5E), Color(0xFFEC4899), Color(0xFFFB7185))
    particles.forEachIndexed { idx, p ->
        val x = (p.xFraction * size.width).coerceIn(10f, (size.width - 10f).coerceAtLeast(10f))
        val y = size.height * (0.45f + 0.2f * p.yOffset)
        val s = 4.5f + (idx % 2) * 1.5f
        val alpha = if (idx % 2 == 0) twinkle else (1.25f - twinkle).coerceIn(0.3f, 0.85f)
        heartPath.reset()
        heartPath.moveTo(x, y + s * 0.35f)
        heartPath.cubicTo(x - s, y - s * 0.4f, x - s * 0.55f, y - s * 1.15f, x, y - s * 0.45f)
        heartPath.cubicTo(x + s * 0.55f, y - s * 1.15f, x + s, y - s * 0.4f, x, y + s * 0.35f)
        heartPath.close()
        drawPath(heartPath, color = colors[idx % colors.size].copy(alpha = alpha * 0.7f))
    }
}

private fun DrawScope.drawChristmasLights(twinkle: Float, wirePath: Path) {
    val bulbColors = listOf(
        Color(0xFFFF4D4F), Color(0xFF22C55E), Color(0xFFFACC15),
        Color(0xFF38BDF8), Color(0xFFF472B6)
    )
    val count = 12
    val step = size.width / count
    val topY = (size.height * 0.18f).coerceAtLeast(4f)
    val sagY = (size.height * 0.62f).coerceAtLeast(topY + 4f)
    wirePath.reset()
    wirePath.moveTo(0f, topY)
    for (i in 0 until count) {
        val midX = step * i + step / 2f
        val endX = step * (i + 1)
        wirePath.quadraticTo(midX, sagY, endX, topY)
    }
    drawPath(wirePath, color = Color(0x661F2937), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f))
    val bulbY = (topY + sagY) * 0.5f + 2f
    for (i in 0 until count) {
        val cx = step * i + step / 2f
        val alpha = if (i % 2 == 0) twinkle else (1.45f - twinkle).coerceIn(0.4f, 1f)
        val col = bulbColors[i % bulbColors.size]
        drawCircle(color = col.copy(alpha = alpha * 0.25f), radius = 10f, center = Offset(cx, bulbY))
        drawCircle(color = col.copy(alpha = alpha * 0.9f), radius = 4.5f, center = Offset(cx, bulbY))
    }
}

private fun DrawScope.drawSnowflakes(particles: List<ParticleSpec>, phase: Float) {
    particles.forEach { p ->
        val yProgress = (p.yOffset + phase * p.speed) % 1f
        val y = yProgress * (size.height + 40f) - 20f
        val x = p.xFraction * size.width + sin(yProgress * PI * 2 * p.speed).toFloat() * p.drift
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = p.sizePx * 0.6f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawFireworks(phase: Float) {
    val centers = listOf(
        Offset(size.width * 0.22f, size.height * 0.16f),
        Offset(size.width * 0.78f, size.height * 0.14f),
        Offset(size.width * 0.50f, size.height * 0.26f)
    )
    val palettes = listOf(
        Color(0xFFFCD116), Color(0xFFFF6B9D), Color(0xFF38BDF8)
    )
    centers.forEachIndexed { idx, center ->
        val localPhase = (phase * 2.2f + idx * 0.34f) % 1f
        val radius = 18f + localPhase * 92f
        val alpha = (1f - localPhase).coerceIn(0f, 1f) * 0.72f
        val color = palettes[idx % palettes.size]
        val rays = 12
        for (r in 0 until rays) {
            val angle = (r.toDouble() / rays) * PI * 2.0
            val px = center.x + cos(angle).toFloat() * radius
            val py = center.y + sin(angle).toFloat() * radius
            drawCircle(color = color.copy(alpha = alpha), radius = 4.2f, center = Offset(px, py))
            drawLine(
                color = color.copy(alpha = alpha * 0.4f),
                start = Offset(
                    center.x + cos(angle).toFloat() * (radius * 0.5f),
                    center.y + sin(angle).toFloat() * (radius * 0.5f)
                ),
                end = Offset(px, py),
                strokeWidth = 2f
            )
        }
    }
}

private fun DrawScope.drawFloatingHearts(particles: List<ParticleSpec>, phase: Float) {
    val colors = listOf(Color(0xFFF43F5E), Color(0xFFEC4899), Color(0xFFFB7185))
    particles.forEach { p ->
        val yProgress = 1f - ((p.yOffset + phase * p.speed) % 1f)
        val y = yProgress * (size.height + 50f) - 25f
        val x = p.xFraction * size.width + sin(yProgress * PI * 2).toFloat() * (p.drift * 0.8f)
        val s = p.sizePx * 0.85f
        val col = colors[p.colorIndex % colors.size].copy(alpha = 0.42f)
        val heartPath = Path().apply {
            moveTo(x, y + s * 0.35f)
            cubicTo(x - s, y - s * 0.4f, x - s * 0.55f, y - s * 1.15f, x, y - s * 0.45f)
            cubicTo(x + s * 0.55f, y - s * 1.15f, x + s, y - s * 0.4f, x, y + s * 0.35f)
            close()
        }
        drawPath(heartPath, color = col)
    }
}

private fun DrawScope.drawHalloweenParticles(
    particles: List<ParticleSpec>,
    phase: Float,
    twinkle: Float
) {
    val colors = listOf(Color(0xFFF97316), Color(0xFFA855F7), Color(0xFFFACC15))
    particles.forEach { p ->
        val yProgress = (p.yOffset + phase * p.speed * 0.7f) % 1f
        val y = yProgress * (size.height + 40f) - 20f
        val x = p.xFraction * size.width + cos(yProgress * PI * 2).toFloat() * p.drift
        val col = colors[p.colorIndex % colors.size].copy(alpha = 0.36f * twinkle)
        drawCircle(color = col, radius = p.sizePx * 0.8f, center = Offset(x, y))
    }
}

private fun DrawScope.drawSoftGlowParticles(
    particles: List<ParticleSpec>,
    phase: Float,
    twinkle: Float
) {
    particles.forEach { p ->
        val yProgress = 1f - ((p.yOffset + phase * p.speed * 0.4f) % 1f)
        val y = yProgress * size.height
        val x = p.xFraction * size.width + sin(yProgress * PI * 2).toFloat() * 14f
        drawCircle(
            color = Color(0xFFFDE68A).copy(alpha = 0.25f * twinkle),
            radius = p.sizePx * 1.1f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawConfetti(
    particles: List<ParticleSpec>,
    phase: Float,
    colors: List<Color>
) {
    particles.forEach { p ->
        val yProgress = (p.yOffset + phase * p.speed) % 1f
        val y = yProgress * (size.height + 40f) - 20f
        val x = p.xFraction * size.width + sin(yProgress * PI * 3).toFloat() * p.drift
        val angle = (phase * 360f * p.speed + p.colorIndex * 37f) % 360f
        val col = colors[p.colorIndex % colors.size].copy(alpha = 0.55f)
        rotate(degrees = angle, pivot = Offset(x, y)) {
            drawRect(
                color = col,
                topLeft = Offset(x - p.sizePx * 0.55f, y - p.sizePx * 0.3f),
                size = Size(p.sizePx * 1.1f, p.sizePx * 0.6f)
            )
        }
    }
}

/**
 * Compact seasonal or Philippine holiday greeting banner shown gently at the top of Home Feed.
 */
@Composable
fun SeasonalGreetingBanner(
    celebration: ActiveCelebration,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradientColors = when (celebration.themeKey) {
        SeasonalThemeKey.CHRISTMAS -> listOf(Color(0xFF0F3D2E), Color(0xFF7F1D1D))
        SeasonalThemeKey.NEW_YEAR -> listOf(DeepNavy, Color(0xFF4C1D95))
        SeasonalThemeKey.VALENTINE -> listOf(Color(0xFF881337), Color(0xFFBE185D))
        SeasonalThemeKey.HALLOWEEN -> listOf(Color(0xFF3B0764), Color(0xFF9A3412))
        SeasonalThemeKey.BONIFACIO,
        SeasonalThemeKey.INDEPENDENCE -> listOf(Color(0xFF0038A8), Color(0xFF991B1B))
        SeasonalThemeKey.RIZAL,
        SeasonalThemeKey.HEROES,
        SeasonalThemeKey.LABOR -> listOf(DeepNavy, Color(0xFF78350F))
        SeasonalThemeKey.BIRTHDAY -> listOf(Color(0xFF4C1D95), Color(0xFFBE185D))
        SeasonalThemeKey.HOLY_WEEK -> listOf(Color(0xFF1E293B), Color(0xFF334155))
        else -> listOf(DeepNavy, Color(0xFF3E2D7D))
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = modifier
            .fillMaxWidth()
            .testTag("seasonal_greeting_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(gradientColors))
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = celebration.themeKey.emoji,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = celebration.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (celebration.dateLabel.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PureWhite.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = celebration.dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = celebration.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.92f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_seasonal_banner")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss celebration banner",
                        tint = PureWhite.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Birthday Celebration Card displayed on the celebrant's Profile and optionally in friends' Home Feed
 * strictly on the actual birthday (Asia/Manila).
 */
@Composable
fun BirthdayGreetingCard(
    celebrant: UserProfile,
    isSelf: Boolean,
    alreadyWished: Boolean = false,
    onSendWish: (UserProfile) -> Unit = {},
    onOpenProfile: (UserProfile) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, LiteraryGold.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = modifier
            .fillMaxWidth()
            .clickable { if (!isSelf) onOpenProfile(celebrant) }
            .testTag("birthday_card_${celebrant.userId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF4C1D95), Color(0xFF9D174D))
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    WriterAvatar(
                        displayName = celebrant.displayName,
                        avatarKey = celebrant.avatarKey,
                        avatarData = celebrant.avatarData,
                        sizeDp = 50,
                        isOnline = true
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(LiteraryGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cake,
                            contentDescription = "Birthday cake",
                            tint = DeepNavy,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Celebration,
                            contentDescription = null,
                            tint = LiteraryGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isSelf) "Happy Birthday, ${celebrant.displayName}! 🎂"
                            else "It's ${celebrant.displayName}'s Birthday!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    val dateInfo = celebrant.birthdayDisplayLabel()
                    Text(
                        text = if (isSelf) {
                            "Wishing you joy, peace, and inspired words today ($dateInfo)."
                        } else {
                            "Celebrating today • Send a warm birthday greeting!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isSelf) {
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSendWish(celebrant) },
                        enabled = !alreadyWished,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiteraryGold,
                            contentColor = DeepNavy,
                            disabledContainerColor = PureWhite.copy(alpha = 0.25f),
                            disabledContentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("send_birthday_wish_${celebrant.userId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (alreadyWished) "Sent" else "Greet", maxLines = 1)
                    }
                }
            }
        }
    }
}
