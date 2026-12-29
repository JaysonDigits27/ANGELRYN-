package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ProfilePyramidLayout(
    val label: String,
    val fixedRowSizes: List<Int>? // null = Unlimited dynamic growing triangle!
) {
    UNLIMITED("Unlimited (Auto-Grow)", null),
    COMPACT_123("Compact (6)", listOf(1, 2, 3)),
    ROYAL_1234("Royal (10)", listOf(1, 2, 3, 4)),
    CLASSIC_12345("Grand (15)", listOf(1, 2, 3, 4, 5));

    val totalSlots: Int get() = fixedRowSizes?.sum() ?: Int.MAX_VALUE

    companion object {
        fun fromRaw(raw: String): ProfilePyramidLayout =
            entries.firstOrNull { it.name == raw } ?: UNLIMITED
    }
}

enum class ProfilePyramidTheme(val label: String) {
    ROYAL_NAVY("Royal Navy"),
    LAVENDER_DREAM("Lavender"),
    GOLDEN_CROWN("Gold Crown"),
    CYBER_NEON("Cyber Neon");

    companion object {
        fun fromRaw(raw: String): ProfilePyramidTheme =
            entries.firstOrNull { it.name == raw } ?: ROYAL_NAVY
    }
}

@Keep
@IgnoreExtraProperties
data class ProfilePyramidConfig(
    @DocumentId val ownerId: String = "",
    val title: String = "Pyramid Connection",
    val motto: String = "Grows with every friend • Tap any circle to view profile or message",
    val ownerNote: String = "Chat",
    val layout: String = ProfilePyramidLayout.UNLIMITED.name,
    val theme: String = ProfilePyramidTheme.ROYAL_NAVY.name,
    val pinnedFriendIds: List<String> = emptyList(),
    val connectedFriendIds: List<String> = emptyList(),
    val connectedFriendSummaries: Map<String, String> = emptyMap(),
    val chatEnabled: Boolean = true,
    val updatedAt: Timestamp? = null
) {
    fun layoutEnum(): ProfilePyramidLayout = ProfilePyramidLayout.fromRaw(layout)
    fun themeEnum(): ProfilePyramidTheme = ProfilePyramidTheme.fromRaw(theme)
}

fun encodePyramidFriendSummary(profile: UserProfile): String {
    val name = profile.displayName.replace("|", " ").trim().ifBlank { "Writer" }.take(64)
    val handle = profile.username.replace("|", "").trim().ifBlank { "writer" }.take(40)
    val avatar = profile.avatarKey.replace("|", "").trim().ifBlank { "quill_navy" }.take(40)
    return "$name|$handle|$avatar".take(160)
}

fun decodePyramidFriendSummary(userId: String, encoded: String): UserProfile? {
    val cleanId = userId.trim()
    if (cleanId.isBlank() || encoded.isBlank()) return null
    val parts = encoded.split("|")
    val name = parts.getOrNull(0)?.trim().orEmpty().ifBlank { "Writer" }
    val handle = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "writer" }
    val avatarKey = parts.getOrNull(2)?.trim().orEmpty().ifBlank { "quill_navy" }
    return UserProfile(
        id = cleanId,
        userId = cleanId,
        username = handle,
        displayName = name,
        avatarKey = avatarKey,
        publicAccount = false
    )
}

fun buildConnectedFriendSummariesMap(
    friendIds: Collection<String>,
    writersById: Map<String, UserProfile>,
    existingSummaries: Map<String, String> = emptyMap(),
    excludeUserId: String = "",
    maxCount: Int = 200
): Map<String, String> {
    val out = LinkedHashMap<String, String>()
    friendIds.asSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() && it != excludeUserId }
        .distinct()
        .sorted()
        .take(maxCount)
        .forEach { fid ->
            val live = writersById[fid]
            val summary = when {
                live != null -> encodePyramidFriendSummary(live)
                !existingSummaries[fid].isNullOrBlank() -> existingSummaries[fid]!!.take(160)
                else -> "ANGELRYN Friend|writer|quill_navy"
            }
            out[fid] = summary
        }
    return out
}

