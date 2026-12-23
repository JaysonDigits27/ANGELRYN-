package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WilmaSearchUiState
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

private data class AiDirectoryEntry(
    val mention: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector,
    val tag: String
)

/**
 * Calm, non-pushy `@` AI Directory shown inside Search bars whenever the user types `@`:
 * - @Angel AI -> Chat & Poetry Companion
 * - @Merlita AI -> Friend Pyramid • Guess the Impostor
 * - @Wilma AI -> Search Helper (gentle helper right inside the Search bar)
 */
@Composable
fun SearchAtAiDirectoryStrip(
    onPickAngelAi: () -> Unit,
    onPickMerlitaAi: () -> Unit,
    onPickWilmaAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = listOf(
        AiDirectoryEntry(
            mention = "@Angel AI",
            title = "Angel AI",
            subtitle = "Chat & Poetry Companion",
            accent = LiteraryGold,
            icon = Icons.Default.AutoAwesome,
            tag = "search_at_angel_ai"
        ),
        AiDirectoryEntry(
            mention = "@Merlita AI",
            title = "Merlita AI",
            subtitle = "Friend Pyramid • Guess the Impostor",
            accent = RosePoetry,
            icon = Icons.Default.ChangeHistory,
            tag = "search_at_merlita_ai"
        ),
        AiDirectoryEntry(
            mention = "@Wilma AI",
            title = "Wilma AI",
            subtitle = "Search Helper (no pressure, here to help)",
            accent = EmeraldSuccess,
            icon = Icons.Default.Search,
            tag = "search_at_wilma_ai"
        )
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_at_ai_directory")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "ANGELRYN AI Helpers — pick one if you'd like",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            entries.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = item.accent.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, item.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            when (item.tag) {
                                "search_at_angel_ai" -> onPickAngelAi()
                                "search_at_merlita_ai" -> onPickMerlitaAi()
                                else -> onPickWilmaAi()
                            }
                        }
                        .testTag(item.tag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = item.accent.copy(alpha = 0.22f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = item.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.mention,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Calm, dismissible Wilma AI helper card shown ONLY after the user taps `@Wilma AI`
 * or explicitly submits `@wilma ...` in the Search bar.
 */
@Composable
fun WilmaSearchHelperCard(
    state: WilmaSearchUiState,
    onRetry: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state is WilmaSearchUiState.Idle) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EmeraldSuccess.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wilma_search_helper_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldSuccess.copy(alpha = 0.25f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Wilma AI",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Wilma AI • Search Helper",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val q = when (state) {
                            is WilmaSearchUiState.Loading -> state.query
                            is WilmaSearchUiState.Streaming -> state.query
                            is WilmaSearchUiState.Success -> state.query
                            is WilmaSearchUiState.Error -> state.query
                            WilmaSearchUiState.Idle -> ""
                        }
                        if (q.isNotBlank()) {
                            Text(
                                text = "Helping find: \"$q\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("wilma_search_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Wilma AI",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            when (state) {
                is WilmaSearchUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldSuccess
                        )
                        Text(
                            text = "Wilma is gently scanning matching results for you...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is WilmaSearchUiState.Streaming -> {
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is WilmaSearchUiState.Success -> {
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is WilmaSearchUiState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = RosePoetry
                    )
                    TextButton(
                        onClick = { onRetry(state.query) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Try Again", color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                    }
                }
                WilmaSearchUiState.Idle -> Unit
            }
        }
    }
}
