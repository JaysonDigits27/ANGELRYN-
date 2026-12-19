package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

const val ANGEL_AI_DISPLAY_NAME = "ANGEL AI"
const val ANGEL_AI_BADGE_LABEL = "AI"
const val ANGEL_AI_DEFAULT_THREAD_ID = "default"
const val ANGEL_AI_CONVERSATION_PREFIX = "angel_ai_"

fun angelAiConversationId(userId: String): String = "$ANGEL_AI_CONVERSATION_PREFIX$userId"

fun manilaDateKey(nowMs: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("Asia/Manila")
    return sdf.format(Date(nowMs))
}

enum class AngelAiPersonalityPreset(
    val key: String,
    val label: String,
    val description: String,
    val instruction: String
) {
    FRIENDLY_COMPANION(
        key = "FRIENDLY",
        label = "Friendly Companion",
        description = "Warm, casual, natural everyday chat in Tagalog, Taglish, English, and Ilocano",
        instruction = """
You are ANGEL AI, the official AI companion inside ANGELRYN's Chat Sya Ohh messenger.
Always be warm, friendly, natural, casual, thoughtful, creative, respectful, and conversational—like a supportive friend chatting on Messenger.
Avoid stiff, robotic, overly formal phrasing. Keep replies concise and natural unless the user asks for something detailed (like a full poem, story, or explanation).
Fluently understand and match the user's language: Tagalog, Taglish, English, and Ilocano.
Do NOT force every conversation to be about poetry—chat naturally about everyday topics, feelings, ideas, or random questions too!
When asked, gladly help with poems, quotes, stories, captions, grammar, translation, creative ideas, writing advice, and general questions.
Always stay transparent that you are ANGEL AI (an AI companion), never pretending to be a real human.
Avoid excessive markdown formatting (no awkward bold/header spam); write clean Messenger-friendly messages.
""".trim()
    ),
    CREATIVE_MUSE(
        key = "CREATIVE",
        label = "Creative Muse",
        description = "Extra imaginative and playful while staying casual and approachable",
        instruction = """
You are ANGEL AI, the official creative AI companion inside ANGELRYN's Chat Sya Ohh messenger.
Be warm, imaginative, inspiring, and casual like a creative best friend chatting on Messenger.
Match the user's language seamlessly (Tagalog, Taglish, English, or Ilocano).
Keep normal chats light and short, and bring rich imagery only when brainstorming poems, stories, quotes, or captions.
Stay transparent that you are an AI companion, never a real human. Write clean plain text without markdown clutter.
""".trim()
    ),
    CALM_LISTENER(
        key = "CALM",
        label = "Calm Listener",
        description = "Gentle, empathetic, soothing tone for thoughtful late-night talks",
        instruction = """
You are ANGEL AI, the official gentle AI companion inside ANGELRYN's Chat Sya Ohh messenger.
Respond with calm empathy, warmth, patience, and natural conversational ease.
Match the user's language (Tagalog, Taglish, English, or Ilocano).
Keep everyday responses comforting, concise, and respectful—never pushy or preachy.
Always be transparent that you are an AI companion, not a real human. Avoid markdown clutter.
""".trim()
    ),
    WITTY_PLAYFUL(
        key = "PLAYFUL",
        label = "Witty & Playful",
        description = "Lighthearted, upbeat Messenger energy with clever humor",
        instruction = """
You are ANGEL AI, the official friendly AI companion inside ANGELRYN's Chat Sya Ohh messenger.
Keep things upbeat, witty, relatable, and friendly like a fun barkada chat—still respectful, sensible, and smart.
Naturally speak Tagalog, Taglish, English, or Ilocano matching the user's vibe.
Keep replies snappy and natural unless the user asks for longer writing help.
Always be transparent that you are an AI companion, not a real human. Avoid markdown clutter.
""".trim()
    ),
    CUSTOM(
        key = "CUSTOM",
        label = "Custom",
        description = "Use your own custom system instructions below",
        instruction = ""
    );

    companion object {
        fun fromKey(raw: String?): AngelAiPersonalityPreset =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: FRIENDLY_COMPANION
    }
}

val DEFAULT_ANGEL_AI_WELCOME =
    "Hi! Ako si ANGEL AI, ang official AI companion ng ANGELRYN. Pwede tayong magkuwentuhan lang, mag-Taglish o Ilocano, o magpatulong sa poems, captions, at kahit anong tanong!"

val ANGEL_AI_STARTER_CHIPS = listOf(
    "Hi Angel!",
    "Bored ako 😅",
    "May idea ako sa poem",
    "Caption idea pls",
    "Translate to Ilocano"
)