fun resolvePyramidWritersMap(
    writersById: Map<String, UserProfile>,
    config: ProfilePyramidConfig
): Map<String, UserProfile> {
    if (config.connectedFriendSummaries.isEmpty() && config.connectedFriendIds.isEmpty()) {
        return writersById
    }
    val resolved = LinkedHashMap<String, UserProfile>(writersById.size + config.connectedFriendIds.size)
    config.connectedFriendSummaries.forEach { (uid, encoded) ->
        val clean = uid.trim()
        if (clean.isNotBlank() && clean !in writersById) {
            decodePyramidFriendSummary(clean, encoded)?.let { resolved[clean] = it }
        }
    }
    config.connectedFriendIds.forEach { uid ->
        val clean = uid.trim()
        if (clean.isNotBlank() && clean !in writersById && clean !in resolved) {
            resolved[clean] = UserProfile(
                id = clean,
                userId = clean,
                username = "writer",
                displayName = "ANGELRYN Friend",
                avatarKey = "quill_navy",
                publicAccount = false
            )
        }
    }
    resolved.putAll(writersById)
    return resolved
}

@Keep
@IgnoreExtraProperties
data class ProfilePyramidMessage(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderUsername: String = "",
    val senderAvatarKey: String = "quill_navy",
    val senderAvatarData: String? = null,
    val text: String = "",
    val replyToName: String = "",
    val seenBy: List<String> = emptyList(),
    val createdAt: Timestamp? = null
)

/**
 * Builds the deterministic list of Pyramid owner IDs whose messages belong in a user's
 * Pyramid Connection feed (always starting with [primaryOwnerId], then [pinnedFriendIds],
 * then remaining [friendIds] sorted for listener stability).
 */
fun buildConnectedPyramidOwnerIds(
    primaryOwnerId: String,
    pinnedFriendIds: List<String>,
    friendIds: Collection<String>,
    maxCount: Int = 25
): List<String> {
    val cleanPrimary = primaryOwnerId.trim()
    val result = LinkedHashSet<String>()
    if (cleanPrimary.isNotBlank()) result.add(cleanPrimary)
    pinnedFriendIds.asSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() && it != cleanPrimary }
        .forEach { if (result.size < maxCount) result.add(it) }
    friendIds.asSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() && it != cleanPrimary }
        .sorted()
        .forEach { if (result.size < maxCount) result.add(it) }
    return result.toList()
}

/**
 * Merges messages across connected users' pyramids, deduplicating by (ownerId, id),
 * sorting chronologically (oldest -> newest, pending local timestamps last), and capping at [limit].
 */
fun mergePyramidConnectionMessages(
    perOwnerLists: List<List<ProfilePyramidMessage>>,
    limit: Int = 120
): List<ProfilePyramidMessage> {
    if (perOwnerLists.isEmpty()) return emptyList()
    val byKey = LinkedHashMap<String, ProfilePyramidMessage>()
    perOwnerLists.forEach { list ->
        list.forEach { msg ->
            if (msg.text.isNotBlank() || msg.id.isNotBlank()) {
                val key = "${msg.ownerId.trim()}:${msg.id.trim()}"
                val prev = byKey[key]
                if (prev == null || (prev.createdAt == null && msg.createdAt != null) || msg.seenBy.size > prev.seenBy.size) {
                    byKey[key] = msg
                }
            }
        }
    }
    return byKey.values
        .sortedWith(
            compareBy<ProfilePyramidMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
                .thenBy { it.id }
        )
        .takeLast(limit.coerceAtLeast(1))
}

/**
 * Dynamically builds pyramid triangle rows with NO hard friend cap:
 * 1 friend -> [1]
 * 2-3 friends -> [1, 2]
 * 4-6 friends -> [1, 2, 3]
 * 7-10 friends -> [1, 2, 3, 4]
 * N friends -> grows indefinitely (row 1 = 1, row 2 = 2, ..., row k = k)!
 * Pinned friends appear first in exact custom order, followed by online friends, then offline.
 */
