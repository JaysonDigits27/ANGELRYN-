package com.example.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.BRICK_COLS
import com.example.games.BRICK_ROWS
import com.example.games.BrickReplay
import com.example.games.BrickSnapshot
import com.example.games.MAX_BRICK_LEVEL
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.VoiceNotePlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val LcdBg = Color(0xFFA2B38B)
internal val LcdGhost = Color(0xFF8EA076)
internal val LcdSolid = Color(0xFF1F2A14)
internal val LcdActive = Color(0xFF0E1508)
internal val LcdAccent = Color(0xFF3E4F28)
internal val ConsoleBodyDark = Color(0xFF1D243C)
internal val ConsoleBodyLight = Color(0xFF2B3556)

@Composable
internal fun BrickLevelSelectorCard(
    selectedLevel: Int,
    onSelectLevel: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Start Level (1–$MAX_BRICK_LEVEL)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when {
                    selectedLevel >= 300 -> RosePoetry
                    selectedLevel >= 3 -> LiteraryGold
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Text(
                    text = when {
                        selectedLevel >= 300 -> "LVL 300 MASTER"
                        selectedLevel >= 3 -> "CHALLENGE LVL $selectedLevel"
                        else -> "LVL $selectedLevel"
                    },
                    color = if (selectedLevel >= 300) PureWhite else if (selectedLevel >= 3) Color(0xFF1C1B3A) else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = { onSelectLevel((selectedLevel - 1).coerceAtLeast(1)) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("brick_level_minus")
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease start level")
            }
            Slider(
                value = selectedLevel.toFloat(),
                onValueChange = { onSelectLevel(it.toInt().coerceIn(1, MAX_BRICK_LEVEL)) },
                valueRange = 1f..MAX_BRICK_LEVEL.toFloat(),
                modifier = Modifier.weight(1f).testTag("brick_level_slider")
            )
            IconButton(
                onClick = { onSelectLevel((selectedLevel + 1).coerceAtMost(MAX_BRICK_LEVEL)) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("brick_level_plus")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase start level")
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(1, 3, 10, 50, 100, 200, 300).forEach { preset ->
                FilterChip(
                    selected = selectedLevel == preset,
                    onClick = { onSelectLevel(preset) },
                    label = {
                        Text(
                            text = if (preset == 300) "300 ★" else if (preset == 3) "3 Challenge" else "$preset",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (preset == 3 || preset == 300) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("brick_level_preset_$preset")
                )
            }
        }
    }
}

@Composable
internal fun DPadButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tag: String,
    onClick: () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }

    Surface(
        shape = CircleShape,
        color = if (pressed) Color(0xFF5668A3) else Color(0xFF3A456A),
        border = BorderStroke(1.5.dp, if (pressed) LiteraryGold else Color(0x88FFFFFF)),
        shadowElevation = if (pressed) 1.dp else 4.dp,
        modifier = Modifier
            .size(48.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnClick()
                    val repeatJob = scope.launch {
                        delay(150L)
                        while (true) {
                            currentOnClick()
                            delay(72L)
                        }
                    }
                    waitForUpOrCancellation()
                    repeatJob.cancel()
                    pressed = false
                }
            }
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = PureWhite, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun LcdStatLabel(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = LcdSolid,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp
        )
        Text(
            text = value,
            color = LcdActive,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
internal fun LcdMatrixCanvas(snapshot: BrickSnapshot, modifier: Modifier = Modifier) {
    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.MONOSPACE
            isFakeBoldText = true
        }
    }
    val strokeBold = remember { Stroke(width = 2.5f) }
    val strokeMed = remember { Stroke(width = 2.0f) }
    val strokeThin = remember { Stroke(width = 1.0f) }
    val ghostOuter = remember { LcdGhost.copy(alpha = 0.34f) }
    val accentOutline = remember { LcdAccent.copy(alpha = 0.88f) }
    val accentInner = remember { LcdAccent.copy(alpha = 0.48f) }
    val solidHatch = remember { LcdSolid.copy(alpha = 0.82f) }
    val hasLabels = snapshot.cellLabels.isNotEmpty()

    Canvas(modifier = modifier) {
        val cellW = size.width / BRICK_COLS
        val cellH = size.height / BRICK_ROWS
        val minCell = minOf(cellW, cellH)
        val pad = minCell * 0.08f
        val w = cellW - pad * 2f
        val h = cellH - pad * 2f
        val grid = snapshot.grid
        if (hasLabels) textPaint.textSize = minCell * 0.62f

        for (y in 0 until BRICK_ROWS) {
            val rowOff = y * BRICK_COLS
            val top = y * cellH + pad
            for (x in 0 until BRICK_COLS) {
                val idx = rowOff + x
                val v = if (idx < grid.size) grid[idx] else 0
                val left = x * cellW + pad
                when (v) {
                    0 -> {
                        drawRect(color = ghostOuter, topLeft = Offset(left, top), size = Size(w, h), style = strokeThin)
                    }
                    2 -> {
                        drawRect(color = LcdActive, topLeft = Offset(left, top), size = Size(w, h), style = strokeBold)
                        drawRect(color = LcdActive, topLeft = Offset(left + w * 0.16f, top + h * 0.16f), size = Size(w * 0.68f, h * 0.68f))
                    }
                    1 -> {
                        drawRect(color = LcdSolid, topLeft = Offset(left, top), size = Size(w, h), style = strokeMed)
                        drawRect(color = LcdSolid, topLeft = Offset(left + w * 0.24f, top + h * 0.24f), size = Size(w * 0.52f, h * 0.52f))
                    }
                    3 -> {
                        drawRect(color = accentOutline, topLeft = Offset(left, top), size = Size(w, h), style = strokeMed)
                        drawRect(color = accentInner, topLeft = Offset(left + w * 0.36f, top + h * 0.36f), size = Size(w * 0.28f, h * 0.28f))
                    }
                    4 -> {
                        drawRect(color = solidHatch, topLeft = Offset(left, top), size = Size(w, h), style = strokeMed)
                        drawLine(LcdSolid, Offset(left + 2f, top + 2f), Offset(left + w - 2f, top + h - 2f), strokeWidth = 2.0f)
                        drawLine(LcdSolid, Offset(left + w - 2f, top + 2f), Offset(left + 2f, top + h - 2f), strokeWidth = 2.0f)
                    }
                    5 -> {
                        drawRect(color = ghostOuter, topLeft = Offset(left, top), size = Size(w, h), style = strokeThin)
                        drawCircle(color = LcdActive, radius = minOf(w, h) * 0.30f, center = Offset(left + w / 2f, top + h / 2f))
                    }
                    6 -> {
                        drawRect(color = LcdActive, topLeft = Offset(left, top), size = Size(w, h), style = strokeBold)
                        drawRect(color = LcdSolid, topLeft = Offset(left + w * 0.24f, top + h * 0.24f), size = Size(w * 0.52f, h * 0.52f), style = strokeMed)
                        drawCircle(color = LcdActive, radius = minOf(w, h) * 0.14f, center = Offset(left + w / 2f, top + h / 2f))
                    }
                }
                if (hasLabels) {
                    val label = snapshot.cellLabels[idx]
                    if (!label.isNullOrEmpty()) {
                        textPaint.color = if (v == 1 || v == 2 || v == 4 || v == 6) LcdBg.toArgb() else LcdActive.toArgb()
                        val cx = x * cellW + cellW / 2f
                        val cy = y * cellH + cellH / 2f - ((textPaint.descent() + textPaint.ascent()) / 2f)
                        drawContext.canvas.nativeCanvas.drawText(label, cx, cy, textPaint)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BrickReplayDialog(
    replay: BrickReplay,
    playerName: String = "Player",
    onPostSnapshot: ((snapshot: BrickSnapshot, replay: BrickReplay, screenshotBase64: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voicePlayer = remember { VoiceNotePlayer() }
    val hasVoice = !replay.voiceAudioBase64.isNullOrBlank()
    var voicePlaying by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }

    var frameIndex by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }
    var fast by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { voicePlayer.stop() }
    }

    // Auto-start voice commentary when dialog opens (synced with replay)
    LaunchedEffect(replay.voiceAudioBase64) {
        val audio = replay.voiceAudioBase64
        if (!audio.isNullOrBlank()) {
            val started = voicePlayer.playOrPauseAsync(
                context = context,
                id = "replay_${replay.gameType.name}_${replay.finalScore}",
                base64Audio = audio,
                onCompletion = { voicePlaying = false },
                onError = { msg -> voiceError = msg; voicePlaying = false }
            )
            voicePlaying = started
        }
    }

    LaunchedEffect(playing, fast, replay.frames.size) {
        while (playing && replay.frames.isNotEmpty()) {
            delay(if (fast) 90L else 180L)
            frameIndex = if (frameIndex + 1 < replay.frames.size) frameIndex + 1 else 0
        }
    }

    val currentFrame = replay.frames.getOrNull(frameIndex.coerceIn(0, (replay.frames.size - 1).coerceAtLeast(0)))
    val replaySnap = remember(currentFrame) {
        if (currentFrame == null) BrickSnapshot()
        else BrickSnapshot(
            grid = IntArray(currentFrame.grid.size) { currentFrame.grid[it].toInt() },
            score = currentFrame.score,
            level = currentFrame.level
        )
    }
    var sliderPos by remember(frameIndex) {
        mutableFloatStateOf(if (replay.frames.size > 1) frameIndex.toFloat() / (replay.frames.size - 1) else 0f)
    }

    AlertDialog(
        onDismissRequest = {
            voicePlayer.stop()
            onDismiss()
        },
        title = { Text("Replay • ${replay.gameType.shortTitle} (${replay.finalScore} pts)") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(142.dp)
                        .aspectRatio(0.5f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(LcdBg)
                        .border(2.dp, LcdSolid, RoundedCornerShape(8.dp))
                        .padding(4.dp)
                ) {
                    LcdMatrixCanvas(snapshot = replaySnap, modifier = Modifier.fillMaxSize())
                }
                Text(
                    text = "Score: ${replaySnap.score} • LVL ${replaySnap.level} • Frame ${frameIndex + 1}/${replay.frames.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace
                )
                if (hasVoice) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (voicePlaying) EmeraldSuccess.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, if (voicePlaying) EmeraldSuccess else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.GraphicEq, null, tint = if (voicePlaying) EmeraldSuccess else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = voiceError ?: "Voice Commentary (${replay.voiceDurationSec}s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val nowPlaying = voicePlayer.playOrPauseAsync(
                                            context = context,
                                            id = "replay_${replay.gameType.name}_${replay.finalScore}",
                                            base64Audio = replay.voiceAudioBase64.orEmpty(),
                                            onCompletion = { voicePlaying = false },
                                            onError = { msg -> voiceError = msg; voicePlaying = false }
                                        )
                                        voicePlaying = nowPlaying
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(if (voicePlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/pause voice commentary")
                            }
                        }
                    }
                }
                Slider(
                    value = sliderPos,
                    onValueChange = { v ->
                        sliderPos = v
                        frameIndex = (v * (replay.frames.size - 1).coerceAtLeast(0)).toInt()
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { playing = !playing }) { Text(if (playing) "Pause" else "Play") }
                    OutlinedButton(onClick = { fast = !fast }) { Text(if (fast) "2x Speed" else "1x Speed") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        enabled = !exporting,
                        onClick = {
                            exporting = true
                            exportStatus = "Saving screenshot..."
                            scope.launch {
                                val bmp = com.example.games.BrickMediaExporter.renderBrickArcadeBitmap(
                                    snapshot = replaySnap,
                                    gameType = replay.gameType,
                                    mode = replay.mode,
                                    bestScore = replay.finalScore,
                                    playerName = playerName
                                )
                                val res = com.example.games.BrickMediaExporter.saveBitmapToGallery(context, bmp, replay.gameType)
                                bmp.recycle()
                                exportStatus = res.fold(
                                    onSuccess = { "✓ $it" },
                                    onFailure = { "Could not save shot: ${it.localizedMessage}" }
                                )
                                exporting = false
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("replay_save_shot_button")
                    ) { Text("Save Shot", fontSize = 11.sp, maxLines = 1) }

                    OutlinedButton(
                        enabled = !exporting,
                        onClick = {
                            exporting = true
                            exportStatus = "Exporting MP4 video..."
                            scope.launch {
                                val res = com.example.games.BrickMediaExporter.exportReplayToMp4AndSave(
                                    context = context,
                                    replay = replay,
                                    playerName = playerName
                                )
                                exportStatus = res.fold(
                                    onSuccess = { "✓ $it" },
                                    onFailure = { "Video unavailable on device — use Save Shot instead." }
                                )
                                exporting = false
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("replay_save_video_button")
                    ) { Text("Save MP4", fontSize = 11.sp, maxLines = 1) }
                }
                exportStatus?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (msg.startsWith("✓")) EmeraldSuccess else MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (onPostSnapshot != null) {
                    Button(
                        enabled = !exporting,
                        onClick = {
                            exporting = true
                            voicePlayer.stop()
                            scope.launch {
                                val bmp = com.example.games.BrickMediaExporter.renderBrickArcadeBitmap(
                                    snapshot = replaySnap,
                                    gameType = replay.gameType,
                                    mode = replay.mode,
                                    bestScore = replay.finalScore,
                                    playerName = playerName
                                )
                                val b64 = com.example.games.BrickMediaExporter.bitmapToPostJpegBase64(bmp)
                                bmp.recycle()
                                exporting = false
                                onPostSnapshot(replaySnap, replay, b64)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("replay_post_feed_button")
                    ) { Text("Post Screenshot + Replay to Feed") }
                }
                OutlinedButton(
                    onClick = {
                        voicePlayer.stop()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Close") }
            }
        }
    )
}
