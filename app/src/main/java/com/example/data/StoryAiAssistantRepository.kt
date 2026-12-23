package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class StoryAiSuggestions(
    val captions: List<String>,
    val emojiRow: String,
    val styleTip: String,
    val stickerIdea: String
)

/**
 * ANGEL AI Story Assistant powered strictly by Firebase AI Logic (`Firebase.ai`).
 * - Only runs when the user explicitly taps the assistant button.
 * - Never auto-publishes a story.
 * - Never identifies people or infers sensitive personal attributes.
 */
class StoryAiAssistantRepository {

    private val schema by lazy {
        Schema.obj(
            properties = mapOf(
                "captions" to Schema.array(
                    items = Schema.string(description = "Short expressive story caption or greeting (max 110 chars)"),
                    description = "3 to 4 distinct ready-to-edit story caption suggestions"
                ),
                "emojiRow" to Schema.string(description = "3 to 5 matching emojis"),
                "styleTip" to Schema.string(description = "One short aesthetic tip on text placement, mood, or font style"),
                "stickerIdea" to Schema.string(description = "One short sticker or background phrase idea")
            )
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 768
                responseMimeType = "application/json"
                responseSchema = schema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are ANGEL AI, the warm creative story assistant for ANGELRYN. " +
                        "Suggest short, tasteful captions, emojis, greeting lines (e.g., birthday, Christmas, ordinary moments), " +
                        "and aesthetic text placement tips for social stories. " +
                        "STRICT PRIVACY & SAFETY RULES: Never identify any person by name or identity. " +
                        "Never guess or infer sensitive personal attributes (age, race, religion, health, emotions of real individuals, politics, or location). " +
                        "Describe only general visual mood, colors, objects, lighting, or festive theme when a photo is provided."
                )
            }
        )

    private val primaryModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    suspend fun suggestStoryCaptions(
        photoBitmap: Bitmap?,
        occasionHint: String,
        currentDraft: String
    ): Result<StoryAiSuggestions> = withContext(Dispatchers.IO) {
        val promptText = buildString {
            append("Create 4 short, engaging story caption suggestions for the occasion: ")
            append(occasionHint.ifBlank { "Everyday moment" })
            append(". ")
            if (currentDraft.isNotBlank()) {
                append("Existing user draft to harmonize with: \"")
                append(currentDraft.trim().take(200))
                append("\". ")
            }
            if (photoBitmap != null) {
                append("Analyze only the general mood, lighting, colors, objects, or scenery in this photo (never identify people or guess sensitive traits). ")
            } else {
                append("No photo is attached; write uplifting, poetic, or festive captions. ")
            }
            append("Return valid JSON matching the schema.")
        }

        val inputContent = content {
            if (photoBitmap != null) {
                image(photoBitmap)
            }
            text(promptText)
        }

        suspend fun runWith(model: GenerativeModel, timeoutMs: Long): StoryAiSuggestions {
            val response = withTimeout(timeoutMs) { model.generateContent(inputContent) }
            val raw = response.text?.trim().orEmpty()
            return parseSuggestionsJson(raw)
        }

        try {
            val result = try {
                runWith(primaryModel, 20_000L)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w("StoryAiAssistant", "Primary model fallback: ${e.message}")
                runWith(fallbackModel, 25_000L)
            }
            Result.success(result)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseSuggestionsJson(raw: String): StoryAiSuggestions {
        val clean = raw.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val obj = JSONObject(clean)
        val arr = obj.optJSONArray("captions")
        val captions = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val line = arr.optString(i).trim()
                    if (line.isNotEmpty()) add(line)
                }
            }
        }
        return StoryAiSuggestions(
            captions = captions.ifEmpty { listOf("Wishing everyone a gentle, bright day ✨") },
            emojiRow = obj.optString("emojiRow").trim().ifBlank { "✨❤️🌙" },
            styleTip = obj.optString("styleTip").trim().ifBlank { "Place short text near the cleanest corner for easy reading." },
            stickerIdea = obj.optString("stickerIdea").trim().ifBlank { "✨ Mood" }
        )
    }
}