fun buildProfilePyramidRows(
    ownerUserId: String,
    config: ProfilePyramidConfig,
    writersById: Map<String, UserProfile>,
    fallbackFriendIds: Set<String>,
    visibleLimit: Int = Int.MAX_VALUE,
    searchQuery: String = ""
): List<List<UserProfile>> {
    val layout = config.layoutEnum()
    val maxCap = minOf(layout.totalSlots, visibleLimit.coerceAtLeast(1))
    val orderedIds = LinkedHashSet<String>()
    val cleanQuery = searchQuery.trim().lowercase()
    val effectiveWriters = resolvePyramidWritersMap(writersById, config)

    fun matchesQuery(u: UserProfile): Boolean {
        if (cleanQuery.isBlank()) return true
        return u.displayName.lowercase().contains(cleanQuery) ||
            u.username.lowercase().contains(cleanQuery) ||
            u.activityStatus.lowercase().contains(cleanQuery)
    }

    // 1. Pinned custom order first
    config.pinnedFriendIds.forEach { id ->
        val u = effectiveWriters[id]
        if (id.isNotBlank() && id != ownerUserId && u != null && matchesQuery(u)) {
            orderedIds.add(id)
        }
    }
    // 2. All remaining friends (online first, then offline) — NO LIMIT!
    fallbackFriendIds
        .filter { it.isNotBlank() && it != ownerUserId && it !in orderedIds }
        .mapNotNull { effectiveWriters[it] }
        .filter(::matchesQuery)
        .sortedWith(
            compareByDescending<UserProfile> { it.isCurrentlyOnline() }
                .thenBy { it.displayName.lowercase() }
        )
        .forEach { u ->
            if (orderedIds.size < maxCap) orderedIds.add(u.userId)
        }

    val orderedUsers = orderedIds.mapNotNull { effectiveWriters[it] }.take(maxCap)
    if (orderedUsers.isEmpty()) return emptyList()

    val rows = mutableListOf<List<UserProfile>>()
    var cursor = 0
    var rowSize = 1
    val fixed = layout.fixedRowSizes
    while (cursor < orderedUsers.size) {
        val targetWidth = if (fixed != null) {
            if (rowSize - 1 >= fixed.size) break
            fixed[rowSize - 1]
        } else {
            rowSize
        }
        val end = (cursor + targetWidth).coerceAtMost(orderedUsers.size)
        rows.add(orderedUsers.subList(cursor, end))
        cursor = end
        rowSize++
    }
    return rows
}

/** Counts total unique friends eligible for the owner's pyramid (unlimited). */
fun countTotalPyramidFriends(
    ownerUserId: String,
    config: ProfilePyramidConfig,
    writersById: Map<String, UserProfile>,
    fallbackFriendIds: Set<String>
): Int {
    val effectiveWriters = resolvePyramidWritersMap(writersById, config)
    val all = LinkedHashSet<String>()
    config.pinnedFriendIds.forEach { id ->
        if (id.isNotBlank() && id != ownerUserId && effectiveWriters.containsKey(id)) all.add(id)
    }
    fallbackFriendIds.forEach { id ->
        if (id.isNotBlank() && id != ownerUserId && effectiveWriters.containsKey(id)) all.add(id)
    }
    return all.size
}

// =========================================================================
// Merlita AI — "Guess the Impostor" Game inside Profile Pyramid Connection
// =========================================================================
const val MIN_IMPOSTOR_PLAYERS = 3
const val MIN_IMPOSTOR_DURATION_MIN = 1
const val MAX_IMPOSTOR_DURATION_MIN = 5
const val DEFAULT_IMPOSTOR_DURATION_MIN = 3

/** Clamps the Impostor round timer strictly between 1 and 5 minutes. */
fun clampImpostorDurationMinutes(minutes: Int): Int =
    minutes.coerceIn(MIN_IMPOSTOR_DURATION_MIN, MAX_IMPOSTOR_DURATION_MIN)

/** Formats remaining milliseconds into MM:SS for the top countdown timer. */
fun formatImpostorTimerMmSs(remainingMs: Long): String {
    val safeSec = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    val mins = safeSec / 60L
    val secs = safeSec % 60L
    return "%02d:%02d".format(mins, secs)
}

/**
 * Checks whether a submitted note card accidentally says the player's exact secret word
 * (e.g., saying "aso" when the word is "Aso" counts as a leak, while "Aww aww" does NOT).
 */
fun detectLiteralWordLeak(clueText: String, secretWord: String): Boolean {
    val cleanClue = clueText.trim().lowercase()
    val cleanWord = secretWord.trim().lowercase()
    if (cleanClue.isBlank() || cleanWord.isBlank()) return false
    val pattern = Regex("(^|[^\\p{L}\\p{N}])${Regex.escape(cleanWord)}([^\\p{L}\\p{N}]|$)")
    return pattern.containsMatchIn(cleanClue)
}

