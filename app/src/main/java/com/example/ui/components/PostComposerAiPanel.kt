package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiTaskKind
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderContainer
import com.example.viewmodel.AiUiState

val POETRY_TRANSLATION_LANGUAGES = listOf(
    "Tagalog",
    "English",
    "Taglish",
    "Ilocano",
    "Cebuano",
    "Hiligaynon",
    "Spanish"
)

data class SavedPoemDraft(
    val postTypeName: String,
    val category: String,
    val title: String,
    val body: String,
    val hashtags: String,
    val quoteBackground: String,
    val quoteFontStyle: String
)

object PoemDraftStore {
    private const val PREFS_NAME = "angelryn_poem_drafts"

    private fun key(uid: String, field: String): String =
        "${uid.ifBlank { "default" }}_$field"

    fun save(context: Context, uid: String, draft: SavedPoemDraft) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(key(uid, "type"), draft.postTypeName)
            .putString(key(uid, "category"), draft.category)
            .putString(key(uid, "title"), draft.title)
            .putString(key(uid, "body"), draft.body)
            .putString(key(uid, "tags"), draft.hashtags)
            .putString(key(uid, "bg"), draft.quoteBackground)
            .putString(key(uid, "font"), draft.quoteFontStyle)
            .apply()
    }

    fun load(context: Context, uid: String): SavedPoemDraft? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val title = prefs.getString(key(uid, "title"), "").orEmpty()
        val body = prefs.getString(key(uid, "body"), "").orEmpty()
        if (title.isBlank() && body.isBlank()) return null
        return SavedPoemDraft(
            postTypeName = prefs.getString(key(uid, "type"), "POEM").orEmpty(),
            category = prefs.getString(key(uid, "category"), "").orEmpty(),
            title = title,
            body = body,
            hashtags = prefs.getString(key(uid, "tags"), "#ANGELRYN #Poetry").orEmpty(),
            quoteBackground = prefs.getString(key(uid, "bg"), "midnight_navy").orEmpty(),
            quoteFontStyle = prefs.getString(key(uid, "font"), "SERIF").orEmpty()
        )
    }

    fun clear(context: Context, uid: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(key(uid, "type"))
            .remove(key(uid, "category"))
            .remove(key(uid, "title"))
            .remove(key(uid, "body"))
            .remove(key(uid, "tags"))
            .remove(key(uid, "bg"))
            .remove(key(uid, "font"))
            .apply()
    }
}

fun parseSuggestedTitles(raw: String): List<String> {
    return raw.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .filterNot { line ->
            line.lowercase().startsWith("here are") ||
                line.lowercase().startsWith("suggested title") ||
                line.endsWith(":")
        }
        .map { line ->
            line.replace(Regex("^(?:\\d+[.)\\-]\\s*|[-*•]\\s*)"), "")
                .trim('"', '\'', '“', '”', ' ')
        }
        .filter { it.length in 2..120 }
        .distinct()
        .take(5)
}

fun parseSuggestedHashtags(raw: String): List<String> {
    val matches = Regex("#[a-zA-Z0-9_]+").findAll(raw).map { it.value }.toList()
    if (matches.isNotEmpty()) return matches.distinct().take(10)
    return raw.split(Regex("[,\\s]+"))
        .map { it.trim().replace(Regex("[^a-zA-Z0-9_]"), "") }
        .filter { it.length >= 2 }
        .map { "#$it" }
        .distinct()
        .take(10)
}

