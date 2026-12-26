package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

const val PYRAMID_QUIZ_AI_MAX_QUESTIONS = 50
const val PYRAMID_QUIZ_CUSTOM_RECOMMENDED_MIN = 100
const val PYRAMID_QUIZ_CUSTOM_MAX_QUESTIONS = 250
const val PYRAMID_QUIZ_DEFAULT_SECONDS = 20
const val PYRAMID_QUIZ_MIN_SECONDS = 10
const val PYRAMID_QUIZ_MAX_SECONDS = 60
const val PYRAMID_QUIZ_RANK_SECONDS = 10
const val PYRAMID_QUIZ_LINK_PREFIX = "angelryn://pyramid-quiz/"
const val PYRAMID_QUIZ_MSG_PREFIX = "[[ANGELRYN_QUIZ:"

enum class QuizQuestionType(val label: String) {
    MULTIPLE_CHOICE("A / B / C / D"),
    IDENTIFICATION("Identification");

    companion object {
        fun fromRaw(raw: String?): QuizQuestionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MULTIPLE_CHOICE
    }
}

enum class QuizSourceType(val label: String) {
    AI_TOPIC("AI Quiz (Max 50)"),
    AI_FILE("File / Link -> AI"),
    CUSTOM_ADMIN("Custom Admin (100+)");

    companion object {
        fun fromRaw(raw: String?): QuizSourceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AI_TOPIC
    }
}

enum class QuizGenerationFormat(val label: String) {
    MIXED("Mixed (A-D & ID)"),
    MULTIPLE_CHOICE("A/B/C/D Only"),
    IDENTIFICATION("Identification Only")
}

enum class QuizAnimal(
    val key: String,
    val label: String,
    val bodyHex: Long,
    val accentHex: Long,
    val badgeEmoji: String
) {
    FOX("fox", "Fox", 0xFFF97316, 0xFFFFEDD5, "\uD83E\uDD8A"),
    CAT("cat", "Cat", 0xFFF59E0B, 0xFFFEF3C7, "\uD83D\uDC31"),
    PANDA("panda", "Panda", 0xFFF8FAFC, 0xFF1E293B, "\uD83D\uDC3C"),
    BUNNY("bunny", "Bunny", 0xFFF472B6, 0xFFFCE7F3, "\uD83D\uDC30"),
    OWL("owl", "Owl", 0xFF8B5CF6, 0xFFEDE9FE, "\uD83E\uDD89"),
    DOG("dog", "Puppy", 0xFFD97706, 0xFFFEF3C7, "\uD83D\uDC36"),
    LION("lion", "Lion", 0xFFEAB308, 0xFF78350F, "\uD83E\uDD81"),
    DRAGON("dragon", "Dragon", 0xFF10B981, 0xFFD1FAE5, "\uD83D\uDC09"),
    FROG("frog", "Frog", 0xFF22C55E, 0xFFDCFCE7, "\uD83D\uDC38"),
    KOALA("koala", "Koala", 0xFF64748B, 0xFFE2E8F0, "\uD83D\uDC28");

    companion object {
        fun fromKey(key: String?): QuizAnimal =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FOX
    }
}

