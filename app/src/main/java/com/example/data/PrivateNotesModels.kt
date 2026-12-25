package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class NoteColorPreset(
    val label: String,
    val bgHex: Long,
    val inkHex: Long,
    val accentHex: Long
) {
    YELLOW("Yellow Sticky", 0xFFFFF3A1, 0xFF2B2408, 0xFFE5B800),
    PINK("Pink", 0xFFFFD6E7, 0xFF3E1527, 0xFFEC4899),
    LAVENDER("Lavender", 0xFFE6DCFF, 0xFF23184A, 0xFF7B61FF),
    SKY_BLUE("Sky Blue", 0xFFCFEFFF, 0xFF0E2B42, 0xFF0284C7),
    MINT_GREEN("Mint Green", 0xFFD1FAE5, 0xFF0C3326, 0xFF10B981),
    ORANGE("Orange", 0xFFFFE1C4, 0xFF421F06, 0xFFF97316),
    BLACK("Black", 0xFF1E2230, 0xFFF7F7FB, 0xFF9E8CFF),
    WHITE("White", 0xFFFFFFFF, 0xFF1A2238, 0xFF64748B),
    CUSTOM("Custom Color", 0xFFFFF3A1, 0xFF1A2238, 0xFF7B61FF);

    companion object {
        fun fromRaw(raw: String?): NoteColorPreset =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: YELLOW
    }
}

enum class NoteFontStyle(val label: String) {
    TIMES_NEW_ROMAN("Times New Roman"),
    CALIBRI("Calibri"),
    SANS("Clean Sans"),
    SERIF("Classic Serif"),
    GEORGIA("Georgia"),
    SCRIPT("Handwritten"),
    LORA("Literary"),
    MONO("Typewriter");

    companion object {
        fun fromRaw(raw: String?): NoteFontStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SANS
    }
}

enum class NoteTemplateType(
    val label: String,
    val emoji: String,
    val maxBodyChars: Int,
    val subtitle: String
) {
    STICKY_NOTE("Sticky Note", "📌", 240, "Short note pinned on the wall (max 240 chars)"),
    LINED_PAPER("Paper", "📄", 20_000, "Full notebook sheet"),
    BOOK("Book / Libro", "📚", 50_000, "Long-form chapters & writings"),
    NOTECARD("Notecard", "🗂️", 600, "Study & index card"),
    TODO_LIST("To-Do List", "☑️", 10_000, "Checklist with checkmarks"),
    STUDY_PLAN("Study Plan", "🎓", 20_000, "Schedule, subjects & tasks"),
    AI_DRAWN("Princess Joy", "🎨", 20_000, "Custom template drawn by Princess Joy AI");

    companion object {
        fun fromRaw(raw: String?): NoteTemplateType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LINED_PAPER
    }
}

enum class NotePaperTexture(val label: String) {
    PLAIN("Plain"),
    LINED("Lined"),
    GRID("Grid"),
    DOTS("Dots"),
    TORN("Torn Edge"),
    GRADIENT("Gradient");

    companion object {
        fun fromRaw(raw: String?): NotePaperTexture =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLAIN
    }
}

enum class NoteBorderStyle(val label: String) {
    NONE("None"),
    THIN("Thin Frame"),
    DASHED("Dashed"),
    DOUBLE("Double"),
    POLAROID("Polaroid"),
    WASHI_TAPE("Washi Tape");

    companion object {
        fun fromRaw(raw: String?): NoteBorderStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WASHI_TAPE
    }
}

enum class NotePrivacy(val label: String, val description: String) {
    ONLY_ME("Only Me", "Only you can open this note"),
    SHARE_FRIEND("Share with Friend", "Invite 1 friend (View-only or Can Edit)"),
    SELECTED_FRIENDS("Selected Friends", "Invite friends (View-only or Can Edit)"),
    PUBLIC("Public", "Ready to share to News Feed or Story");

    companion object {
        fun fromRaw(raw: String?): NotePrivacy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ONLY_ME
    }
}

enum class NoteLockMode(val label: String) {
    NONE("Unlocked"),
    PIN("PIN (4–6 digits)"),
    PASSWORD("Password"),
    PATTERN("Pattern (3×3)");

