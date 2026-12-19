package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AngelAiConfig
import com.example.data.AngelAiDailyStats
import com.example.data.AngelAiErrorLog
import com.example.data.AngelAiPersonalityPreset
import com.example.data.dateTimeLabel
import com.example.data.manilaDateKey
import com.example.ui.components.AngelAiBadge
import com.example.ui.components.AngelAiMascotAvatar
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold

/**
 * Founder-only control panel section for managing ANGEL AI availability,
 * personality & system instructions, usage limits, aggregated statistics,
 * and sanitized technical error monitoring.
 * Private user AI chat messages are never exposed here.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FounderAngelAiSection(
    config: AngelAiConfig,
    dailyStats: List<AngelAiDailyStats>,
    recentErrors: List<AngelAiErrorLog>,
    onSaveConfig: (AngelAiConfig) -> Unit,
    onClearErrorLogs: () -> Unit
) {
    var enabled by remember(config.enabled) { mutableStateOf(config.enabled) }
    var availabilityStatus by remember(config.availabilityStatus) { mutableStateOf(config.availabilityStatus) }
    var availabilityNotice by remember(config.availabilityNotice) { mutableStateOf(config.availabilityNotice) }
    var presetKey by remember(config.personalityPreset) { mutableStateOf(config.personalityPreset) }
    var systemInstruction by remember(config.systemInstruction) { mutableStateOf(config.systemInstruction) }
    var welcomeMessage by remember(config.welcomeMessage) { mutableStateOf(config.welcomeMessage) }
    var dailyLimitDraft by remember(config.dailyMessageLimit) { mutableStateOf(config.dailyMessageLimit.toString()) }
    var historyTurnsDraft by remember(config.maxHistoryTurns) { mutableStateOf(config.maxHistoryTurns.toString()) }
    var maxTokensDraft by remember(config.maxOutputTokens) { mutableStateOf(config.maxOutputTokens.toString()) }

    val todayKey = remember { manilaDateKey() }
    val todayStats = dailyStats.firstOrNull { it.dateKey == todayKey }
    val totalMsgs14d = dailyStats.sumOf { it.totalMessages }
    val totalRegens14d = dailyStats.sumOf { it.totalRegenerations }
    val totalErrs14d = dailyStats.sumOf { it.totalErrors }
    val errRatePct = if (totalMsgs14d + totalErrs14d > 0L) {
        ((totalErrs14d.toDouble() / (totalMsgs14d + totalErrs14d).toDouble()) * 100.0).toInt()
    } else 0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header + Master Toggle
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AngelAiMascotAvatar(
                        sizeDp = 50,
                        showStatusDot = true,
                        availabilityStatus = availabilityStatus,
                        enabled = enabled
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("ANGEL AI Control Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            AngelAiBadge()
                        }
                        Text(
                            text = "Private user chats remain isolated; only aggregated stats & sanitized errors are shown.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable ANGEL AI in Chat", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (enabled) "Members can chat with ANGEL AI." else "Paused for all members.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (enabled) EmeraldSuccess else MaterialTheme.colorScheme.error
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        modifier = Modifier.testTag("founder_angel_ai_enable_switch")
                    )
                }

                Text("Availability Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ONLINE" to "Online", "BUSY" to "Busy", "MAINTENANCE" to "Maintenance").forEach { (key, label) ->
                        FilterChip(
                            selected = availabilityStatus == key,
                            onClick = { availabilityStatus = key },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = availabilityNotice,
                    onValueChange = { availabilityNotice = it.take(240) },
                    label = { Text("Availability Notice (optional)") },
                    placeholder = { Text("e.g., Updating ANGEL AI features, back shortly!") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Aggregated Usage Stats (Privacy-Safe)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Aggregated Usage Statistics (No Private Messages)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AngelStatTile("Today Msgs", "${todayStats?.totalMessages ?: 0L}", EmeraldSuccess, Modifier.weight(1f))
                    AngelStatTile("14d Msgs", "$totalMsgs14d", LavenderAccent, Modifier.weight(1f))
                    AngelStatTile("Regens", "$totalRegens14d", LiteraryGold, Modifier.weight(1f))
                    AngelStatTile("Error Rate", "$errRatePct%", if (errRatePct >= 10) MaterialTheme.colorScheme.error else EmeraldSuccess, Modifier.weight(1f))
                }
                if (dailyStats.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        dailyStats.take(5).forEach { day ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(day.dateKey, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${day.totalMessages} msgs • ${day.totalRegenerations} regens • ${day.totalErrors} errs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Personality & System Instructions
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Personality & System Instructions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AngelAiPersonalityPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = presetKey.equals(preset.key, ignoreCase = true),
                            onClick = {
                                presetKey = preset.key
                                if (preset != AngelAiPersonalityPreset.CUSTOM && preset.instruction.isNotBlank()) {
                                    systemInstruction = preset.instruction
                                }
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = systemInstruction,
                    onValueChange = {
                        systemInstruction = it.take(2000)
                        presetKey = AngelAiPersonalityPreset.CUSTOM.key
                    },
                    label = { Text("System Instructions (${systemInstruction.length}/2000)") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = welcomeMessage,
                    onValueChange = { welcomeMessage = it.take(400) },
                    label = { Text("Welcome Greeting (${welcomeMessage.length}/400)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Usage Limits
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Usage Limits", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyLimitDraft,
                        onValueChange = { dailyLimitDraft = it.filter(Char::isDigit).take(3) },
                        label = { Text("Daily / User (0=∞)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = historyTurnsDraft,
                        onValueChange = { historyTurnsDraft = it.filter(Char::isDigit).take(2) },
                        label = { Text("Memory Turns") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxTokensDraft,
                        onValueChange = { maxTokensDraft = it.filter(Char::isDigit).take(4) },
                        label = { Text("Max Tokens") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        onSaveConfig(
                            AngelAiConfig(
                                enabled = enabled,
                                availabilityStatus = availabilityStatus,
                                availabilityNotice = availabilityNotice.trim(),
                                personalityPreset = presetKey,
                                systemInstruction = systemInstruction.trim(),
                                dailyMessageLimit = (dailyLimitDraft.toLongOrNull() ?: 0L).coerceIn(0L, 500L),
                                maxHistoryTurns = (historyTurnsDraft.toLongOrNull() ?: 16L).coerceIn(2L, 30L),
                                maxOutputTokens = (maxTokensDraft.toLongOrNull() ?: 1024L).coerceIn(256L, 2048L),
                                welcomeMessage = welcomeMessage.trim()
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("founder_save_angel_ai_config_button")
                ) {
                    Icon(Icons.Default.Save, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save ANGEL AI Settings")
                }
            }
        }

        // Technical Error Monitoring (Sanitized)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Technical Error Monitor (${recentErrors.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (recentErrors.isNotEmpty()) {
                        OutlinedButton(onClick = onClearErrorLogs) {
                            Icon(Icons.Default.DeleteSweep, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
                if (recentErrors.isEmpty()) {
                    Text(
                        text = "No recent technical errors recorded. All systems running smoothly!",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSuccess
                    )
                } else {
                    recentErrors.take(15).forEach { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${err.errorType} • ${err.modelName.ifBlank { "gemini" }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = err.sanitizedMessage,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = err.createdAt.dateTimeLabel(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AngelStatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
