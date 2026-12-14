package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "AiPoetryAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class AiTaskKind(val label: String, val description: String) {
    SUGGEST_TITLES("Suggest Titles", "Generate 5 evocative poetic titles for your draft"),
    IMPROVE_GRAMMAR("Polish & Grammar", "Refine grammar, cadence, and imagery while keeping your voice"),
    SUGGEST_RHYMES("Rhyming Words", "Find rhyming words and slant rhymes (English, Tagalog, Ilocano)"),
    WRITING_PROMPT("Writing Prompt", "Spark inspiration with a fresh literary prompt"),
    ORGANIZE_DRAFT("Organize Stanzas", "Structure loose lines into balanced stanzas"),
    CONTINUE_STANZA("Continue Stanza", "Co-write the next 4 poetic lines in your matching voice"),
    CRITIQUE_POEM("Poetic Critique", "Get warm feedback on imagery, rhythm, and emotional resonance"),
    TRANSLATE_POETRY("Translate Verse", "Translate poetry while preserving emotional meter")
}

class AiPoetryAssistantRepository {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are the ANGELRYN AI Poetry Assistant for a Filipino & global literary community. " +
                        "Provide warm, thoughtful, well-structured literary suggestions in clean plain text " +
                        "(avoid markdown clutter). Never claim human authorship; keep responses concise and inspiring."
                )
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamAssistance(
        taskKind: AiTaskKind,
        inputText: String,
        targetLanguage: String = "Tagalog"
    ): Flow<String> = flow {
        val prompt = buildPrompt(taskKind, inputText, targetLanguage)
        var latestAccumulated = ""
        runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    latestAccumulated = accumulated.toString()
                    emit(latestAccumulated)
                }
            }
        }
        if (latestAccumulated.isBlank()) {
            throw IllegalStateException("The AI assistant returned an empty response. Please try again.")
        }
    }.flowOn(Dispatchers.IO)

    private fun buildPrompt(task: AiTaskKind, input: String, targetLanguage: String): String {
        val trimmed = input.trim()
        return when (task) {
            AiTaskKind.SUGGEST_TITLES ->
                "Suggest 5 poetic, evocative titles for this draft. Number them 1 to 5:\n\n$trimmed"
            AiTaskKind.IMPROVE_GRAMMAR ->
                "Gently improve grammar, clarity, and rhythm for this poem/draft while preserving the writer's authentic emotion and style. Show the polished version and 2 brief notes:\n\n$trimmed"
            AiTaskKind.SUGGEST_RHYMES ->
                "Provide 12 rich rhyming words (exact rhymes and lyrical slant rhymes) for this word, phrase, or ending line, grouped by tone. Include Filipino/Tagalog or Ilocano rhymes if the input is in those languages:\n\n$trimmed"
            AiTaskKind.WRITING_PROMPT ->
                "Generate 2 inspiring poetry writing prompts based on this theme or mood (include opening first-line ideas):\n\n${trimmed.ifBlank { "Longing, hope, and Filipino twilight" }}"
            AiTaskKind.ORGANIZE_DRAFT ->
                "Organize these raw thoughts or lines into clean, balanced stanzas with natural line breaks without losing the writer's voice:\n\n$trimmed"
            AiTaskKind.CONTINUE_STANZA ->
                "Read this draft and write 4 evocative continuation lines that match its meter, imagery, and emotional tone:\n\n$trimmed"
            AiTaskKind.CRITIQUE_POEM ->
                "Give warm, constructive literary feedback on this piece: highlight 2 strengths (imagery/rhythm/emotion) and 2 gentle suggestions to deepen it:\n\n$trimmed"
            AiTaskKind.TRANSLATE_POETRY ->
                "Translate this poetry into $targetLanguage while preserving its poetic meter, metaphor, and emotional resonance:\n\n$trimmed"
        }
    }
}