    companion object {
        fun fromRaw(raw: String?): NoteLockMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class NoteMood(val label: String, val emoji: String) {
    NONE("None", "📝"),
    HAPPY("Happy", "😊"),
    SAD("Sad", "😢"),
    INSPIRED("Inspired", "✨"),
    EXCITED("Excited", "🤩"),
    CALM("Calm", "😌"),
    GRATEFUL("Grateful", "🙏"),
    MOTIVATED("Motivated", "🔥");

    companion object {
        fun fromRaw(raw: String?): NoteMood =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class NoteIdeaStatus(val label: String) {
    NEW_IDEA("New Idea"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): NoteIdeaStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW_IDEA
    }
}

enum class NoteTrackerType(val label: String, val emoji: String) {
    GENERAL("Note", "📝"),
    MEMORY("Memory", "📸"),
    IDEA("Idea", "💡"),
    GOAL("Goal", "🎯"),
    READING("Reading", "📖");

    companion object {
        fun fromRaw(raw: String?): NoteTrackerType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GENERAL
    }
}

enum class NoteFormQuestionType(val label: String, val emoji: String) {
    SHORT_ANSWER("Short Answer", "✏️"),
    PARAGRAPH("Paragraph", "📝"),
    NUMBER_PICKER("Number / Age", "🔢"),
    DATE_PICKER("Date / Birthday", "🎂"),
    MULTIPLE_CHOICE("Multiple Choice", "🔘"),
    DROPDOWN("Dropdown", "▾"),
    CHECKBOX("Checkboxes", "☑️"),
    YES_NO("Yes / No", "👍");

    companion object {
        fun fromRaw(raw: String?): NoteFormQuestionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SHORT_ANSWER
    }
}

data class NoteFormTemplateSpec(
    val id: String,
    val label: String,
    val emoji: String,
    val title: String,
    val description: String,
    val folderName: String,
    val colorKey: String,
    val questions: List<NoteFormQuestion>
)

val DEFAULT_FORM_TEMPLATES: List<NoteFormTemplateSpec> = listOf(
    NoteFormTemplateSpec(
        id = "member_bio",
        label = "Member Bio",
        emoji = "🪪",
        title = "Member Profile Form",
        description = "Quick info — pick your age and birthday with zero typing!",
        folderName = "Member Bios",
        colorKey = NoteColorPreset.SKY_BLUE.name,
        questions = listOf(
            NoteFormQuestion(id = "q_name", prompt = "Full Name / Nickname", type = NoteFormQuestionType.SHORT_ANSWER.name, required = true),
            NoteFormQuestion(id = "q_age", prompt = "Age (select number)", type = NoteFormQuestionType.NUMBER_PICKER.name, minValue = 10, maxValue = 90, required = true),
            NoteFormQuestion(id = "q_bday", prompt = "Birthday", type = NoteFormQuestionType.DATE_PICKER.name, required = true),
            NoteFormQuestion(id = "q_active", prompt = "Are you active this week?", type = NoteFormQuestionType.YES_NO.name, required = true)
        )
    ),
    NoteFormTemplateSpec(
        id = "feedback",
        label = "Feedback",
        emoji = "💬",
        title = "Group Feedback Check",
        description = "Share honest feedback so we can improve together.",
        folderName = "Feedback",
        colorKey = NoteColorPreset.LAVENDER.name,
        questions = listOf(
            NoteFormQuestion(id = "q_rate", prompt = "Rate your experience (1–10)", type = NoteFormQuestionType.NUMBER_PICKER.name, minValue = 1, maxValue = 10, required = true),
            NoteFormQuestion(id = "q_best", prompt = "What did you enjoy most?", type = NoteFormQuestionType.DROPDOWN.name, options = listOf("Community Chat", "Poetry & Posts", "Games", "Events"), required = true),
            NoteFormQuestion(id = "q_suggest", prompt = "Suggestions or comments", type = NoteFormQuestionType.PARAGRAPH.name, required = false)
        )
    ),
    NoteFormTemplateSpec(
        id = "attendance",
        label = "Attendance",
        emoji = "✅",
        title = "Attendance Check-In",
        description = "Quick roll call for our session or meet-up.",
        folderName = "Attendance",
        colorKey = NoteColorPreset.MINT_GREEN.name,
        questions = listOf(
            NoteFormQuestion(id = "q_who", prompt = "Your Name", type = NoteFormQuestionType.SHORT_ANSWER.name, required = true),
            NoteFormQuestion(id = "q_here", prompt = "Present today?", type = NoteFormQuestionType.YES_NO.name, required = true),
            NoteFormQuestion(id = "q_date", prompt = "Check-In Date", type = NoteFormQuestionType.DATE_PICKER.name, required = true)
        )
    ),
    NoteFormTemplateSpec(
        id = "event_rsvp",
        label = "Event RSVP",
        emoji = "🎉",
        title = "Event RSVP",
        description = "Let us know if you're joining!",
        folderName = "Event RSVPs",
        colorKey = NoteColorPreset.PINK.name,
        questions = listOf(
            NoteFormQuestion(id = "q_going", prompt = "Are you attending?", type = NoteFormQuestionType.YES_NO.name, required = true),
            NoteFormQuestion(id = "q_guests", prompt = "How many people (including you)?", type = NoteFormQuestionType.NUMBER_PICKER.name, minValue = 1, maxValue = 10, required = true),
            NoteFormQuestion(id = "q_slot", prompt = "Preferred time slot", type = NoteFormQuestionType.MULTIPLE_CHOICE.name, options = listOf("Morning", "Afternoon", "Evening"), required = true),
            NoteFormQuestion(id = "q_note", prompt = "Special requests or notes", type = NoteFormQuestionType.SHORT_ANSWER.name, required = false)
        )
    )
)

data class DefaultNoteCollectionSpec(
    val id: String,
    val name: String,
    val emoji: String,
    val colorKey: String
)

val DEFAULT_NOTE_COLLECTIONS: List<DefaultNoteCollectionSpec> = listOf(
    DefaultNoteCollectionSpec("my_thoughts", "My Thoughts", "💭", "LAVENDER"),
    DefaultNoteCollectionSpec("daily_notes", "Daily Notes", "☀️", "YELLOW"),
    DefaultNoteCollectionSpec("memories", "Memories", "📸", "PINK"),
    DefaultNoteCollectionSpec("important", "Important Notes", "⭐", "ORANGE"),
    DefaultNoteCollectionSpec("poetry_ideas", "Poetry Ideas", "🪶", "LAVENDER"),
    DefaultNoteCollectionSpec("personal_goals", "Personal Goals", "🎯", "MINT_GREEN"),
    DefaultNoteCollectionSpec("reminders", "Reminders", "⏰", "SKY_BLUE"),
    DefaultNoteCollectionSpec("letters", "Letters", "💌", "PINK"),
    DefaultNoteCollectionSpec("favorite_quotes", "Favorite Quotes", "✨", "YELLOW")
)

val NOTE_STICKER_PALETTE: List<String> = listOf(
    "✨", "💖", "🌸", "🦋", "🌙", "☀️", "⭐", "📌", "🎀", "🍀",
    "🔥", "💡", "🎯", "📖", "💌", "🕊️", "🎵", "☕", "🌈", "🫶"
)

val NOTE_REACTION_EMOJIS: List<String> = listOf("❤️", "✨", "🥹", "👍", "👏", "🤗")

val CUSTOM_NOTE_HEX_SWATCHES: List<String> = listOf(
    "#FFF3A1", "#FDE68A", "#FED7AA", "#FECDD3", "#FBCFE8",
    "#E9D5FF", "#C7D2FE", "#BFDBFE", "#BAE6FD", "#A7F3D0",
    "#D9F99D", "#F5F5F4", "#334155", "#1E1B4B", "#0F172A"
)

const val NOTE_FORM_MSG_PREFIX = "[[ANGELRYN_FORM:"

fun formatNoteFormShareMessage(formId: String, title: String): String =
    "$NOTE_FORM_MSG_PREFIX$formId]] ${title.ifBlank { "Note Form" }.take(120)}"

fun parseNoteFormShareMessage(text: String): Pair<String, String>? {
    if (!text.startsWith(NOTE_FORM_MSG_PREFIX)) return null
    val endIdx = text.indexOf("]]")
    if (endIdx <= NOTE_FORM_MSG_PREFIX.length) return null
    val formId = text.substring(NOTE_FORM_MSG_PREFIX.length, endIdx).trim()
    if (formId.isBlank() || !formId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) return null
    val title = text.substring(endIdx + 2).trim().ifBlank { "Note Form" }
    return formId to title
}

fun displayTitleOrSnippet(title: String, body: String, fallback: String = "Untitled note"): String {
    val cleanTitle = title.trim()
    if (cleanTitle.isNotEmpty()) return cleanTitle
    val firstLine = body.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
    return firstLine.ifEmpty { fallback }
}

fun parseNoteHexColorOrNull(hex: String?): Long? {
    if (hex.isNullOrBlank()) return null
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6 && cleaned.length != 8) return null
    val parsed = cleaned.toLongOrNull(16) ?: return null
    return if (cleaned.length == 6) (0xFF000000L or parsed) else parsed
}

fun resolveNoteBgColorArgb(colorKey: String, customColorHex: String?): Long {
    val preset = NoteColorPreset.fromRaw(colorKey)
    return if (preset == NoteColorPreset.CUSTOM) {
        parseNoteHexColorOrNull(customColorHex) ?: preset.bgHex
    } else {
        preset.bgHex
    }
}

fun isLightArgb(argb: Long): Boolean {
    val r = ((argb shr 16) and 0xFF) / 255.0
    val g = ((argb shr 8) and 0xFF) / 255.0
    val b = (argb and 0xFF) / 255.0
    val luminance = 0.299 * r + 0.587 * g + 0.114 * b
    return luminance >= 0.55
}

fun resolveNoteBgColor(colorKey: String, customColorHex: String?): Color =
    Color(resolveNoteBgColorArgb(colorKey, customColorHex))

fun resolveNoteInkColor(colorKey: String, customColorHex: String?): Color {
    val preset = NoteColorPreset.fromRaw(colorKey)
    return if (preset == NoteColorPreset.CUSTOM) {
        val bg = resolveNoteBgColorArgb(colorKey, customColorHex)
        if (isLightArgb(bg)) Color(0xFF1A2238) else Color(0xFFF8FAFC)
    } else {
        Color(preset.inkHex)
    }
}

fun resolveNoteAccentColor(colorKey: String, customColorHex: String?): Color {
    val preset = NoteColorPreset.fromRaw(colorKey)
    return if (preset == NoteColorPreset.CUSTOM) {
        val bg = resolveNoteBgColorArgb(colorKey, customColorHex)
        if (isLightArgb(bg)) Color(0xFF6366F1) else Color(0xFFC4B5FD)
    } else {
        Color(preset.accentHex)
    }
}

@Keep
@IgnoreExtraProperties
data class NoteChecklistItem(
    val id: String = "",
    val text: String = "",
    val checked: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class PrivateNote(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val body: String = "",
    val templateType: String = NoteTemplateType.STICKY_NOTE.name,
    val checklistItems: List<NoteChecklistItem> = emptyList(),
    val colorKey: String = NoteColorPreset.YELLOW.name,
    val customColorHex: String = "",
    val fontStyle: String = NoteFontStyle.SANS.name,
    val paperTexture: String = NotePaperTexture.LINED.name,
    val borderStyle: String = NoteBorderStyle.WASHI_TAPE.name,
    val shadowLevel: Int = 2,
    val textSizeSp: Float = 15f,
    val textOffsetX: Float = 0f,
    val textOffsetY: Float = 0f,
    val stickers: List<String> = emptyList(),
    val emoji: String = "",
    val noteDateLabel: String = "",
    val imageData: String? = null,
    val isDraft: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val privacy: String = NotePrivacy.ONLY_ME.name,
    val trackerType: String = NoteTrackerType.GENERAL.name,
    val mood: String = NoteMood.NONE.name,
    val ideaStatus: String = NoteIdeaStatus.NEW_IDEA.name,
    val goalTargetDateMs: Long = 0L,
    val goalProgress: Int = 0,
    val readingQuote: String = "",
    val readingReflection: String = "",
    val collectionId: String = "my_thoughts",
    val collectionName: String = "My Thoughts",
    val calendarDateMs: Long = 0L,
    val reminderAtMs: Long = 0L,
    val reminderTitle: String = "",
    val reminderCompleted: Boolean = false,
    val allowRecipientCopy: Boolean = true,
    val trackViews: Boolean = true,
    val publishedPostId: String = "",
    val publishedStoryId: String = "",
    val lastSharedAtMs: Long = 0L,
    val archivedAtMs: Long = 0L,
    val deletedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val createdAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteCollection(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val emoji: String = "📁",
    val colorKey: String = NoteColorPreset.YELLOW.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedNote(
    @DocumentId val id: String = "",
    val originalNoteId: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerUsername: String = "",
    val ownerAvatarKey: String = "quill_navy",
    val ownerAvatarData: String? = null,
    val recipientIds: List<String> = emptyList(),
    val recipientNames: Map<String, String> = emptyMap(),
    val editorIds: List<String> = emptyList(),
    val lastEditedById: String = "",
    val lastEditedByName: String = "",
    val title: String = "",
    val body: String = "",
    val templateType: String = NoteTemplateType.LINED_PAPER.name,
    val checklistItems: List<NoteChecklistItem> = emptyList(),
    val colorKey: String = NoteColorPreset.YELLOW.name,
    val customColorHex: String = "",
    val fontStyle: String = NoteFontStyle.SANS.name,
    val paperTexture: String = NotePaperTexture.LINED.name,
    val borderStyle: String = NoteBorderStyle.WASHI_TAPE.name,
    val shadowLevel: Int = 2,
    val textSizeSp: Float = 15f,
    val textOffsetX: Float = 0f,
    val textOffsetY: Float = 0f,
    val stickers: List<String> = emptyList(),
    val emoji: String = "",
    val noteDateLabel: String = "",
    val imageData: String? = null,
    val mood: String = NoteMood.NONE.name,
    val trackerType: String = NoteTrackerType.GENERAL.name,
    val allowRecipientCopy: Boolean = true,
    val trackViews: Boolean = true,
    val revoked: Boolean = false,
    val reactions: Map<String, String> = emptyMap(),
    val viewedBy: Map<String, Long> = emptyMap(),
    val viewerNames: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun canUserEditOriginal(viewerUid: String): Boolean = viewerUid == ownerId
    fun canUserEditContent(viewerUid: String): Boolean = viewerUid == ownerId || viewerUid in editorIds
    fun canUserDeleteOriginal(viewerUid: String): Boolean = viewerUid == ownerId
    fun isReadOnlyFor(viewerUid: String): Boolean = viewerUid != ownerId && viewerUid !in editorIds
}

@Keep
@IgnoreExtraProperties
data class SharedNoteReply(
    @DocumentId val id: String = "",
    val shareId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarKey: String = "quill_navy",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteActivityLog(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val noteId: String = "",
    val noteTitle: String = "",
    val action: String = "",
    val detail: String = "",
    val createdAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteFormQuestion(
    val id: String = "",
    val prompt: String = "",
    val type: String = NoteFormQuestionType.SHORT_ANSWER.name,
    val options: List<String> = emptyList(),
    val required: Boolean = true,
    val minValue: Int = 1,
    val maxValue: Int = 100
)

@Keep
@IgnoreExtraProperties
data class NoteForm(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerUsername: String = "",
    val title: String = "",
    val description: String = "",
    val colorKey: String = NoteColorPreset.LAVENDER.name,
    val folderName: String = "Form Responses",
    val questions: List<NoteFormQuestion> = emptyList(),
    val acceptingResponses: Boolean = true,
    val responseCount: Long = 0L,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteFormResponse(
    @DocumentId val id: String = "",
    val formId: String = "",
    val respondentId: String = "",
    val respondentName: String = "",
    val respondentUsername: String = "",
    val respondentAvatarKey: String = "quill_navy",
    val answers: Map<String, String> = emptyMap(),
    val checked: Boolean = false,
    val ownerNote: String = "",
    val submittedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class NoteNotificationPrefs(
    val notifyShareReceived: Boolean = true,
    val notifyNoteViewed: Boolean = true,
    val notifyReminders: Boolean = true,
    val notifyReactions: Boolean = true,
    val notifyReplies: Boolean = true,
    val notifyFormResponses: Boolean = true
)

fun validatePrivateNoteInput(
    title: String,
    body: String,
    templateType: String = NoteTemplateType.LINED_PAPER.name,
    hasChecklistItems: Boolean = false
): String? {
    val cleanTitle = title.trim()
    val cleanBody = body.trim()
    if (cleanTitle.isEmpty() && cleanBody.isEmpty() && !hasChecklistItems) {
        return "Write something in your note or add a checklist item."
    }
    if (cleanTitle.length > 160) return "Title must be 160 characters or fewer."
    val template = NoteTemplateType.fromRaw(templateType)
    if (cleanBody.length > template.maxBodyChars) {
        return if (template == NoteTemplateType.STICKY_NOTE) {
            "Sticky Note template holds up to ${template.maxBodyChars} characters. Switch to Paper or Book template for longer writing."
        } else {
            "Content must be ${template.maxBodyChars} characters or fewer."
        }
    }
    return null
}

fun formatNoteDateTimeShort(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return runCatching {
        val fmt = java.text.SimpleDateFormat("MMM d, yyyy • h:mm a", java.util.Locale.getDefault())
        fmt.format(java.util.Date(epochMs))
    }.getOrDefault("")
}

fun formatNoteDateOnly(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return runCatching {
        val fmt = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
        fmt.format(java.util.Date(epochMs))
    }.getOrDefault("")
}

fun isSameCalendarDay(msA: Long, msB: Long): Boolean {
    if (msA <= 0L || msB <= 0L) return false
    val a = java.util.Calendar.getInstance().apply { timeInMillis = msA }
    val b = java.util.Calendar.getInstance().apply { timeInMillis = msB }
    return a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) &&
        a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR)
}

const val TRASH_RETENTION_DAYS = 30
const val TRASH_RETENTION_MS = TRASH_RETENTION_DAYS.toLong() * 24L * 60L * 60L * 1000L

fun trashDaysRemaining(deletedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
    if (deletedAtMs <= 0L) return TRASH_RETENTION_DAYS
    val elapsed = (nowMs - deletedAtMs).coerceAtLeast(0L)
    val remainingMs = (TRASH_RETENTION_MS - elapsed).coerceAtLeast(0L)
    if (remainingMs == 0L) return 0
    val dayMs = 24L * 60L * 60L * 1000L
    return ((remainingMs + dayMs - 1L) / dayMs).toInt().coerceIn(0, TRASH_RETENTION_DAYS)
}

fun isTrashExpired(deletedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
    deletedAtMs > 0L && (nowMs - deletedAtMs) >= TRASH_RETENTION_MS

fun calculateAgeFromDateMs(birthMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
    if (birthMs <= 0L || birthMs > nowMs) return 0
    val dob = java.util.Calendar.getInstance().apply { timeInMillis = birthMs }
    val now = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    var age = now.get(java.util.Calendar.YEAR) - dob.get(java.util.Calendar.YEAR)
    if (now.get(java.util.Calendar.DAY_OF_YEAR) < dob.get(java.util.Calendar.DAY_OF_YEAR)) {
        age -= 1
    }
    return age.coerceAtLeast(0)
}

fun isBirthdayPrompt(prompt: String): Boolean {
    val p = prompt.lowercase()
    return p.contains("birthday") || p.contains("birth date") || p.contains("birthdate") ||
        p.contains("bday") || p.contains("kaarawan") || p.contains("dob")
}

fun isAgePrompt(prompt: String): Boolean {
    val p = prompt.lowercase()
    return p.contains("age") || p.contains("edad") || p.contains("old are you")
}
