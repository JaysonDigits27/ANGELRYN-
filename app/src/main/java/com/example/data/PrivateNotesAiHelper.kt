package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

enum class NoteAiAction(val label: String, val emoji: String) {
    FIX_GRAMMAR("Spelling & Grammar", "✍️"),
    IMPROVE_WRITING("Improve Writing", "✨"),
    SUGGEST_TITLE("Suggest Title", "🏷️"),
    SUGGEST_COLOR("Suggest Color", "🎨"),
    MAKE_POETIC("Make Poetic", "🪶"),
    SHORT_CAPTION("Short Caption", "💬"),
    SUGGEST_LAYOUT("Suggest Layout", "📐"),
    DRAW_TEMPLATE("Design Template", "🎨"),
    BUILD_STUDY_PLAN("Study Plan", "🎓"),
    SMART_FIND("Find File", "🔍"),
    DRAFT_FORM("Draft Form Qs", "📋")
}

data class NoteAiSuggestion(
    val action: NoteAiAction,
    val outputText: String,
    val suggestedColor: NoteColorPreset? = null,
    val suggestedFont: NoteFontStyle? = null,
    val suggestedTexture: NotePaperTexture? = null,
    val suggestedBorder: NoteBorderStyle? = null,
    val suggestedTemplate: NoteTemplateType? = null,
    val suggestedChecklist: List<String> = emptyList(),
    val matchedNoteIds: List<String> = emptyList()
)

/**
 * Princess Joy AI — the 4th official AI assigned specifically to ANGELRYN Private Notes
 * (alongside Angel AI, Merlita AI, and Wilma AI).
 * Backed by Firebase AI Logic. NEVER auto-modifies or auto-publishes without user approval.
 */
class PrivateNotesAiHelper {

    companion object {
        const val AI_NAME = "Princess Joy AI"
        const val AI_ROLE = "Private Notes, Templates, Files & Forms Assistant (4th AI)"
    }

