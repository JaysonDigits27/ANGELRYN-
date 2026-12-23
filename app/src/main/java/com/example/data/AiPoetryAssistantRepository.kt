package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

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
    GENERATE_POEM("Draft a Poem", "Co-write an original poem draft from your theme, mood, or title"),
    SUGGEST_TITLES("Suggest Titles", "Generate 5 evocative poetic titles for your draft"),
    IMPROVE_GRAMMAR("Polish & Grammar", "Refine grammar, cadence, and imagery ready to publish"),
    SUGGEST_RHYMES("Rhyming Words", "Find rhyming words and slant rhymes (English, Tagalog, Ilocano)"),
    WRITING_PROMPT("Writing Prompt", "Spark inspiration with a fresh literary prompt"),
    ORGANIZE_DRAFT("Organize Stanzas", "Structure loose lines into balanced stanzas"),
    CONTINUE_STANZA("Continue Stanza", "Co-write the next 4 poetic lines in your matching voice"),
    SUGGEST_HASHTAGS("Hashtags", "Generate fitting English & Filipino poetry hashtags"),
    CRITIQUE_POEM("Poetic Critique", "Get warm feedback on imagery, rhythm, and emotional resonance"),
    TRANSLATE_POETRY("Translate Verse", "Translate poetry while preserving emotional meter")
}

class AiPoetryAssistantRepository {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Angel, the official AI Assistant for ANGELRYN, a Filipino & global literary community. " +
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