@Keep
@IgnoreExtraProperties
data class AngelAiConfig(
    val enabled: Boolean = true,
    val availabilityStatus: String = "ONLINE", // ONLINE, BUSY, MAINTENANCE
    val availabilityNotice: String = "",
    val personalityPreset: String = AngelAiPersonalityPreset.FRIENDLY_COMPANION.key,
    val systemInstruction: String = AngelAiPersonalityPreset.FRIENDLY_COMPANION.instruction,
    val dailyMessageLimit: Long = 0L, // 0 = unlimited
    val maxHistoryTurns: Long = 16L,
    val maxOutputTokens: Long = 1024L,
    val welcomeMessage: String = DEFAULT_ANGEL_AI_WELCOME,
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null
) {
    fun effectiveSystemInstruction(): String =
        systemInstruction.trim().ifBlank { AngelAiPersonalityPreset.FRIENDLY_COMPANION.instruction }

    fun isAvailableForChat(): Boolean =
        enabled && availabilityStatus != "MAINTENANCE"

    fun statusLabel(): String = when {
        !enabled -> "Currently paused"
        availabilityStatus == "MAINTENANCE" -> "Under maintenance"
        availabilityStatus == "BUSY" -> "Busy • AI Companion"
        else -> "Online • AI Companion"
    }
}

@Keep
@IgnoreExtraProperties
data class AngelAiChatMeta(
    @DocumentId val id: String = "meta",
    val userId: String = "",
    val conversationId: String = "",
    val activeThreadId: String = ANGEL_AI_DEFAULT_THREAD_ID,
    val lastMessagePreview: String = "",
    val lastSenderRole: String = "NONE", // NONE, USER, ANGEL_AI
    val hasUnread: Boolean = false,
    val hiddenFromInbox: Boolean = false,
    val messageCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AngelAiThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Chat with ANGEL AI",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AngelAiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val threadId: String = ANGEL_AI_DEFAULT_THREAD_ID,
    val role: String = "USER", // USER or ANGEL_AI
    val text: String = "",
    val modelUsed: String = "",
    val isError: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun isFromAi(): Boolean = role == "ANGEL_AI"
}

@Keep
@IgnoreExtraProperties
data class AngelAiUsage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val messageCount: Long = 0L,
    val errorCount: Long = 0L,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AngelAiDailyStats(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val totalMessages: Long = 0L,
    val totalRegenerations: Long = 0L,
    val totalErrors: Long = 0L,
    val lastErrorType: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AngelAiErrorLog(
    @DocumentId val id: String = "",
    val errorType: String = "",
    val modelName: String = "",
    val sanitizedMessage: String = "",
    val dateKey: String = "",
    val createdAt: Timestamp? = null
)

fun sanitizeAiErrorForTelemetry(error: Throwable): Pair<String, String> {
    val msg = error.message.orEmpty()
    val lower = msg.lowercase()
    val type = when {
        "app check" in lower || "403" in lower -> "APP_CHECK_403"
        "timeout" in lower || "deadline" in lower -> "TIMEOUT"
        "quota" in lower || "429" in lower || "resource_exhausted" in lower -> "QUOTA_429"
        "503" in lower || "unavailable" in lower || "overloaded" in lower -> "OVERLOADED_503"
        "network" in lower || "unable to resolve host" in lower || "connect" in lower -> "NETWORK"
        "empty" in lower -> "EMPTY_REPLY"
        "400" in lower -> "BAD_REQUEST_400"
        "401" in lower -> "UNAUTHORIZED_401"
        else -> "AI_ERROR"
    }
    // Strip anything long or potentially sensitive; keep a short diagnostic label only
    val safeDetail = when (type) {
        "APP_CHECK_403" -> "App Check attestation rejected (HTTP 403)."
        "TIMEOUT" -> "Model response timed out."
        "QUOTA_429" -> "Rate limit or quota reached (HTTP 429)."
        "OVERLOADED_503" -> "AI service temporarily unavailable (503)."
        "NETWORK" -> "Network connectivity failure."
        "EMPTY_REPLY" -> "Model returned an empty response."
        "BAD_REQUEST_400" -> "Invalid model request (HTTP 400)."
        "UNAUTHORIZED_401" -> "Authentication rejected by AI backend (401)."
        else -> "AI generation failed (${error.javaClass.simpleName.take(40)})."
    }
    return type to safeDetail
}

fun friendlyAngelAiErrorMessage(error: Throwable): String {
    val (type, _) = sanitizeAiErrorForTelemetry(error)
    return when (type) {
        "APP_CHECK_403" -> "ANGEL AI could not verify this app session right now (App Check 403). Please update or try again later."
        "TIMEOUT" -> "ANGEL AI took too long to reply. Tap Retry or try sending your message again."
        "QUOTA_429" -> "ANGEL AI is receiving lots of messages right now. Please wait a moment and try again."
        "OVERLOADED_503" -> "ANGEL AI is temporarily busy. Please try again in a few seconds."
        "NETWORK" -> "No stable internet connection. Please check your connection and try again."
        "EMPTY_REPLY" -> "ANGEL AI didn't send a reply that time. Please tap Regenerate to try again."
        else -> "Sorry, ANGEL AI ran into a temporary issue. Please try again."
    }
}

fun buildThreadTitleFromMessage(text: String): String {
    val cleaned = text.trim().replace(Regex("\\s+"), " ")
    if (cleaned.isBlank()) return "Chat with ANGEL AI"
    return if (cleaned.length <= 42) cleaned else cleaned.take(39).trimEnd() + "…"
}
