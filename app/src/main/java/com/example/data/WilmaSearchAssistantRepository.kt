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

private const val WILMA_TAG = "WilmaSearchAI"
private const val WILMA_PRIMARY_TIMEOUT_MS = 25_000L
private const val WILMA_FALLBACK_TIMEOUT_MS = 35_000L

private val WILMA_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val WILMA_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val WILMA_TRANSIENT_PHRASES = listOf(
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

private val AT_MENTION_TRIGGER_REGEX = Regex("(?:^|\\s)@[a-zA-Z]*$")
private val WILMA_MENTION_REGEX = Regex("(?i)(?:^|\\s)@wilma\\b")

/**
 * Pure helper: true when the user is actively typing an `@` mention at start or after a space.
 * Shows the 3-AI directory (@Angel AI, @Merlita AI, @Wilma AI) gently without pushing.
 */
fun detectAtMentionTrigger(input: String): Boolean {
    return AT_MENTION_TRIGGER_REGEX.containsMatchIn(input)
}

/**
 * Pure helper: strips `@wilma` / `@Wilma` prefix from a submitted search query.
 */
fun stripWilmaMention(input: String): String {
    return input.replace(WILMA_MENTION_REGEX, " ").replace(Regex("\\s+"), " ").trim()
}

fun hasWilmaMention(input: String): Boolean {
    return WILMA_MENTION_REGEX.containsMatchIn(input)
}

sealed interface WilmaSearchUiState {
    data object Idle : WilmaSearchUiState
    data class Loading(val query: String) : WilmaSearchUiState
    data class Streaming(val query: String, val text: String) : WilmaSearchUiState
    data class Success(val query: String, val text: String) : WilmaSearchUiState
    data class Error(val query: String, val message: String) : WilmaSearchUiState
}

/**
 * Wilma AI — Calm, friendly, non-pushy Search Helper inside ANGELRYN's Search bar.
 * ONLY runs when the user taps @Wilma AI or submits a query with `@wilma ...`.
 */
class WilmaSearchAssistantRepository {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Wilma AI, the gentle, calm, non-pushy search helper for ANGELRYN (a Filipino & global community for poets, writers, reels, books, groups, voice posts, and events). " +
                        "Use ONLY the real catalog summary provided to suggest matching writers, posts, books, groups, reels, voice posts, or events. " +
                        "Keep replies short (3-5 lines max), warm, friendly Taglish/English, plain text without heavy markdown clutter. " +
                        "If nothing matches, calmly offer 2 helpful keyword ideas the user can try."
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
            if ("app check" in message || WILMA_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return WILMA_TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                WILMA_TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(WILMA_PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(WILMA_TAG, "Primary Wilma AI timed out after ${WILMA_PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(WILMA_TAG, "Primary Wilma AI hit transient error; falling back", e)
        }
        return withTimeout(WILMA_FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamSearchHelp(
        userQuery: String,
        catalogSummary: String
    ): Flow<String> = flow {
        val cleanQuery = stripWilmaMention(userQuery).ifBlank {
            "Help me discover something nice in ANGELRYN today"
        }.take(240)
        val safeCatalog = catalogSummary.trim().take(2800).ifBlank {
            "No live items matched yet."
        }
        val prompt = """
            User asked Wilma AI in the Search Bar: "$cleanQuery"

            Real matching items currently in ANGELRYN:
            $safeCatalog

            Give a calm, helpful, non-pushy recommendation pointing out the best matches above (or friendly search tips if empty).
        """.trimIndent()

        var latest = ""
        runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    latest = accumulated.toString()
                    emit(latest)
                }
            }
        }
        if (latest.isBlank()) {
            throw IllegalStateException("Wilma AI didn't return a suggestion right now. Please try again.")
        }
    }.flowOn(Dispatchers.IO)
}