@Keep
@IgnoreExtraProperties
data class ImpostorGameRoom(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val status: String = "LOBBY", // LOBBY | PLAYING | FINISHED
    val phase: String = "NOTE_CARDS", // NOTE_CARDS | VOTING | REVEAL
    val topic: String = "",
    val crewWord: String = "",
    val impostorWord: String = "",
    val merlitaNote: String = "",
    val aiVerdictText: String = "",
    val aiSuspectId: String = "",
    val generatedBy: String = "Merlita AI",
    val playerIds: List<String> = emptyList(),
    val acceptedIds: List<String> = emptyList(),
    val playerNames: Map<String, String> = emptyMap(),
    val scores: Map<String, Long> = emptyMap(),
    val impostorId: String = "",
    val eliminatedIds: List<String> = emptyList(),
    val votes: Map<String, String> = emptyMap(), // voterId -> suspectId
    val noteCards: Map<String, String> = emptyMap(), // userId -> clue note card
    val leakedWordPlayerIds: List<String> = emptyList(),
    val durationMinutes: Long = DEFAULT_IMPOSTOR_DURATION_MIN.toLong(),
    val roundStartedAtMs: Long = 0L,
    val roundEndsAtMs: Long = 0L,
    val winner: String = "", // "" | CREWMATES | IMPOSTOR | SPLIT
    val lastEventText: String = "",
    val roundResultSummary: String = "",
    val roundNumber: Long = 1L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun effectiveAcceptedIds(): List<String> =
        if (acceptedIds.isNotEmpty()) acceptedIds.filter { it in playerIds }
        else if (status != "LOBBY") playerIds
        else listOfNotNull(hostId.takeIf { it.isNotBlank() })

    fun activePlayerIds(): List<String> {
        val pool = if (status == "LOBBY") playerIds else effectiveAcceptedIds()
        return pool.filter { it !in eliminatedIds }
    }

    fun isWatcher(uid: String): Boolean = uid in eliminatedIds
    fun hasAccepted(uid: String): Boolean = uid in effectiveAcceptedIds()
    fun canStartRound(): Boolean = effectiveAcceptedIds().size >= MIN_IMPOSTOR_PLAYERS
    fun clampedDurationMinutes(): Int = clampImpostorDurationMinutes(durationMinutes.toInt())
    fun effectivePhase(): String = when (status) {
        "FINISHED" -> "REVEAL"
        "PLAYING" -> if (phase == "VOTING" || phase == "REVEAL") phase else "NOTE_CARDS"
        else -> "NOTE_CARDS"
    }
}

/**
 * Builds pyramid triangle rows for the Impostor game players:
 * 3 players -> [[p0], [p1, p2]]
 * 4 players -> [[p0], [p1, p2], [p3]]
 * 6 players -> [[p0], [p1, p2], [p3, p4, p5]]
 */
fun buildImpostorPyramidRows(playerIds: List<String>): List<List<String>> {
    if (playerIds.isEmpty()) return emptyList()
    val rows = mutableListOf<List<String>>()
    var cursor = 0
    var rowWidth = 1
    while (cursor < playerIds.size) {
        val end = (cursor + rowWidth).coerceAtMost(playerIds.size)
        rows.add(playerIds.subList(cursor, end))
        cursor = end
        rowWidth++
    }
    return rows
}

@Keep
@IgnoreExtraProperties
data class ImpostorGameMessage(
    @DocumentId val id: String = "",
    val gameId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val watcher: Boolean = false,
    val createdAt: Timestamp? = null
)

data class ImpostorVoteOutcome(
    val tallyReady: Boolean,
    val eliminatedUserId: String? = null,
    val nextStatus: String = "PLAYING",
    val winner: String = "", // "" | CREWMATES | IMPOSTOR | SPLIT
    val summary: String = "",
    val scoreDeltas: Map<String, Long> = emptyMap()
)

/**
 * Pure vote tally & Scoreboard Machine helper for Guess the Impostor.
 * - 3-player round (2 crewmates + 1 impostor):
 *   - Both crewmates vote the impostor -> CREWMATES win (+10 each crewmate, 0 impostor).
 *   - Split (1 crewmate right, 1 wrong) -> SPLIT (+5 right crewmate, +5 impostor, 0 wrong crewmate).
 *   - Both crewmates miss the impostor -> IMPOSTOR wins (+15 impostor, 0 crewmates).
 * - 4+ player round:
 *   - Majority votes impostor -> CREWMATES win (+10 correct crewmate voters, +5 other crewmates).
 *   - Majority votes innocent -> eliminated player becomes WATCHER; if only 1 crewmate remains, IMPOSTOR wins (+15).
 *   - Tie on 4+ players -> replay voting round with no elimination.
 */
