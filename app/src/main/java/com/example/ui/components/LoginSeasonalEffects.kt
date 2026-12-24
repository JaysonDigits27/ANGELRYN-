package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MotionPhotosOff
import androidx.compose.material.icons.filled.MotionPhotosOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActiveCelebration
import com.example.data.SeasonalThemeKey
import com.example.data.resolveActiveSeasonalCelebration
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class LoginParticle(
    val xFraction: Float,
    val yOffset: Float,
    val radius: Float,
    val speed: Float,
    val drift: Float,
    val colorIndex: Int
)

/**
 * Formats the welcoming headline shown on the Login screen for Philippine holidays.
 */
fun loginHolidayGreeting(celebration: ActiveCelebration): String = when (celebration.themeKey) {
    SeasonalThemeKey.CHRISTMAS -> "Merry Christmas!"
    SeasonalThemeKey.NEW_YEAR -> "Happy New Year!"
    SeasonalThemeKey.VALENTINE -> "Happy Valentine's Day!"
    SeasonalThemeKey.INDEPENDENCE -> "Maligayang Araw ng Kalayaan!"
    SeasonalThemeKey.BONIFACIO -> "Happy Bonifacio Day!"
    SeasonalThemeKey.RIZAL -> "Remembering Rizal Day"
    SeasonalThemeKey.HEROES -> "Saluting Our National Heroes"
    SeasonalThemeKey.LABOR -> "Happy Labor Day!"
    SeasonalThemeKey.HALLOWEEN -> "Happy Halloween!"
    SeasonalThemeKey.HOLY_WEEK -> celebration.title
    else -> celebration.title
}

/**
 * Resolves the current Login screen holiday using Asia/Manila timezone.
 */
@Composable
fun rememberLoginHoliday(nowMillis: Long = System.currentTimeMillis()): ActiveCelebration? =
    remember(nowMillis / 60_000L) {
        resolveActiveSeasonalCelebration(nowMillis = nowMillis)
    }

/**
 * Lightweight, non-blocking seasonal canvas drawn strictly behind the Login screen content.
 * Never captures pointer events or obstructs authentication controls.
 */
@Composable
fun LoginSeasonalBackdrop(
    celebration: ActiveCelebration?,
    reducedAnimations: Boolean,
    modifier: Modifier = Modifier
) {
    if (celebration == null || celebration.themeKey == SeasonalThemeKey.NONE || reducedAnimations) return
    val themeKey = celebration.themeKey

    val particles = remember(themeKey) {
        val rng = Random(themeKey.ordinal * 3137 + 19)
        List(18) { i ->
            LoginParticle(
                xFraction = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                radius = 2.5f + rng.nextFloat() * 3.5f,
                speed = 0.25f + rng.nextFloat() * 0.4f,
                drift = (rng.nextFloat() - 0.5f) * 20f,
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
        val transition = rememberInfiniteTransition(label = "login_holiday_backdrop")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "login_phase"
        )
        val animatedTwinkle by transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "login_twinkle"
        )
        phase = animatedPhase
        twinkle = animatedTwinkle
    } else {
        phase = 0f
        twinkle = 0.72f
    }

    val reusablePath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        when (themeKey) {
            SeasonalThemeKey.CHRISTMAS -> {
                drawLoginChristmasLights(twinkle, reusablePath)
                drawLoginSnow(particles, phase)
                drawLoginChristmasCornerTreesAndGifts(twinkle, reusablePath)
            }
            SeasonalThemeKey.NEW_YEAR -> {
                drawLoginChristmasLights(twinkle, reusablePath)
                drawLoginFireworks(phase)
            }
            SeasonalThemeKey.VALENTINE -> {
                drawLoginHearts(particles, phase, reusablePath)
            }
            SeasonalThemeKey.INDEPENDENCE,
            SeasonalThemeKey.BONIFACIO,
            SeasonalThemeKey.RIZAL,
            SeasonalThemeKey.HEROES,
            SeasonalThemeKey.LABOR -> {
                drawLoginSparkles(
                    particles,
                    twinkle,
                    listOf(Color(0xFF0038A8), Color(0xFFCE1126), Color(0xFFFCD116))
                )
            }
            SeasonalThemeKey.HALLOWEEN -> {
                drawLoginSparkles(
                    particles,
                    twinkle,
                    listOf(Color(0xFFF97316), Color(0xFFA855F7), Color(0xFFFACC15))
                )
            }
            else -> {
                drawLoginSparkles(
                    particles,
                    twinkle,
                    listOf(LiteraryGold, LavenderAccent, Color(0xFF38BDF8))
                )
            }
        }
    }
}