    private val helpVerificationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "verifiedForFounder" to Schema.boolean(
                    description = "True if the concern is clear, genuine, and ready for the ANGELRYN Founder to assist."
                ),
                "needsMoreInfo" to Schema.boolean(
                    description = "True if the message is too vague/spammy or needs a quick clarifying detail first."
                ),
                "category" to Schema.enumeration(
                    values = listOf(
                        "ACCOUNT_HELP",
                        "TECHNICAL_BUG",
                        "SAFETY_CONCERN",
                        "VERIFICATION_BILLING",
                        "COMMUNITY_SUPPORT",
                        "GENERAL_INQUIRY"
                    ),
                    description = "Primary support category"
                ),
                "urgency" to Schema.enumeration(
                    values = listOf("NORMAL", "HIGH", "URGENT"),
                    description = "Urgency level based on emotional distress, safety, or account blocker"
                ),
                "angelReply" to Schema.string(
                    description = "Warm, concise plain-text reply from Angel explaining the screening status or giving immediate help."
                ),
                "summaryForFounder" to Schema.string(
                    description = "Concise 1-2 sentence objective summary for the Founder Help Inbox."
                )
            )
        )
    }

    private fun createHelpVerifierModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = helpVerificationSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Angel, the official AI Support Assistant for ANGELRYN. " +
                        "Screen user support requests and urgent anonymous help requests before routing to the Founder Help Desk. " +
                        "Approve genuine concerns (verifiedForFounder = true, needsMoreInfo = false), especially safety, emotional distress, " +
                        "account, bug, harassment, or billing issues. Reject empty/gibberish/troll test strings with needsMoreInfo = true and ask politely for details. " +
                        "Respond warmly in English or Tagalog/Taglish matching the user's language, keeping replies concise and free of markdown."
                )
            }
        )

    private val primaryHelpVerifierModel by lazy {
        createHelpVerifierModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackHelpVerifierModel by lazy {
        createHelpVerifierModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val quizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Catchy title for the literary quiz"),
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "The multiple choice question"),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "Exactly 4 distinct answer choices"
                            ),
                            "correctIndex" to Schema.integer(description = "0-based index (0..3) of the correct option"),
                            "explanation" to Schema.string(description = "Brief literary explanation for why the answer is correct")
                        )
                    ),
                    description = "Array of quiz questions"
                )
            )
        )
    }

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Angel, the ANGELRYN Interactive Literary Quiz Master. Generate engaging, accurate, " +
                        "well-crafted multiple-choice quizzes about poetry, literature, creative writing, and Filipino literary heritage. " +
                        "Every question must have exactly 4 distinct options and a valid correctIndex from 0 to 3."
                )
            }
        )

    private val primaryQuizModel by lazy {
        createQuizModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackQuizModel by lazy {
        createQuizModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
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
        val trimmed = input.trim().take(6000)
        return when (task) {
            AiTaskKind.GENERATE_POEM ->
                "Write an expressive, heartfelt original poem (3 to 4 balanced stanzas, 4 lines each) inspired by this theme, mood, or title. Match the user's language (English, Tagalog, or Taglish). Output ONLY the poem itself with clean stanza spacing—no preamble, no title label, no commentary:\n\n${trimmed.ifBlank { "Evening rain, hope, and unspoken words" }}"
            AiTaskKind.SUGGEST_TITLES ->
                "Suggest exactly 5 poetic, evocative titles for this draft. Match the language of the draft. Output ONLY 5 lines numbered 1. to 5. with no preamble or commentary:\n\n$trimmed"
            AiTaskKind.IMPROVE_GRAMMAR ->
                "Gently polish the grammar, flow, rhythm, and imagery of this poem/draft while preserving the writer's authentic voice and language. Output ONLY the clean, publish-ready revised poem with natural stanza breaks—no preamble, no explanation, no notes:\n\n$trimmed"
            AiTaskKind.SUGGEST_RHYMES ->
                "Provide 12 rich rhyming words (exact rhymes and lyrical slant rhymes) for this word, phrase, or ending line, grouped by tone. Include Filipino/Tagalog or Ilocano rhymes if the input is in those languages. Avoid markdown clutter:\n\n$trimmed"
            AiTaskKind.WRITING_PROMPT ->
                "Generate 2 inspiring poetry writing prompts based on this theme or mood (include one opening first-line idea for each). Keep it concise and plain text:\n\n${trimmed.ifBlank { "Longing, hope, and Filipino twilight" }}"
            AiTaskKind.ORGANIZE_DRAFT ->
                "Organize these raw thoughts or lines into clean, balanced stanzas with natural line breaks without losing the writer's voice. Output ONLY the formatted poem—no preamble or commentary:\n\n$trimmed"
            AiTaskKind.CONTINUE_STANZA ->
                "Read this draft and write ONLY 4 evocative continuation lines that match its meter, language, imagery, and emotional tone. No preamble or explanation:\n\n$trimmed"
            AiTaskKind.SUGGEST_HASHTAGS ->
                "Suggest 6 relevant, clean hashtags (single words or CamelCase, starting with #) for this poem or post. Mix English and Filipino tags if fitting. Output them separated by spaces on ONE single line with no other text:\n\n$trimmed"
            AiTaskKind.CRITIQUE_POEM ->
                "Give warm, constructive literary feedback on this piece in plain text: highlight 2 strengths (imagery/rhythm/emotion) and 2 gentle suggestions to deepen it:\n\n$trimmed"
            AiTaskKind.TRANSLATE_POETRY ->
                "Translate this poetry into $targetLanguage while preserving its poetic meter, metaphor, stanza breaks, and emotional resonance. Output ONLY the translated poem—no preamble or commentary:\n\n$trimmed"
        }
    }

    suspend fun generatePoetryQuiz(
        topic: String,
        difficulty: String,
        questionCount: Int
    ): AiQuizGame = withContext(Dispatchers.IO) {
        val safeTopic = topic.trim().ifBlank { "Filipino & Global Poetry Classics" }.take(600)
        val safeCount = questionCount.coerceIn(3, 10)
        val prompt = """
            Create an interactive $difficulty-difficulty multiple-choice quiz with exactly $safeCount questions on:
            "$safeTopic"

            If the user provided a poem or verse excerpt, base questions on its themes, imagery, tone, and literary devices.
            Ensure each question has exactly 4 concise answer options, one accurate correctIndex (0..3), and a brief inspiring explanation.
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryQuizModel,
            fallback = fallbackQuizModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Quiz Master returned an empty response. Please try again.")
        }

        val root = JSONObject(jsonString)
        val title = root.optString("title", "ANGELRYN Literary Quiz").ifBlank { "ANGELRYN Literary Quiz" }
        val qArr = root.getJSONArray("questions")
        val questions = buildList {
            for (i in 0 until qArr.length()) {
                val item = qArr.getJSONObject(i)
                val qText = item.optString("question").trim()
                val optsArr = item.getJSONArray("options")
                val options = (0 until optsArr.length()).map { idx -> optsArr.getString(idx).trim() }.filter { it.isNotEmpty() }
                if (qText.isNotEmpty() && options.size >= 2) {
                    val safeOpts = options.take(4)
                    val correctIdx = item.optInt("correctIndex", 0).coerceIn(0, safeOpts.lastIndex)
                    val explanation = item.optString("explanation", "").trim()
                    add(
                        AiQuizQuestion(
                            question = qText,
                            options = safeOpts,
                            correctIndex = correctIdx,
                            explanation = explanation
                        )
                    )
                }
            }
        }
        require(questions.isNotEmpty()) { "Could not generate valid quiz questions. Please try another topic." }
        AiQuizGame(
            title = title,
            topic = safeTopic,
            difficulty = difficulty,
            questions = questions
        )
    }

    suspend fun verifyHelpRequestWithAngel(
        userName: String,
        concernText: String,
        isAnonymousSource: Boolean
    ): AngelHelpVerificationResult = withContext(Dispatchers.IO) {
        val cleanConcern = concernText.trim().take(1800)
        require(cleanConcern.length >= 6) {
            "Please share a brief description of what you need help with (at least 6 characters)."
        }

        val sourceLabel = if (isAnonymousSource) "Anonymous NGL Urgent Help" else "Settings Need Help"
        val prompt = """
            Member: ${userName.ifBlank { "ANGELRYN Poet" }}
            Source: $sourceLabel
            Message:
            "$cleanConcern"

            Verify whether this is a clear, genuine help/support request that should be forwarded to the ANGELRYN Founder Help Inbox.
            If it's genuine, set verifiedForFounder=true, needsMoreInfo=false, categorize accurately, set urgency (NORMAL/HIGH/URGENT),
            write a warm helpful angelReply, and write a concise 1-2 sentence summaryForFounder.
            If it's gibberish, empty, or spam, set verifiedForFounder=false and needsMoreInfo=true, and politely ask for clarification in angelReply.
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryHelpVerifierModel,
            fallback = fallbackHelpVerifierModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Assistant (Angel) returned an empty response. Please try again.")
        }

        val root = JSONObject(jsonString)
        val verified = root.optBoolean("verifiedForFounder", false)
        val needsMore = root.optBoolean("needsMoreInfo", !verified)
        val rawCategory = root.optString("category", "GENERAL_INQUIRY").uppercase().take(60)
        val rawUrgency = when (root.optString("urgency", "NORMAL").uppercase()) {
            "URGENT", "HIGH", "NORMAL" -> root.optString("urgency", "NORMAL").uppercase()
            else -> "NORMAL"
        }
        val reply = root.optString("angelReply", "").trim()
            .ifBlank {
                if (verified) "Verified by Angel. Your concern is now in the Founder Help Inbox."
                else "Could you share a little more detail so I can properly assist you or notify the Founder?"
            }
            .take(1400)
        val summary = root.optString("summaryForFounder", "").trim()
            .ifBlank { cleanConcern.take(200) }
            .take(550)

        AngelHelpVerificationResult(
            verifiedForFounder = verified,
            needsMoreInfo = needsMore,
            category = rawCategory,
            urgency = rawUrgency,
            angelReply = reply,
            summaryForFounder = summary
        )
    }

    suspend fun generateFounderCommunityBriefing(
        totalUsers: Int,
        onlineNow: Int,
        totalPosts: Int,
        totalReels: Int,
        totalBooks: Int,
        totalGroups: Int,
        openHelpTickets: Int,
        openReports: Int,
        pendingVerifications: Int,
        anonHelpFlags: Int,
        topCategories: List<String>
    ): String = withContext(Dispatchers.IO) {
        val catsText = topCategories.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Love Poems, Spoken Word"
        val prompt = """
            Generate an executive Founder Pulse Briefing for ANGELRYN's Founder (JayBenta Digits).
            Live metrics snapshot:
            - Writers: $totalUsers total ($onlineNow currently online)
            - Literary Content: $totalPosts posts/poems, $totalReels video reels, $totalBooks bookshelf titles, $totalGroups community circles
            - Pending Founder Queues: $openHelpTickets Tutulungan help tickets, $openReports community reports, $pendingVerifications pending ₱49 verification requests, $anonHelpFlags unrouted anonymous urgent flags
            - Top Active Categories: $catsText

            Provide 4 short, actionable plain-text sections (no markdown symbols like ** or #):
            1. Community Health Summary (1-2 sentences)
            2. Immediate Founder Priorities (2-3 concrete bullet points based on pending queues)
            3. Growth & Engagement Recommendation (1 challenge or broadcast idea tailored to the top categories)
            4. Quick Motivational Note for the Founder
        """.trimIndent()

        val result = runWithFallback(
            primary = primaryModel,
            fallback = fallbackModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }
        if (result.isBlank()) {
            throw IllegalStateException("AI Assistant (Angel) returned an empty briefing. Please try again.")
        }
        result
    }
}
