package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Post
import com.example.games.BrickGameMode
import com.example.games.BrickGameType
import com.example.games.BrickSnapshot
import com.example.games.MAX_BRICK_LEVEL
import com.example.games.decodeBrickPreviewGrid
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.VoiceNotePlayer
import kotlinx.coroutines.launch

/**
 * Resolves the BrickGameType for both new structured game posts and legacy posts
 * posted under category "Brick Games".
 */
fun resolvePostBrickGame(post: Post): BrickGameType? {
    if (!post.gameType.isNullOrBlank()) {
        return BrickGameType.fromRaw(post.gameType)
    }
    if (post.category.equals("Brick Games", ignoreCase = true) ||
        post.hashtags.any { it.contains("BrickGame", ignoreCase = true) }
    ) {
        return BrickGameType.findByTitleOrRaw("${post.title} ${post.body}")
    }
    return null
}

@Composable
fun BrickFeedResultCard(
    post: Post,
    gameType: BrickGameType,
    onPlayGame: (BrickGameType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voicePlayer = remember(post.id) { VoiceNotePlayer() }
    var voicePlaying by remember(post.id) { mutableStateOf(false) }
    var voiceError by remember(post.id) { mutableStateOf<String?>(null) }

    DisposableEffect(post.id) {
        onDispose { voicePlayer.stop() }
    }

    val mode = remember(post.gameMode) { BrickGameMode.fromRaw(post.gameMode ?: "SOLO") }
    val previewSnapshot = remember(post.gamePreviewGrid) {
        val raw = post.gamePreviewGrid
        if (raw.isNullOrBlank()) null
        else BrickSnapshot(grid = decodeBrickPreviewGrid(raw))
    }
    val hasVoice = !post.gameVoiceAudio.isNullOrBlank()
    val oppName = post.gameOpponentName
    val oppScore = post.gameOpponentScore
    val matchBadge = when {
        oppName.isNullOrBlank() || oppScore == null -> null
        post.gameScore > oppScore -> "🏆 VICTORY vs $oppName ($oppScore)"
        post.gameScore < oppScore -> "vs $oppName ($oppScore)"
        else -> "🤝 DRAW vs $oppName ($oppScore)"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepNavy,
        border = BorderStroke(1.5.dp, LiteraryGold.copy(alpha = 0.85f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onPlayGame(gameType) }
            .testTag("feed_brick_game_card_${post.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1A2242), Color(0xFF28325D), Color(0xFF181E38))
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top header row: Badge + Game Title + Mode Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = LiteraryGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "BRICK GAME 9999",
                        color = LiteraryGold,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = LiteraryGold) {
                    Text(
                        text = mode.badge,
                        color = DeepNavy,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Middle row: Exact LCD preview (if captured) + Game stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (previewSnapshot != null) {
                    Box(
                        modifier = Modifier
                            .width(68.dp)
                            .aspectRatio(0.5f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(LcdBg)
                            .border(2.dp, LcdSolid, RoundedCornerShape(8.dp))
                            .padding(3.dp)
                    ) {
                        LcdMatrixCanvas(snapshot = previewSnapshot, modifier = Modifier.fillMaxSize())
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LcdBg,
                        border = BorderStroke(2.dp, LcdSolid),
                        modifier = Modifier.size(66.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(gameType.emoji, fontSize = 30.sp)
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${gameType.emoji} ${gameType.title}",
                        color = PureWhite,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (post.gameScore > 0L || post.gameLevel > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameStatPill(label = "SCORE", value = "${post.gameScore}", highlight = true)
                            if (post.gameLevel > 0) {
                                GameStatPill(label = "LVL", value = "${post.gameLevel}/$MAX_BRICK_LEVEL")
                            }
                            if (post.gameBestScore > 0L) {
                                GameStatPill(label = "BEST", value = "${post.gameBestScore}")
                            }
                        }
                    }
                    if (matchBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (matchBadge.startsWith("🏆")) EmeraldSuccess.copy(alpha = 0.22f) else Color(0x33FFFFFF),
                            border = BorderStroke(1.dp, if (matchBadge.startsWith("🏆")) EmeraldSuccess else Color(0x55FFFFFF))
                        ) {
                            Text(
                                text = matchBadge,
                                color = if (matchBadge.startsWith("🏆")) Color(0xFF8EF5BE) else Color(0xFFDDE3FA),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (post.gameRecordedFrames > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Videocam, null, tint = Color(0xFFFFB2C2), modifier = Modifier.size(14.dp))
                            Text(
                                text = "Recorded ${post.gameRecordedFrames} frames",
                                color = Color(0xFFD5DCF8),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // Optional playable voice commentary bar directly in the feed!
            if (hasVoice) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (voicePlaying) EmeraldSuccess.copy(alpha = 0.24f) else Color(0x28FFFFFF),
                    border = BorderStroke(1.dp, if (voicePlaying) EmeraldSuccess else Color(0x44FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (voicePlaying) EmeraldSuccess else LiteraryGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = voiceError ?: if (voicePlaying) "Playing voice commentary..." else "🎙️ Voice Commentary (${post.gameVoiceSec}s)",
                                color = PureWhite,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val started = voicePlayer.playOrPauseAsync(
                                        context = context,
                                        id = "post_game_voice_${post.id}",
                                        base64Audio = post.gameVoiceAudio.orEmpty(),
                                        onCompletion = { voicePlaying = false },
                                        onError = { msg -> voiceError = msg; voicePlaying = false }
                                    )
                                    voicePlaying = started
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("feed_game_voice_play_${post.id}")
                        ) {
                            Icon(
                                imageVector = if (voicePlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (voicePlaying) "Pause commentary" else "Play commentary",
                                tint = LiteraryGold
                            )
                        }
                    }
                }
            }

            // Prominent clickable Play button that opens this exact game!
            Button(
                onClick = { onPlayGame(gameType) },
                colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("feed_play_game_button_${post.id}")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "PLAY ${gameType.shortTitle.uppercase()} NOW",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GameStatPill(label: String, value: String, highlight: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlight) LiteraryGold.copy(alpha = 0.2f) else Color(0x22FFFFFF),
        border = BorderStroke(1.dp, if (highlight) LiteraryGold.copy(alpha = 0.65f) else Color(0x33FFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = if (highlight) LiteraryGold else Color(0xFFBFC8E8),
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                color = if (highlight) PureWhite else Color(0xFFE7ECFF),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}