/**
 * Compact greeting pill with a reduced-animation toggle for accessibility & battery savings.
 */
@Composable
fun LoginSeasonalGreetingChip(
    celebration: ActiveCelebration,
    reducedAnimations: Boolean,
    onToggleReducedAnimations: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureWhite.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("login_seasonal_greeting_chip")
    ) {
        Row(
            modifier = Modifier
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = celebration.themeKey.emoji,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = loginHolidayGreeting(celebration),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite.copy(alpha = 0.16f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(32.dp)
                    .clickable(onClick = onToggleReducedAnimations)
                    .testTag("login_toggle_animations_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (reducedAnimations) Icons.Default.MotionPhotosOff else Icons.Default.MotionPhotosOn,
                        contentDescription = if (reducedAnimations) "Enable animations" else "Reduce animations",
                        tint = PureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (reducedAnimations) "Calm" else "FX On",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawLoginChristmasLights(twinkle: Float, wirePath: Path) {
    val colors = listOf(
        Color(0xFFFF4D4F), Color(0xFF22C55E), Color(0xFFFACC15),
        Color(0xFF38BDF8), Color(0xFFF472B6)
    )
    val count = 10
    val step = size.width / count
    val topY = 18f
    val sagY = 54f
    wirePath.reset()
    wirePath.moveTo(0f, topY)
    for (i in 0 until count) {
        wirePath.quadraticTo(step * i + step / 2f, sagY, step * (i + 1), topY)
    }
    drawPath(wirePath, color = PureWhite.copy(alpha = 0.25f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
    val bulbY = (topY + sagY) * 0.5f + 2f
    for (i in 0 until count) {
        val cx = step * i + step / 2f
        val alpha = if (i % 2 == 0) twinkle else (1.4f - twinkle).coerceIn(0.35f, 0.95f)
        val c = colors[i % colors.size]
        drawCircle(color = c.copy(alpha = alpha * 0.24f), radius = 14f, center = Offset(cx, bulbY))
        drawCircle(color = c.copy(alpha = alpha * 0.9f), radius = 5.5f, center = Offset(cx, bulbY))
    }
}

private fun DrawScope.drawLoginSnow(particles: List<LoginParticle>, phase: Float) {
    particles.forEach { p ->
        val progress = (p.yOffset + phase * p.speed) % 1f
        val y = progress * size.height
        val x = p.xFraction * size.width + sin(progress * PI * 2.0 * p.speed).toFloat() * p.drift
        drawCircle(
            color = PureWhite.copy(alpha = 0.55f),
            radius = p.radius,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawLoginChristmasCornerTreesAndGifts(twinkle: Float, path: Path) {
    val baseY = size.height - 8f
    val treeBounce = (twinkle - 0.65f) * 4f

    // Minimalist left pine tree
    val leftX = 48f
    drawTree(leftX, baseY, path, Color(0xFF15803D).copy(alpha = 0.45f))
    // Right gift box with gentle glow
    val giftX = size.width - 78f
    val giftY = baseY - 34f + treeBounce
    drawRoundRect(
        color = Color(0xFFCE1126).copy(alpha = 0.55f),
        topLeft = Offset(giftX, giftY),
        size = Size(34f, 30f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRect(
        color = LiteraryGold.copy(alpha = 0.7f),
        topLeft = Offset(giftX + 14f, giftY),
        size = Size(6f, 30f)
    )
    drawRect(
        color = LiteraryGold.copy(alpha = 0.7f),
        topLeft = Offset(giftX, giftY + 12f),
        size = Size(34f, 6f)
    )
    // Left small gift next to tree
    val gift2Y = baseY - 22f - treeBounce * 0.6f
    drawRoundRect(
        color = LavenderAccent.copy(alpha = 0.55f),
        topLeft = Offset(leftX + 28f, gift2Y),
        size = Size(24f, 22f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawRect(
        color = LiteraryGold.copy(alpha = 0.7f),
        topLeft = Offset(leftX + 37f, gift2Y),
        size = Size(5f, 22f)
    )
}

private fun DrawScope.drawTree(centerX: Float, baseY: Float, path: Path, color: Color) {
    drawRect(
        color = Color(0xFF78350F).copy(alpha = 0.5f),
        topLeft = Offset(centerX - 6f, baseY - 14f),
        size = Size(12f, 14f)
    )
    for (tier in 0..2) {
        val halfW = 30f - tier * 7f
        val bottom = baseY - 12f - tier * 18f
        val top = bottom - 28f
        path.reset()
        path.moveTo(centerX, top)
        path.lineTo(centerX - halfW, bottom)
        path.lineTo(centerX + halfW, bottom)
        path.close()
        drawPath(path, color = color)
    }
    drawCircle(color = LiteraryGold.copy(alpha = 0.8f), radius = 4.5f, center = Offset(centerX, baseY - 78f))
}

private fun DrawScope.drawLoginFireworks(phase: Float) {
    val centers = listOf(
        Offset(size.width * 0.2f, size.height * 0.14f),
        Offset(size.width * 0.82f, size.height * 0.18f),
        Offset(size.width * 0.52f, size.height * 0.1f)
    )
    val colors = listOf(Color(0xFFFCD116), Color(0xFFFF6B9D), Color(0xFF38BDF8))
    centers.forEachIndexed { idx, center ->
        val local = (phase * 2.5f + idx * 0.35f) % 1f
        val radius = 16f + local * 85f
        val alpha = (1f - local).coerceIn(0f, 1f) * 0.65f
        val color = colors[idx % colors.size]
        val rays = 12
        for (r in 0 until rays) {
            val angle = (r.toDouble() / rays) * PI * 2.0
            val px = center.x + cos(angle).toFloat() * radius
            val py = center.y + sin(angle).toFloat() * radius
            drawCircle(color = color.copy(alpha = alpha), radius = 3.5f, center = Offset(px, py))
            drawLine(
                color = color.copy(alpha = alpha * 0.45f),
                start = Offset(
                    center.x + cos(angle).toFloat() * (radius * 0.55f),
                    center.y + sin(angle).toFloat() * (radius * 0.55f)
                ),
                end = Offset(px, py),
                strokeWidth = 2f
            )
        }
    }
}

private fun DrawScope.drawLoginHearts(particles: List<LoginParticle>, phase: Float, path: Path) {
    val colors = listOf(Color(0xFFF43F5E), Color(0xFFEC4899), Color(0xFFFB7185))
    particles.take(12).forEachIndexed { idx, p ->
        val progress = 1f - ((p.yOffset + phase * p.speed * 0.6f) % 1f)
        val y = progress * size.height
        val x = p.xFraction * size.width + sin(progress * PI * 2.0).toFloat() * p.drift
        val s = 6f + (idx % 3) * 2.5f
        path.reset()
        path.moveTo(x, y + s * 0.35f)
        path.cubicTo(x - s, y - s * 0.4f, x - s * 0.55f, y - s * 1.15f, x, y - s * 0.45f)
        path.cubicTo(x + s * 0.55f, y - s * 1.15f, x + s, y - s * 0.4f, x, y + s * 0.35f)
        path.close()
        drawPath(path, color = colors[idx % colors.size].copy(alpha = 0.36f))
    }
}

private fun DrawScope.drawLoginSparkles(
    particles: List<LoginParticle>,
    twinkle: Float,
    colors: List<Color>
) {
    particles.forEachIndexed { idx, p ->
        val alpha = if (idx % 2 == 0) twinkle else (1.3f - twinkle).coerceIn(0.3f, 0.9f)
        val cx = p.xFraction * size.width
        val cy = p.yOffset * size.height * 0.45f + 24f
        drawCircle(
            color = colors[idx % colors.size].copy(alpha = alpha * 0.45f),
            radius = p.radius * 1.2f,
            center = Offset(cx, cy)
        )
    }
}