fun formatPoemStanzas(raw: String): String {
    val normalized = raw.replace("\r\n", "\n")
    val trimmedLines = normalized.lines().map { it.trimEnd() }
    val out = mutableListOf<String>()
    var blankStreak = 0
    for (line in trimmedLines) {
        if (line.isBlank()) {
            blankStreak++
            if (blankStreak == 1 && out.isNotEmpty()) {
                out.add("")
            }
        } else {
            blankStreak = 0
            out.add(line)
        }
    }
    return out.dropLastWhile { it.isBlank() }.joinToString("\n")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostComposerAiPanel(
    selectedAiTask: AiTaskKind,
    translateLang: String,
    aiState: AiUiState,
    canUndoAi: Boolean,
    hasBodyText: Boolean,
    onSelectTask: (AiTaskKind) -> Unit,
    onSelectTranslateLang: (String) -> Unit,
    onRunAi: () -> Unit,
    onStopOrClear: () -> Unit,
    onApplyTitle: (String) -> Unit,
    onReplaceBody: (String) -> Unit,
    onAppendBody: (String) -> Unit,
    onMergeHashtags: (List<String>) -> Unit,
    onUndoLastAi: () -> Unit,
    onCopied: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val isBusy = aiState is AiUiState.Loading || aiState is AiUiState.Streaming

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LavenderContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = LavenderAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "AI Assistant (Angel)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavy
                    )
                }
                if (canUndoAi) {
                    TextButton(
                        onClick = onUndoLastAi,
                        modifier = Modifier.testTag("composer_ai_undo_button")
                    ) {
                        Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Undo")
                    }
                }
            }

            Text(
                text = selectedAiTask.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AiTaskKind.entries.forEach { task ->
                    FilterChip(
                        selected = selectedAiTask == task,
                        onClick = { onSelectTask(task) },
                        label = { Text(task.label) }
                    )
                }
            }

            if (selectedAiTask == AiTaskKind.TRANSLATE_POETRY) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    POETRY_TRANSLATION_LANGUAGES.forEach { lang ->
                        FilterChip(
                            selected = translateLang == lang,
                            onClick = { onSelectTranslateLang(lang) },
                            label = { Text(lang) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRunAi,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f).testTag("composer_ai_run_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask Angel (${selectedAiTask.label})")
                }
                if (isBusy) {
                    OutlinedButton(
                        onClick = onStopOrClear,
                        modifier = Modifier.testTag("composer_ai_stop_button")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                }
            }

            when (aiState) {
                is AiUiState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Angel is composing your suggestion...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is AiUiState.Streaming -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = aiState.text,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                is AiUiState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (aiState.taskKind) {
                                AiTaskKind.SUGGEST_TITLES -> {
                                    val titles = parseSuggestedTitles(aiState.text)
                                    Text(
                                        text = "Tap a title to apply:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LavenderAccent
                                    )
                                    if (titles.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            titles.forEach { t ->
                                                AssistChip(
                                                    onClick = { onApplyTitle(t) },
                                                    label = { Text(t) }
                                                )
                                            }
                                        }
                                    } else {
                                        Text(aiState.text, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                AiTaskKind.SUGGEST_HASHTAGS -> {
                                    val tags = parseSuggestedHashtags(aiState.text)
                                    Text(
                                        text = if (tags.isNotEmpty()) tags.joinToString(" ") else aiState.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (tags.isNotEmpty()) {
                                        Button(
                                            onClick = { onMergeHashtags(tags) },
                                            modifier = Modifier.testTag("composer_ai_apply_hashtags_button")
                                        ) {
                                            Text("Add Hashtags")
                                        }
                                    }
                                }
                                else -> {
                                    Text(
                                        text = aiState.text,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val canReplaceBody = aiState.taskKind in listOf(
                                    AiTaskKind.GENERATE_POEM,
                                    AiTaskKind.IMPROVE_GRAMMAR,
                                    AiTaskKind.ORGANIZE_DRAFT,
                                    AiTaskKind.TRANSLATE_POETRY
                                )
                                val canAppendBody = aiState.taskKind in listOf(
                                    AiTaskKind.GENERATE_POEM,
                                    AiTaskKind.CONTINUE_STANZA,
                                    AiTaskKind.IMPROVE_GRAMMAR,
                                    AiTaskKind.ORGANIZE_DRAFT,
                                    AiTaskKind.TRANSLATE_POETRY
                                )
                                if (canReplaceBody) {
                                    TextButton(
                                        onClick = { onReplaceBody(aiState.text.trim()) },
                                        modifier = Modifier.testTag("composer_ai_replace_button")
                                    ) {
                                        Text(if (hasBodyText) "Replace Draft" else "Use as Draft")
                                    }
                                }
                                if (canAppendBody && hasBodyText) {
                                    TextButton(
                                        onClick = { onAppendBody(aiState.text.trim()) },
                                        modifier = Modifier.testTag("composer_ai_append_button")
                                    ) {
                                        Text("Append")
                                    }
                                }
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(aiState.text))
                                    onCopied()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                TextButton(onClick = onStopOrClear) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                }
                is AiUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(
                                onClick = onRunAi,
                                modifier = Modifier.testTag("composer_ai_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Try Again")
                            }
                        }
                    }
                }
                AiUiState.Idle -> Unit
            }
        }
    }
}