@Keep
@IgnoreExtraProperties
data class PyramidQuizQuestion(
    val id: String = "",
    val prompt: String = "",
    val type: String = QuizQuestionType.MULTIPLE_CHOICE.name,
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val acceptedAnswer: String = "",
    val explanation: String = "",
    val points: Long = 1000L
) {
    fun typeEnum(): QuizQuestionType = QuizQuestionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class PyramidQuizQuestionSet(
    @DocumentId val id: String = "main",
    val roomId: String = "",
    val hostId: String = "",
    val questions: List<PyramidQuizQuestion> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class PyramidQuizPlayer(
    @DocumentId val userId: String = "",
    val roomId: String = "",
    val displayName: String = "",
    val nickname: String = "",
    val animalKey: String = QuizAnimal.FOX.key,
    val avatarKey: String = "quill_navy",
    val score: Long = 0L,
    val streak: Long = 0L,
    val correctCount: Long = 0L,
    val wrongCount: Long = 0L,
    val eliminated: Boolean = false,
    val eliminatedAtQuestion: Long = -1L,
    val answeredQuestionIndices: List<Long> = emptyList(),
    val lastAnswerCorrect: Boolean? = null,
    val lastPointsEarned: Long = 0L,
    val lastSubmittedText: String = "",
    val joinedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun effectiveNickname(): String = nickname.ifBlank { displayName }.ifBlank { "Racer" }
    fun animalEnum(): QuizAnimal = QuizAnimal.fromKey(animalKey)
}

@Keep
@IgnoreExtraProperties
data class PyramidQuizRoom(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val title: String = "",
    val topic: String = "",
    val sourceType: String = QuizSourceType.AI_TOPIC.name,
    val inviteAllFriends: Boolean = true,
    val invitedUserIds: List<String> = emptyList(),
    val status: String = "LOBBY", // LOBBY | PLAYING | FINISHED
    val phase: String = "QUESTION", // QUESTION | RANKING | FINISHED
    val eliminateOnWrong: Boolean = true,
    val secondsPerQuestion: Long = PYRAMID_QUIZ_DEFAULT_SECONDS.toLong(),
    val questionCount: Long = 0L,
    val currentQuestionIndex: Long = 0L,
    val questionStartedAtMs: Long = 0L,
    val questionEndsAtMs: Long = 0L,
    val rankingEndsAtMs: Long = 0L,
    val feedShared: Boolean = false,
    val winnerName: String = "",
    val winnerScore: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun sourceEnum(): QuizSourceType = QuizSourceType.fromRaw(sourceType)
    fun clampedSeconds(): Int = secondsPerQuestion.toInt().coerceIn(PYRAMID_QUIZ_MIN_SECONDS, PYRAMID_QUIZ_MAX_SECONDS)
    fun activeQuestionIdx(): Int = currentQuestionIndex.toInt().coerceAtLeast(0)
    fun isRankingPhase(): Boolean = status == "PLAYING" && phase.equals("RANKING", ignoreCase = true)
}

fun computeQuizCountdownSeconds(endsAtMs: Long, nowMs: Long, maxSeconds: Int): Int {
    if (endsAtMs <= 0L) return 0
    val safeMaxMs = maxSeconds.coerceAtLeast(1) * 1000L
    val remainingMs = (endsAtMs - nowMs).coerceIn(0L, safeMaxMs)
    return ((remainingMs + 999L) / 1000L).toInt()
}

fun clampAiQuizQuestionCount(requested: Int): Int =
    requested.coerceIn(1, PYRAMID_QUIZ_AI_MAX_QUESTIONS)

fun clampCustomQuizQuestionCount(requested: Int): Int =
    requested.coerceIn(1, PYRAMID_QUIZ_CUSTOM_MAX_QUESTIONS)

fun normalizeQuizAnswer(raw: String): String =
    raw.trim()
        .lowercase()
        .replace(Regex("[\\s]+"), " ")
        .trim('.', ',', '!', '?', ';', ':', '"', '\'')

fun isQuizAnswerCorrect(
    question: PyramidQuizQuestion,
    chosenOptionIndex: Int? = null,
    typedAnswer: String? = null
): Boolean = when (question.typeEnum()) {
    QuizQuestionType.MULTIPLE_CHOICE -> {
        chosenOptionIndex != null &&
            chosenOptionIndex in question.options.indices &&
            chosenOptionIndex == question.correctIndex
    }
    QuizQuestionType.IDENTIFICATION -> {
        val normInput = normalizeQuizAnswer(typedAnswer.orEmpty())
        if (normInput.isBlank()) {
            false
        } else {
            val acceptedCandidates = question.acceptedAnswer
                .split("|", ";", "/")
                .map(::normalizeQuizAnswer)
                .filter { it.isNotBlank() }
            normInput in acceptedCandidates
        }
    }
}

fun computeKahootPoints(
    isCorrect: Boolean,
    remainingMs: Long,
    totalQuestionMs: Long,
    currentStreak: Long,
    basePoints: Long = 1000L
): Long {
    if (!isCorrect) return 0L
    val safeTotal = totalQuestionMs.coerceAtLeast(1000L)
    val ratio = (remainingMs.coerceIn(0L, safeTotal)).toDouble() / safeTotal.toDouble()
    val speedFactor = 0.55 + 0.45 * ratio
    val streakBonus = (currentStreak.coerceAtLeast(0L).coerceAtMost(5L)) * 80L
    return (basePoints * speedFactor).toLong() + streakBonus
}

fun rankQuizPlayers(players: List<PyramidQuizPlayer>): List<PyramidQuizPlayer> =
    players.sortedWith(
        compareByDescending<PyramidQuizPlayer> { it.score }
            .thenByDescending { it.correctCount }
            .thenBy { it.eliminated }
            .thenBy { it.wrongCount }
            .thenBy { it.joinedAt?.seconds ?: Long.MAX_VALUE }
            .thenBy { it.effectiveNickname().lowercase() }
    )

fun computeRacerTrackProgress(
    player: PyramidQuizPlayer,
    questionCount: Int,
    topScore: Long
): Float {
    val safeQuestions = questionCount.coerceAtLeast(1)
    val completionFraction = (player.answeredQuestionIndices.size.toFloat() / safeQuestions.toFloat()).coerceIn(0f, 1f)
    val scoreFraction = if (topScore > 0L) {
        (player.score.toFloat() / topScore.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val blended = scoreFraction * 0.65f + completionFraction * 0.35f
    return (0.06f + blended * 0.88f).coerceIn(0.06f, 0.94f)
}

fun buildPyramidQuizInviteLink(roomId: String): String =
    "$PYRAMID_QUIZ_LINK_PREFIX${roomId.trim()}"

fun formatQuizShareMessage(
    roomId: String,
    title: String,
    topic: String,
    questionCount: Int
): String {
    val cleanTitle = title.trim().ifBlank { "Pyramid Quiz Race" }.take(80)
    val cleanTopic = topic.trim().ifBlank { "General Knowledge" }.take(50)
    return "$PYRAMID_QUIZ_MSG_PREFIX${roomId.trim()}]] $cleanTitle • $cleanTopic (${questionCount}Q)\n${buildPyramidQuizInviteLink(roomId)}"
}

data class ParsedQuizInviteMessage(
    val roomId: String,
    val titleLine: String
)

private val QUIZ_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{4,80}$")
private val QUIZ_DEEP_LINK_REGEX = Regex("angelryn://pyramid-quiz/([a-zA-Z0-9_\\-]{4,80})")
private val QUIZ_EMBEDDED_ID_REGEX = Regex("\\b(pquiz_[a-zA-Z0-9_\\-]{4,80})\\b", RegexOption.IGNORE_CASE)

fun parseQuizShareMessage(text: String): ParsedQuizInviteMessage? {
    if (text.startsWith(PYRAMID_QUIZ_MSG_PREFIX)) {
        val endIdx = text.indexOf("]]")
        if (endIdx > PYRAMID_QUIZ_MSG_PREFIX.length) {
            val roomId = text.substring(PYRAMID_QUIZ_MSG_PREFIX.length, endIdx).trim()
            if (QUIZ_ID_REGEX.matches(roomId)) {
                val remainder = text.substring(endIdx + 2)
                    .lineSequence()
                    .firstOrNull { it.isNotBlank() && !it.trim().startsWith("angelryn://") }
                    ?.trim()
                    .orEmpty()
                    .ifBlank { "2D Kahoot Quiz Race" }
                return ParsedQuizInviteMessage(roomId = roomId, titleLine = remainder)
            }
        }
    }
    val linkMatch = QUIZ_DEEP_LINK_REGEX.find(text)
    if (linkMatch != null) {
        val roomId = linkMatch.groupValues.getOrNull(1)?.trim().orEmpty()
        if (QUIZ_ID_REGEX.matches(roomId)) {
            return ParsedQuizInviteMessage(roomId = roomId, titleLine = "Pyramid 2D Quiz Race")
        }
    }
    val embeddedMatch = QUIZ_EMBEDDED_ID_REGEX.find(text)
    if (embeddedMatch != null) {
        val roomId = embeddedMatch.groupValues.getOrNull(1)?.trim().orEmpty()
        if (QUIZ_ID_REGEX.matches(roomId)) {
            return ParsedQuizInviteMessage(roomId = roomId, titleLine = "Pyramid 2D Quiz Race")
        }
    }
    return null
}

fun extractQuizRoomIdFromInput(rawInput: String): String? {
    parseQuizShareMessage(rawInput)?.roomId?.let { return it }
    val trimmed = rawInput.trim().trim('.', ',', '!', '?', '"', '\'', ')', '(')
    if (trimmed.isBlank()) return null
    val afterSlash = trimmed.substringAfterLast('/').trim()
    if (afterSlash.startsWith("pquiz_", ignoreCase = true) && QUIZ_ID_REGEX.matches(afterSlash)) {
        return afterSlash
    }
    return trimmed.takeIf { QUIZ_ID_REGEX.matches(it) }
}

/**
 * Parses bulk custom admin lines so an admin can import 100+ questions effortlessly.
 * Supported formats per line:
 * 1) Multiple choice: `Question | Opt A | Opt B | Opt C | Opt D | A` (or `B`/`C`/`D` or `1`..`4`)
 * 2) Identification: `ID: Question | Answer` or `Question == Answer`
 */
fun parseBulkCustomQuizLines(rawText: String): List<PyramidQuizQuestion> {
    val parsed = mutableListOf<PyramidQuizQuestion>()
    var idx = 1
    rawText.lineSequence().forEach { rawLine ->
        if (parsed.size >= PYRAMID_QUIZ_CUSTOM_MAX_QUESTIONS) return@forEach
        val line = rawLine.trim()
        if (line.isBlank() || line.startsWith("#")) return@forEach

        if (line.startsWith("ID:", ignoreCase = true) && "|" in line) {
            val content = line.substringAfter(":").trim()
            val parts = content.split("|").map { it.trim() }
            if (parts.size >= 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parsed.add(
                    PyramidQuizQuestion(
                        id = "cq_$idx",
                        prompt = parts[0].take(260),
                        type = QuizQuestionType.IDENTIFICATION.name,
                        options = emptyList(),
                        correctIndex = 0,
                        acceptedAnswer = parts[1].take(140)
                    )
                )
                idx++
            }
        } else if ("==" in line && "|" !in line) {
            val parts = line.split("==").map { it.trim() }
            if (parts.size >= 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parsed.add(
                    PyramidQuizQuestion(
                        id = "cq_$idx",
                        prompt = parts[0].take(260),
                        type = QuizQuestionType.IDENTIFICATION.name,
                        options = emptyList(),
                        correctIndex = 0,
                        acceptedAnswer = parts[1].take(140)
                    )
                )
                idx++
            }
        } else if ("|" in line) {
            val parts = line.split("|").map { it.trim() }
            if (parts.size >= 6 && parts[0].isNotBlank()) {
                val opts = parts.subList(1, 5).mapIndexed { oIdx, s -> s.ifBlank { "Option ${'A' + oIdx}" }.take(120) }
                val rawKey = parts[5].uppercase().take(2)
                val correctIdx = when (rawKey) {
                    "A", "1", "0" -> 0
                    "B", "2" -> 1
                    "C", "3" -> 2
                    "D", "4" -> 3
                    else -> 0
                }
                parsed.add(
                    PyramidQuizQuestion(
                        id = "cq_$idx",
                        prompt = parts[0].take(260),
                        type = QuizQuestionType.MULTIPLE_CHOICE.name,
                        options = opts,
                        correctIndex = correctIdx,
                        acceptedAnswer = ""
                    )
                )
                idx++
            } else if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parsed.add(
                    PyramidQuizQuestion(
                        id = "cq_$idx",
                        prompt = parts[0].take(260),
                        type = QuizQuestionType.IDENTIFICATION.name,
                        options = emptyList(),
                        correctIndex = 0,
                        acceptedAnswer = parts[1].take(140)
                    )
                )
                idx++
            }
        }
    }
    return parsed
}

fun buildQuizFeedSummaryPost(
    room: PyramidQuizRoom,
    rankedPlayers: List<PyramidQuizPlayer>
): Pair<String, String> {
    val cleanTitle = room.title.ifBlank { "Pyramid 2D Quiz Race" }
    val podium = rankedPlayers.take(5)
    val postTitle = "🏆 $cleanTitle — Final Quiz Race Podium"
    val lines = buildString {
        appendLine("Topic: ${room.topic.ifBlank { "General Knowledge" }} • ${room.questionCount} Questions")
        appendLine("Mode: ${if (room.eliminateOnWrong) "Elimination Race" else "Points Race"} (2D Pyramid Quiz)")
        appendLine()
        if (podium.isEmpty()) {
            appendLine("Hosted by ${room.hostName.ifBlank { "Admin" }} inside Pyramid Connection.")
        } else {
            podium.forEachIndexed { idx, p ->
                val medal = when (idx) {
                    0 -> "🥇 #1"
                    1 -> "🥈 #2"
                    2 -> "🥉 #3"
                    else -> "#${idx + 1}"
                }
                val statusTag = if (p.eliminated) " (Eliminated)" else ""
                appendLine("$medal ${p.animalEnum().badgeEmoji} ${p.effectiveNickname()} — ${p.score} pts (${p.correctCount}/${room.questionCount} right)$statusTag")
            }
        }
        appendLine()
        append("Play together in Pyramid Connection! #PyramidQuiz #ANGELRYN")
    }.trim()
    return postTitle to lines
}

fun buildQuizInviteFeedPost(room: PyramidQuizRoom): Triple<String, String, List<String>> {
    val cleanTitle = room.title.trim().ifBlank { "Pyramid 2D Quiz Race" }
    val cleanTopic = room.topic.trim().ifBlank { "General Knowledge" }
    val postTitle = "🏆 Join 2D Quiz Race: $cleanTitle"
    val body = buildString {
        appendLine("Admin: ${room.hostName.ifBlank { "Host" }} • Topic: $cleanTopic • ${room.questionCount} Questions")
        appendLine("Mode: ${if (room.eliminateOnWrong) "Elimination Race" else "Points Race"} (${room.clampedSeconds()}s/question)")
        appendLine()
        appendLine("Room ID: ${room.id}")
        appendLine("Tap below or paste the Room ID inside Pyramid Connection -> 2D Quiz to join with your animal racer!")
        appendLine(buildPyramidQuizInviteLink(room.id))
    }.trim()
    val tags = listOf("#PyramidQuiz", "#QuizInvite", "#ANGELRYN")
    return Triple(postTitle, body, tags)
}

fun buildQuizPrivateNoteTitleAndBody(
    room: PyramidQuizRoom,
    rankedPlayers: List<PyramidQuizPlayer>
): Pair<String, String> {
    val cleanTitle = room.title.trim().ifBlank { "2D Quiz Race" }
    val noteTitle = "🏆 Quiz Results: $cleanTitle (${room.id})".take(150)
    val winner = rankedPlayers.firstOrNull()
    val noteBody = buildString {
        appendLine("Room ID: ${room.id}")
        appendLine("Invite Link: ${buildPyramidQuizInviteLink(room.id)}")
        appendLine("Admin: ${room.hostName.ifBlank { "Host" }}")
        appendLine("Topic: ${room.topic.ifBlank { "General Knowledge" }} • ${room.questionCount} Questions")
        appendLine("Mode: ${if (room.eliminateOnWrong) "Elimination Race" else "Points Race"}")
        if (winner != null) {
            appendLine("Winner: ${winner.animalEnum().badgeEmoji} ${winner.effectiveNickname()} — ${winner.score} pts")
        }
        appendLine()
        appendLine("=== FINAL RANKINGS (${rankedPlayers.size} Players) ===")
        if (rankedPlayers.isEmpty()) {
            appendLine("No player scores recorded.")
        } else {
            rankedPlayers.forEachIndexed { idx, p ->
                val medal = when (idx) {
                    0 -> "🥇 #1"
                    1 -> "🥈 #2"
                    2 -> "🥉 #3"
                    else -> "#${idx + 1}"
                }
                val elimLabel = if (p.eliminated) " [Eliminated]" else ""
                appendLine("$medal ${p.animalEnum().badgeEmoji} ${p.effectiveNickname()} — ${p.score} pts (${p.correctCount}✓ / ${p.wrongCount}✗)$elimLabel")
            }
        }
    }.trim()
    return noteTitle to noteBody
}

fun buildQuizGroupScoreShareMessage(
    room: PyramidQuizRoom,
    rankedPlayers: List<PyramidQuizPlayer>
): String {
    val cleanTitle = room.title.trim().ifBlank { "Pyramid 2D Quiz Race" }
    val cleanTopic = room.topic.trim().ifBlank { "General Knowledge" }
    val scoresBlock = if (rankedPlayers.isEmpty()) {
        "No scores yet."
    } else {
        rankedPlayers.take(15).mapIndexed { idx, p ->
            val medal = when (idx) {
                0 -> "🥇 #1"
                1 -> "🥈 #2"
                2 -> "🥉 #3"
                else -> "#${idx + 1}"
            }
            "$medal ${p.animalEnum().badgeEmoji} ${p.effectiveNickname()}: ${p.score} pts (${p.correctCount}✓)"
        }.joinToString("\n")
    }
    return buildString {
        appendLine("$PYRAMID_QUIZ_MSG_PREFIX${room.id.trim()}]] $cleanTitle • Final Group Scoreboard")
        appendLine("Topic: $cleanTopic • Room ID: ${room.id}")
        appendLine(scoresBlock)
        append(buildPyramidQuizInviteLink(room.id))
    }
}

