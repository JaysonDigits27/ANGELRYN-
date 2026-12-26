package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PyramidQuizPlayer
import com.example.data.QuizAnimal
import com.example.data.computeRacerTrackProgress
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

/**
 * Pure 2D vector drawing for each playable animal mascot inside the Kahoot 2D Quiz Race.
 */
fun DrawScope.drawAnimalMascot2D(
    animal: QuizAnimal,
    center: Offset,
    radius: Float,
    eliminated: Boolean
) {
    val body = Color(animal.bodyHex).let { if (eliminated) it.copy(alpha = 0.45f) else it }
    val accent = Color(animal.accentHex).let { if (eliminated) it.copy(alpha = 0.55f) else it }
    val dark = Color(0xFF0F172A)

    // Soft shadow beneath racer
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(center.x - radius * 0.85f, center.y + radius * 0.65f),
        size = Size(radius * 1.7f, radius * 0.42f)
    )

    when (animal) {
        QuizAnimal.FOX, QuizAnimal.CAT -> {
            // Pointed triangular ears
            val leftEar = Path().apply {
                moveTo(center.x - radius * 0.78f, center.y - radius * 0.2f)
                lineTo(center.x - radius * 0.92f, center.y - radius * 1.05f)
                lineTo(center.x - radius * 0.15f, center.y - radius * 0.65f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(center.x + radius * 0.78f, center.y - radius * 0.2f)
                lineTo(center.x + radius * 0.92f, center.y - radius * 1.05f)
                lineTo(center.x + radius * 0.15f, center.y - radius * 0.65f)
                close()
            }
            drawPath(leftEar, color = body)
            drawPath(rightEar, color = body)
            drawCircle(color = body, radius = radius, center = center)
            drawOval(
                color = accent,
                topLeft = Offset(center.x - radius * 0.58f, center.y + radius * 0.05f),
                size = Size(radius * 1.16f, radius * 0.72f)
            )
        }
        QuizAnimal.BUNNY -> {
            drawOval(
                color = body,
                topLeft = Offset(center.x - radius * 0.68f, center.y - radius * 1.65f),
                size = Size(radius * 0.48f, radius * 1.15f)
            )
            drawOval(
                color = body,
                topLeft = Offset(center.x + radius * 0.20f, center.y - radius * 1.65f),
                size = Size(radius * 0.48f, radius * 1.15f)
            )
            drawOval(
                color = accent,
                topLeft = Offset(center.x - radius * 0.56f, center.y - radius * 1.45f),
                size = Size(radius * 0.24f, radius * 0.8f)
            )
            drawOval(
                color = accent,
                topLeft = Offset(center.x + radius * 0.32f, center.y - radius * 1.45f),
                size = Size(radius * 0.24f, radius * 0.8f)
            )
            drawCircle(color = body, radius = radius, center = center)
        }
        QuizAnimal.PANDA, QuizAnimal.KOALA -> {
            val earRadius = if (animal == QuizAnimal.KOALA) radius * 0.52f else radius * 0.4f
            drawCircle(color = accent, radius = earRadius, center = Offset(center.x - radius * 0.75f, center.y - radius * 0.7f))
            drawCircle(color = accent, radius = earRadius, center = Offset(center.x + radius * 0.75f, center.y - radius * 0.7f))
            drawCircle(color = body, radius = radius, center = center)
            if (animal == QuizAnimal.PANDA) {
                drawCircle(color = dark, radius = radius * 0.28f, center = Offset(center.x - radius * 0.35f, center.y - radius * 0.1f))
                drawCircle(color = dark, radius = radius * 0.28f, center = Offset(center.x + radius * 0.35f, center.y - radius * 0.1f))
            }
        }
        QuizAnimal.DOG -> {
            // Floppy side ears
            drawOval(
                color = Color(0xFF78350F),
                topLeft = Offset(center.x - radius * 1.18f, center.y - radius * 0.45f),
                size = Size(radius * 0.45f, radius * 0.95f)
            )
            drawOval(
                color = Color(0xFF78350F),
                topLeft = Offset(center.x + radius * 0.73f, center.y - radius * 0.45f),
                size = Size(radius * 0.45f, radius * 0.95f)
            )
            drawCircle(color = body, radius = radius, center = center)
            drawCircle(color = accent, radius = radius * 0.45f, center = Offset(center.x, center.y + radius * 0.25f))
        }
        QuizAnimal.LION -> {
            // Golden-brown fluffy mane behind head
            drawCircle(color = accent, radius = radius * 1.24f, center = center)
            drawCircle(color = body, radius = radius * 0.92f, center = center)
        }
        QuizAnimal.OWL -> {
            drawCircle(color = body, radius = radius, center = center)
            drawCircle(color = Color.White, radius = radius * 0.34f, center = Offset(center.x - radius * 0.34f, center.y - radius * 0.1f))
            drawCircle(color = Color.White, radius = radius * 0.34f, center = Offset(center.x + radius * 0.34f, center.y - radius * 0.1f))
            // Beak
            val beak = Path().apply {
                moveTo(center.x - radius * 0.16f, center.y + radius * 0.08f)
                lineTo(center.x + radius * 0.16f, center.y + radius * 0.08f)
                lineTo(center.x, center.y + radius * 0.38f)
                close()
            }
            drawPath(beak, color = Color(0xFFFBBF24))
        }
        QuizAnimal.FROG -> {
            drawCircle(color = body, radius = radius * 0.36f, center = Offset(center.x - radius * 0.48f, center.y - radius * 0.78f))
            drawCircle(color = body, radius = radius * 0.36f, center = Offset(center.x + radius * 0.48f, center.y - radius * 0.78f))
            drawCircle(color = body, radius = radius, center = center)
        }
        QuizAnimal.DRAGON -> {
            val leftWing = Path().apply {
                moveTo(center.x - radius * 0.7f, center.y)
                lineTo(center.x - radius * 1.35f, center.y - radius * 0.55f)
                lineTo(center.x - radius * 0.95f, center.y + radius * 0.3f)
                close()
            }
            drawPath(leftWing, color = Color(0xFF047857))
            drawCircle(color = body, radius = radius, center = center)
            // Small golden horns
            drawCircle(color = LiteraryGold, radius = radius * 0.18f, center = Offset(center.x - radius * 0.42f, center.y - radius * 0.92f))
            drawCircle(color = LiteraryGold, radius = radius * 0.18f, center = Offset(center.x + radius * 0.42f, center.y - radius * 0.92f))
        }
    }

    // Crisp rim outline
    drawCircle(
        color = if (eliminated) RosePoetry else Color.White.copy(alpha = 0.85f),
        radius = radius,
        center = center,
        style = Stroke(width = 2.4f)
    )

    // Eyes
    val eyeY = if (animal == QuizAnimal.FROG) center.y - radius * 0.78f else center.y - radius * 0.12f
    val eyeSpread = if (animal == QuizAnimal.FROG) radius * 0.48f else radius * 0.34f
    val eyeR = radius * 0.14f
    drawCircle(color = dark, radius = eyeR, center = Offset(center.x - eyeSpread, eyeY))
    drawCircle(color = dark, radius = eyeR, center = Offset(center.x + eyeSpread, eyeY))
    drawCircle(color = Color.White, radius = eyeR * 0.38f, center = Offset(center.x - eyeSpread + 1.5f, eyeY - 1.5f))
    drawCircle(color = Color.White, radius = eyeR * 0.38f, center = Offset(center.x + eyeSpread + 1.5f, eyeY - 1.5f))

    // Cute nose (non-owl)
    if (animal != QuizAnimal.OWL) {
        drawCircle(color = dark, radius = radius * 0.12f, center = Offset(center.x, center.y + radius * 0.22f))
    }

    // Eliminated red X overlay
    if (eliminated) {
        drawLine(
            color = RosePoetry,
            start = Offset(center.x - radius * 0.55f, center.y - radius * 0.55f),
            end = Offset(center.x + radius * 0.55f, center.y + radius * 0.55f),
            strokeWidth = 5f
        )
        drawLine(
            color = RosePoetry,
            start = Offset(center.x + radius * 0.55f, center.y - radius * 0.55f),
            end = Offset(center.x - radius * 0.55f, center.y + radius * 0.55f),
            strokeWidth = 5f
        )
    }
}