    private fun model(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                maxOutputTokens = 900
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are Princess Joy AI, the warm, smart, creative 4th AI assigned to ANGELRYN Private Notes " +
                        "(alongside Angel AI, Merlita AI, and Wilma AI). " +
                        "You help users write, organize folders, design templates (books, notecards, study plans, checklists), " +
                        "draft form questions, and find files quickly. " +
                        "Respond in clean plain text without markdown asterisks or code fences. Taglish or English is welcome."
                )
            }
        )

    private val fastModel by lazy { model("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }
    private val fallbackModel by lazy { model("gemini-4-hydrogen", ThinkingLevel.LOW) }

    suspend fun generateSuggestion(
        action: NoteAiAction,
        title: String,
        body: String,
        mood: NoteMood,
        userPrompt: String = "",
        notesIndex: List<PrivateNote> = emptyList()
    ): Result<NoteAiSuggestion> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        val extra = userPrompt.trim()

        if (action == NoteAiAction.SMART_FIND) {
            val query = extra.ifBlank { cleanTitle.ifBlank { cleanBody } }.trim()
            if (query.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Type what file or note you want Princess Joy AI to find."))
            }
            val catalog = notesIndex.take(40).joinToString("\n") { n ->
                "- ID:${n.id} | Folder:${n.collectionName} | Title:${displayTitleOrSnippet(n.title, n.body).take(50)} | Body:${n.body.replace('\n', ' ').take(70)}"
            }.ifBlank { "(No notes saved yet)" }
            val prompt = "User is searching for: \"$query\".\nHere are their files:\n$catalog\n" +
                "List the best matching IDs on the first line as MATCHES:id1,id2 (or MATCHES:NONE) then a brief friendly 1-2 sentence explanation."
            return@withContext callWithFallback(prompt) { text ->
                val matchLine = text.lineSequence().firstOrNull { it.startsWith("MATCHES:", true) }.orEmpty()
                val ids = matchLine.substringAfter(":", "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !it.equals("NONE", true) }
                val explanation = text.lineSequence().filterNot { it.startsWith("MATCHES:", true) }.joinToString("\n").trim()
                NoteAiSuggestion(
                    action = action,
                    outputText = explanation.ifBlank { "Princess Joy AI finished searching your files." },
                    matchedNoteIds = ids
                )
            }
        }

        val combinedPrompt = when (action) {
            NoteAiAction.FIX_GRAMMAR -> "Fix spelling and grammar only while keeping the author's tone. Return only the corrected note text.\nTitle: $cleanTitle\nNote: $cleanBody"
            NoteAiAction.IMPROVE_WRITING -> "Polish and improve clarity and warmth without changing the meaning. Return only the improved note text.\nTitle: $cleanTitle\nNote: $cleanBody"
            NoteAiAction.SUGGEST_TITLE -> "Suggest ONE short memorable title (max 7 words) for this note. Return only the title.\nNote: $cleanBody"
            NoteAiAction.SUGGEST_COLOR -> "Pick the single best sticky note color from: YELLOW, PINK, LAVENDER, SKY_BLUE, MINT_GREEN, ORANGE, BLACK, WHITE. Reply as COLOR:<KEY> then 1 short sentence explaining why.\nMood: ${mood.label}\nTitle: $cleanTitle\nNote: $cleanBody"
            NoteAiAction.MAKE_POETIC -> "Rewrite this note gently as a short lyrical piece (4-8 lines). Return only the text.\nTitle: $cleanTitle\nNote: $cleanBody"
            NoteAiAction.SHORT_CAPTION -> "Write ONE short caption (1-2 sentences) suitable for posting this note to a feed.\nTitle: $cleanTitle\nNote: $cleanBody"
            NoteAiAction.SUGGEST_LAYOUT -> "Recommend the best layout using exact keys from:\nCOLOR:YELLOW|PINK|LAVENDER|SKY_BLUE|MINT_GREEN|ORANGE|BLACK|WHITE\nFONT:TIMES_NEW_ROMAN|CALIBRI|SANS|SERIF|GEORGIA|SCRIPT|LORA|MONO\nTEXTURE:PLAIN|LINED|GRID|DOTS|TORN|GRADIENT\nBORDER:NONE|THIN|DASHED|DOUBLE|POLAROID|WASHI_TAPE\nThen 1 sentence why.\nTitle: $cleanTitle\nNote: $cleanBody"
            NoteAiAction.DRAW_TEMPLATE -> {
                val requestDesc = extra.ifBlank { cleanTitle.ifBlank { cleanBody } }.ifBlank { "daily aesthetic notebook" }
                "Design a reusable note template for: \"$requestDesc\". " +
                    "Return:\nCOLOR:YELLOW|PINK|LAVENDER|SKY_BLUE|MINT_GREEN|ORANGE|BLACK|WHITE\n" +
                    "FONT:TIMES_NEW_ROMAN|CALIBRI|SANS|SERIF|GEORGIA|SCRIPT|LORA|MONO\n" +
                    "TEXTURE:PLAIN|LINED|GRID|DOTS|TORN|GRADIENT\n" +
                    "BORDER:NONE|THIN|DASHED|DOUBLE|POLAROID|WASHI_TAPE\n" +
                    "CHECKLIST:item1 | item2 | item3 | item4\n" +
                    "Then write the clean printable template text structure below with blank fill-in lines."
            }
            NoteAiAction.BUILD_STUDY_PLAN -> {
                val topic = extra.ifBlank { cleanTitle.ifBlank { cleanBody } }.ifBlank { "upcoming exam" }
                "Create a structured Study Plan template for: \"$topic\". Include CHECKLIST:task1 | task2 | task3 | task4 | task5 on one line, then a concise schedule block."
            }
            NoteAiAction.DRAFT_FORM -> {
                val topic = extra.ifBlank { cleanTitle.ifBlank { cleanBody } }.ifBlank { "feedback form" }
                "Draft 4 clear short questions for a Google Form-style ANGELRYN Note Form about: \"$topic\". Put one question per line numbered 1. to 4."
            }
            NoteAiAction.SMART_FIND -> ""
        }

        callWithFallback(combinedPrompt) { raw ->
            val lines = raw.lines()
            fun extractEnum(prefix: String): String? = lines.firstOrNull {
                it.trim().startsWith("$prefix:", ignoreCase = true)
            }?.substringAfter(":")?.trim()?.uppercase()

            val color = extractEnum("COLOR")?.let { k -> NoteColorPreset.entries.firstOrNull { it.name == k } }
            val font = extractEnum("FONT")?.let { k -> NoteFontStyle.entries.firstOrNull { it.name == k } }
            val texture = extractEnum("TEXTURE")?.let { k -> NotePaperTexture.entries.firstOrNull { it.name == k } }
            val border = extractEnum("BORDER")?.let { k -> NoteBorderStyle.entries.firstOrNull { it.name == k } }
            val checklistLine = lines.firstOrNull { it.trim().startsWith("CHECKLIST:", ignoreCase = true) }
            val checklist = checklistLine?.substringAfter(":")?.split("|")
                ?.map { it.trim() }?.filter { it.isNotBlank() }?.take(8).orEmpty()

            val cleanedBody = lines.filterNot { line ->
                val t = line.trim().uppercase()
                t.startsWith("COLOR:") || t.startsWith("FONT:") || t.startsWith("TEXTURE:") ||
                    t.startsWith("BORDER:") || t.startsWith("CHECKLIST:")
            }.joinToString("\n").trim().ifBlank { raw }

            NoteAiSuggestion(
                action = action,
                outputText = cleanedBody,
                suggestedColor = color,
                suggestedFont = font,
                suggestedTexture = texture,
                suggestedBorder = border,
                suggestedTemplate = when (action) {
                    NoteAiAction.DRAW_TEMPLATE -> NoteTemplateType.AI_DRAWN
                    NoteAiAction.BUILD_STUDY_PLAN -> NoteTemplateType.STUDY_PLAN
                    else -> null
                },
                suggestedChecklist = checklist
            )
        }
    }

    private suspend fun callWithFallback(
        prompt: String,
        parse: (String) -> NoteAiSuggestion
    ): Result<NoteAiSuggestion> {
        return try {
            val raw = try {
                withTimeout(14_000L) {
                    fastModel.generateContent(prompt).text?.trim().orEmpty()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                withTimeout(22_000L) {
                    fallbackModel.generateContent(prompt).text?.trim().orEmpty()
                }
            }
            if (raw.isBlank()) {
                return Result.failure(IllegalStateException("Princess Joy AI returned an empty answer. Please try again."))
            }
            Result.success(parse(raw))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyAngelAiErrorMessage(e)))
        }
    }
}