fun evaluateImpostorVotes(game: ImpostorGameRoom): ImpostorVoteOutcome {
    val active = game.activePlayerIds()
    if (active.size < MIN_IMPOSTOR_PLAYERS) {
        return ImpostorVoteOutcome(tallyReady = false)
    }
    val validVotes = game.votes.filterKeys { it in active }.filterValues { it in active }
    if (validVotes.size < active.size) {
        return ImpostorVoteOutcome(tallyReady = false)
    }

    val crewmates = active.filter { it != game.impostorId }
    val impName = game.playerNames[game.impostorId] ?: "Impostor"

    // Dedicated 3-player fair triangle scoring (2 crewmates vs 1 impostor)
    if (active.size == 3 && game.impostorId in active && crewmates.size == 2) {
        val rightCrewmates = crewmates.filter { validVotes[it] == game.impostorId }
        val wrongCrewmates = crewmates.filter { validVotes[it] != game.impostorId }
        val deltas = mutableMapOf<String, Long>()
        return when (rightCrewmates.size) {
            2 -> {
                rightCrewmates.forEach { deltas[it] = 10L }
                ImpostorVoteOutcome(
                    tallyReady = true,
                    eliminatedUserId = game.impostorId,
                    nextStatus = "FINISHED",
                    winner = "CREWMATES",
                    summary = "Both crewmates caught $impName (Impostor)! +10 pts each crewmate.",
                    scoreDeltas = deltas
                )
            }
            1 -> {
                val rightUid = rightCrewmates.first()
                val wrongUid = wrongCrewmates.first()
                val rightName = game.playerNames[rightUid] ?: "Crewmate"
                val wrongName = game.playerNames[wrongUid] ?: "Crewmate"
                deltas[rightUid] = 5L
                deltas[game.impostorId] = 5L
                ImpostorVoteOutcome(
                    tallyReady = true,
                    eliminatedUserId = null,
                    nextStatus = "FINISHED",
                    winner = "SPLIT",
                    summary = "Split round! $rightName guessed right (+5 pts), $wrongName missed (0), and $impName (Impostor) escaped halfway (+5 pts).",
                    scoreDeltas = deltas
                )
            }
            else -> {
                deltas[game.impostorId] = 15L
                ImpostorVoteOutcome(
                    tallyReady = true,
                    eliminatedUserId = null,
                    nextStatus = "FINISHED",
                    winner = "IMPOSTOR",
                    summary = "Both crewmates missed! $impName (Impostor) fools the pyramid and wins +15 pts!",
                    scoreDeltas = deltas
                )
            }
        }
    }

    // 4+ player majority elimination rules
    val counts = validVotes.values.groupingBy { it }.eachCount()
    val topEntry = counts.maxByOrNull { it.value } ?: return ImpostorVoteOutcome(tallyReady = false)
    val tied = counts.values.count { it == topEntry.value } > 1
    if (tied) {
        return ImpostorVoteOutcome(
            tallyReady = true,
            eliminatedUserId = null,
            nextStatus = "PLAYING",
            winner = "",
            summary = "Tie vote! Nobody is out — give another clue and vote again.",
            scoreDeltas = emptyMap()
        )
    }
    val outUid = topEntry.key
    val outName = game.playerNames[outUid] ?: "Player"
    if (outUid == game.impostorId) {
        val deltas = mutableMapOf<String, Long>()
        crewmates.forEach { uid ->
            deltas[uid] = if (validVotes[uid] == game.impostorId) 10L else 5L
        }
        return ImpostorVoteOutcome(
            tallyReady = true,
            eliminatedUserId = outUid,
            nextStatus = "FINISHED",
            winner = "CREWMATES",
            summary = "$outName was the IMPOSTOR! Crewmates win (+10 pts for accurate voters, +5 pts team bonus)!",
            scoreDeltas = deltas
        )
    }
    val remainingNonImpostor = active.filter { it != outUid && it != game.impostorId }
    return if (remainingNonImpostor.size <= 1) {
        val deltas = mapOf(game.impostorId to 15L)
        ImpostorVoteOutcome(
            tallyReady = true,
            eliminatedUserId = outUid,
            nextStatus = "FINISHED",
            winner = "IMPOSTOR",
            summary = "$outName was innocent (now a Watcher). Only 1 crewmate left — $impName (Impostor) wins +15 pts!",
            scoreDeltas = deltas
        )
    } else {
        ImpostorVoteOutcome(
            tallyReady = true,
            eliminatedUserId = outUid,
            nextStatus = "PLAYING",
            winner = "",
            summary = "$outName was NOT the impostor — now watching as a Watcher! Next voting round begins.",
            scoreDeltas = emptyMap()
        )
    }
}