/**
 * Interactive 2D Avatar selector so players pick their favorite 2D animal racer & customize nickname.
 */
@Composable
fun AnimalCharacterPickerRow(
    selectedAnimal: QuizAnimal,
    onSelectAnimal: (QuizAnimal) -> Unit,
    accentColor: Color,
    textColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuizAnimal.entries.forEach { animal ->
            val selected = animal == selectedAnimal
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) accentColor.copy(alpha = 0.24f) else PureWhite.copy(alpha = 0.08f),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) accentColor else PureWhite.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectAnimal(animal) }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Canvas(modifier = Modifier.size(34.dp)) {
                        drawAnimalMascot2D(
                            animal = animal,
                            center = Offset(size.width / 2f, size.height * 0.58f),
                            radius = size.minDimension * 0.34f,
                            eliminated = false
                        )
                    }
                    Text(
                        text = animal.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) accentColor else textColor
                    )
                }
            }
        }
    }
}

/**
 * Live 2D Race Track Canvas showing all racers' 2D animal mascots racing horizontally by rank & score.
 * Eliminated players show a visible "OUT" badge and pause while keeping their score & rank visible.
 */
@Composable
fun PyramidQuiz2DRaceTrackCanvas(
    rankedPlayers: List<PyramidQuizPlayer>,
    currentUserId: String,
    questionCount: Int,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color
) {
    val displayed = rankedPlayers.take(12)
    val topScore = displayed.maxOfOrNull { it.score } ?: 0L

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0A142B),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B1836), Color(0xFF132752), Color(0xFF0D1D3E))
                    )
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "2D Animal Race Track (${rankedPlayers.size} racers)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = "FINISH 🏆",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = LiteraryGold
                )
            }

            if (displayed.isEmpty()) {
                Text(
                    text = "Waiting for racers to pick their 2D animal & join the track...",
                    style = MaterialTheme.typography.bodySmall,
                    color = subTextColor,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                displayed.forEachIndexed { idx, player ->
                    val targetFraction = computeRacerTrackProgress(player, questionCount, topScore)
                    val animFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = tween(durationMillis = 550),
                        label = "racer_pos_${player.userId}"
                    )
                    val isMe = player.userId == currentUserId
                    val animal = player.animalEnum()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (player.eliminated) RosePoetry.copy(alpha = 0.12f)
                                else if (isMe) accentColor.copy(alpha = 0.16f)
                                else PureWhite.copy(alpha = 0.06f)
                            )
                            .border(
                                width = if (isMe) 1.dp else 0.5.dp,
                                color = if (player.eliminated) RosePoetry.copy(alpha = 0.5f)
                                else if (isMe) accentColor.copy(alpha = 0.7f)
                                else PureWhite.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Rank Badge
                        Surface(
                            shape = CircleShape,
                            color = when (idx) {
                                0 -> LiteraryGold
                                1 -> Color(0xFFE2E8F0)
                                2 -> Color(0xFFF59E0B)
                                else -> PureWhite.copy(alpha = 0.16f)
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (idx <= 2) DeepNavy else textColor
                                )
                            }
                        }

                        // Nickname + Status
                        Column(modifier = Modifier.width(86.dp)) {
                            Text(
                                text = if (isMe) "${player.effectiveNickname()} *" else player.effectiveNickname(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (player.eliminated) RosePoetry else textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (player.eliminated) "OUT • ${player.score} pts"
                                else if (player.streak >= 2) "🔥x${player.streak} • ${player.score} pts"
                                else "${player.score} pts",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (player.eliminated) RosePoetry else EmeraldSuccess,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // 2D Track Canvas with animated 2D Animal Mascot
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val trackY = size.height * 0.56f
                                // Track road
                                drawRoundRect(
                                    color = Color(0xFF1E293B),
                                    topLeft = Offset(0f, size.height * 0.22f),
                                    size = Size(size.width, size.height * 0.56f),
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                                // Dashed center line
                                val dashW = 14f
                                var x = 8f
                                while (x < size.width - 14f) {
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.22f),
                                        start = Offset(x, trackY),
                                        end = Offset((x + dashW * 0.55f).coerceAtMost(size.width - 12f), trackY),
                                        strokeWidth = 2f
                                    )
                                    x += dashW
                                }
                                // Checkered finish stripe on far right
                                val finX = size.width - 10f
                                for (row in 0..3) {
                                    drawRect(
                                        color = if (row % 2 == 0) Color.White else DeepNavy,
                                        topLeft = Offset(finX, size.height * 0.22f + row * (size.height * 0.14f)),
                                        size = Size(6f, size.height * 0.14f)
                                    )
                                }
                                // Racer X position along track
                                val usableW = (size.width - 34f).coerceAtLeast(10f)
                                val racerX = 16f + usableW * animFraction
                                val racerRadius = (size.height * 0.31f).coerceAtLeast(9f)
                                drawAnimalMascot2D(
                                    animal = animal,
                                    center = Offset(racerX, trackY),
                                    radius = racerRadius,
                                    eliminated = player.eliminated
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
