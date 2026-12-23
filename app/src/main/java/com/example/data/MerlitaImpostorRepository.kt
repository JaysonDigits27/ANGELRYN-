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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.random.Random

private const val MERLITA_TAG = "MerlitaImpostorAI"
private const val MERLITA_PRIMARY_TIMEOUT_MS = 25_000L
private const val MERLITA_FALLBACK_TIMEOUT_MS = 35_000L

private val MERLITA_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val MERLITA_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val MERLITA_TRANSIENT_PHRASES = listOf(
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

data class MerlitaWordPairResult(
    val topic: String,
    val crewWord: String,
    val impostorWord: String,
    val merlitaNote: String
)

class MerlitaImpostorRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val wordPairSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "topic" to Schema.string(description = "Short easy category like Food, Animals, Drinks, School, Travel"),
                "crewWord" to Schema.string(description = "Everyday simple word for Crewmates (Filipino or English, 1-2 words)"),
                "impostorWord" to Schema.string(description = "Closely related but distinctly different everyday word for the Impostor (1-2 words)"),
                "merlitaNote" to Schema.string(description = "Playful 1-sentence host hint from Merlita AI that does NOT spoil either word")
            )
        )
    }

    private fun createMerlitaModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = wordPairSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Merlita AI, the lively and warm game master for ANGELRYN's Pyramid 'Guess the Impostor'. " +
                        "Always pick VERY EASY, relatable everyday Filipino/English word pairs that anyone can immediately understand and describe " +
                        "(examples of style: Kape / Tsaa, Mangga / Saging, Pusa / Aso, Sapatos / Tsinelas, Ulan / Bagyo, Gitara / Piano). " +
                        "Never use obscure, academic, or hard words. Avoid repeating the exact example words unless asked. " +
                        "Ensure crewWord and impostorWord are clearly different yet in the same everyday category so giving clues is fun."
                )
            }
        )

    private val primaryModel by lazy {
        createMerlitaModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createMerlitaModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || MERLITA_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return MERLITA_TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                MERLITA_TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(MERLITA_PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(MERLITA_TAG, "Primary Merlita AI timed out after ${MERLITA_PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(MERLITA_TAG, "Primary Merlita AI hit transient error; falling back", e)
        }
        return withTimeout(MERLITA_FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun gamesCol(ownerId: String) =
        db.collection("profile_pyramids").document(ownerId).collection("impostor_games")

    fun observeActiveGames(ownerId: String): Flow<List<ImpostorGameRoom>> = callbackFlow {
        if (ownerId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = gamesCol(ownerId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(12)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "profile_pyramids/$ownerId/impostor_games")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        ImpostorGameRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeGameMessages(ownerId: String, gameId: String): Flow<List<ImpostorGameMessage>> = callbackFlow {
        if (ownerId.isBlank() || gameId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = gamesCol(ownerId).document(gameId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(80)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "impostor_games/$gameId/messages")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        ImpostorGameMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    private suspend fun generateWordPairWithMerlitaAi(
        topicHint: String,
        previousCrewWord: String = ""
    ): MerlitaWordPairResult = withContext(Dispatchers.IO) {
        val cleanTopic = topicHint.trim().ifBlank { "Filipino everyday life, food, pets, school, or home objects" }.take(80)
        val avoidClause = if (previousCrewWord.isNotBlank()) {
            "Do NOT reuse \"$previousCrewWord\" from the previous round."
        } else ""
        val prompt = """
            Generate ONE easy, relatable everyday secret word pair for "Guess the Impostor" inside ANGELRYN's Pyramid.
            Topic hint: "$cleanTopic".
            $avoidClause
            Make sure ordinary people can easily describe the word with fun clues in Tagalog or English.
            Include a playful 1-sentence merlitaNote welcoming the pyramid round without revealing either word.
        """.trimIndent()

        val jsonString = runWithFallback { model ->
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
            throw IllegalStateException("Merlita AI returned an empty response. Please tap Retry.")
        }

        val root = JSONObject(jsonString)
        val topic = root.optString("topic", cleanTopic).trim().ifBlank { "Everyday Mix" }.take(50)
        val crew = root.optString("crewWord", "").trim().take(50)
        val imp = root.optString("impostorWord", "").trim().take(50)
        val note = root.optString("merlitaNote", "").trim()
            .ifBlank { "Magbigay ng simple pero matalinong clue — hanapin ang impostor sa pyramid!" }
            .take(180)

        require(crew.isNotBlank() && imp.isNotBlank() && !crew.equals(imp, ignoreCase = true)) {
            "Merlita AI could not form a distinct word pair. Please tap Retry."
        }
        MerlitaWordPairResult(
            topic = topic,
            crewWord = crew,
            impostorWord = imp,
            merlitaNote = note
        )
    }

    /**
     * Step 1: Create a LOBBY room. Strictly requires host + at least 2 invited friends (3+ players total).
     * Game stays in LOBBY until invited players accept and host taps Start Round with Merlita AI.
     */
    suspend fun createLobby(
        ownerId: String,
        host: UserProfile,
        invitedFriends: List<UserProfile>,
        topicHint: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val participants = (listOf(host) + invitedFriends).distinctBy { it.userId }.take(12)
        if (participants.size < MIN_IMPOSTOR_PLAYERS) {
            return Result.failure(
                IllegalArgumentException("Need at least 3 players total (you + 2 invited friends) so two players aren't both the impostor!")
            )
        }
        val namesMap = participants.associate { it.userId to it.displayName.ifBlank { "Player" }.take(60) }
        val scoresMap = participants.associate { it.userId to 0L }
        val cleanTopic = topicHint.trim().take(50)
        val payload = mapOf(
            "ownerId" to ownerId,
            "hostId" to uid,
            "hostName" to host.displayName.ifBlank { "Host" }.take(60),
            "status" to "LOBBY",
            "topic" to cleanTopic,
            "crewWord" to "",
            "impostorWord" to "",
            "merlitaNote" to "Waiting for at least 3 players to join before Merlita AI deals secret words.",
            "generatedBy" to "Merlita AI",
            "playerIds" to participants.map { it.userId },
            "acceptedIds" to listOf(uid),
            "playerNames" to namesMap,
            "scores" to scoresMap,
            "impostorId" to "",
            "eliminatedIds" to emptyList<String>(),
            "votes" to emptyMap<String, String>(),
            "winner" to "",
            "lastEventText" to "${host.displayName.ifBlank { "Host" }} invited ${participants.size - 1} friends to the Pyramid Impostor lobby! Tap Join / Accept to get ready.",
            "roundResultSummary" to "",
            "roundNumber" to 1L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val docRef = gamesCol(ownerId).add(payload).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "profile_pyramids/$ownerId/impostor_games")
            Result.failure(e)
        }
    }

    /**
     * Step 2: Invited friend taps Accept / Join inside the LOBBY.
     */
    suspend fun acceptInvite(ownerId: String, game: ImpostorGameRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (game.status != "LOBBY") {
            return Result.failure(IllegalStateException("This round has already started."))
        }
        if (uid !in game.playerIds) {
            return Result.failure(IllegalStateException("You are not on the invite list for this pyramid room."))
        }
        val accepted = (game.effectiveAcceptedIds() + uid).distinct()
        val myName = game.playerNames[uid] ?: "A friend"
        val readyLabel = if (accepted.size >= MIN_IMPOSTOR_PLAYERS) {
            "$myName joined! (${accepted.size}/${game.playerIds.size} ready — Host can start now!)"
        } else {
            "$myName joined! (${accepted.size}/${game.playerIds.size} ready — need at least 3 players)"
        }
        return try {
            gamesCol(ownerId).document(game.id).update(
                mapOf(
                    "acceptedIds" to accepted,
                    "lastEventText" to readyLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "impostor_games/${game.id}")
            Result.failure(e)
        }
    }

    /**
     * Step 3: Host starts Round 1 (from LOBBY) or Next Round (from FINISHED).
     * Calls Merlita AI cleanly — never swallows failures into mock words.
     */
    suspend fun startRound(
        ownerId: String,
        game: ImpostorGameRoom,
        topicHint: String = game.topic
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (game.hostId != uid) {
            return Result.failure(IllegalStateException("Only the host (${game.hostName}) can start the round."))
        }
        val readyPlayers = game.effectiveAcceptedIds()
        if (readyPlayers.size < MIN_IMPOSTOR_PLAYERS) {
            return Result.failure(
                IllegalArgumentException("Wait for at least 3 players to Accept / Join before starting! (${readyPlayers.size}/3 ready)")
            )
        }
        val wordPair = try {
            generateWordPairWithMerlitaAi(
                topicHint = topicHint,
                previousCrewWord = game.crewWord
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(MERLITA_TAG, "Merlita AI word generation failed", e)
            return Result.failure(
                IllegalStateException(
                    friendlyAngelAiErrorMessage(e).ifBlank { "Merlita AI couldn't prepare words right now. Please tap Retry." }
                )
            )
        }
        val impostorId = readyPlayers[Random.nextInt(readyPlayers.size)]
        val nextRound = if (game.status == "FINISHED") game.roundNumber + 1L else game.roundNumber
        val preservedScores = readyPlayers.associateWith { game.scores[it] ?: 0L } + game.scores
        val update = mapOf(
            "status" to "PLAYING",
            "topic" to wordPair.topic,
            "crewWord" to wordPair.crewWord,
            "impostorWord" to wordPair.impostorWord,
            "merlitaNote" to wordPair.merlitaNote,
            "impostorId" to impostorId,
            "eliminatedIds" to emptyList<String>(),
            "votes" to emptyMap<String, String>(),
            "winner" to "",
            "roundResultSummary" to "",
            "roundNumber" to nextRound,
            "scores" to preservedScores,
            "lastEventText" to "Round $nextRound started! Merlita AI dealt secret words to ${readyPlayers.size} players. Give a clue & vote the impostor!",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            gamesCol(ownerId).document(game.id).update(update).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "impostor_games/${game.id}")
            Result.failure(e)
        }
    }

    suspend fun castVote(
        ownerId: String,
        game: ImpostorGameRoom,
        suspectId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (game.status != "PLAYING") return Result.failure(IllegalStateException("Round is not active."))
        if (uid in game.eliminatedIds) {
            return Result.failure(IllegalStateException("You are a Watcher now — you can watch and chat, not vote."))
        }
        val active = game.activePlayerIds()
        if (uid !in active || suspectId !in active || suspectId == uid) {
            return Result.failure(IllegalArgumentException("Tap another active player in the pyramid to vote."))
        }
        val updatedVotes = game.votes.toMutableMap().apply { put(uid, suspectId) }
        val projected = game.copy(votes = updatedVotes)
        val outcome = evaluateImpostorVotes(projected)
        val docRef = gamesCol(ownerId).document(game.id)
        val update = if (outcome.tallyReady) {
            val newEliminated = if (outcome.eliminatedUserId != null && outcome.nextStatus == "PLAYING") {
                (game.eliminatedIds + outcome.eliminatedUserId).distinct()
            } else if (outcome.eliminatedUserId != null && outcome.winner == "CREWMATES") {
                (game.eliminatedIds + outcome.eliminatedUserId).distinct()
            } else {
                game.eliminatedIds
            }
            val mergedScores = game.scores.toMutableMap()
            outcome.scoreDeltas.forEach { (pid, delta) ->
                mergedScores[pid] = (mergedScores[pid] ?: 0L) + delta
            }
            mapOf(
                "votes" to emptyMap<String, String>(),
                "eliminatedIds" to newEliminated,
                "status" to outcome.nextStatus,
                "winner" to outcome.winner,
                "scores" to mergedScores,
                "lastEventText" to outcome.summary,
                "roundResultSummary" to outcome.summary,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        } else {
            mapOf(
                "votes" to updatedVotes,
                "lastEventText" to "${game.playerNames[uid] ?: "A player"} locked in a vote (${updatedVotes.size}/${active.size}).",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
        return try {
            docRef.update(update).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "impostor_games/${game.id}")
            Result.failure(e)
        }
    }

    suspend fun leaveGame(ownerId: String, game: ImpostorGameRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val docRef = gamesCol(ownerId).document(game.id)
        val newPlayers = game.playerIds.filter { it != uid }
        val newAccepted = game.effectiveAcceptedIds().filter { it != uid }
        val newEliminated = game.eliminatedIds.filter { it != uid }
        val newVotes = game.votes.filterKeys { it != uid }.filterValues { it != uid }
        val leftName = game.playerNames[uid] ?: "A player"
        val finishedNow = game.status == "PLAYING" && (newAccepted.size < MIN_IMPOSTOR_PLAYERS || uid == game.impostorId)
        val update = if (finishedNow) {
            mapOf(
                "playerIds" to newPlayers,
                "acceptedIds" to newAccepted,
                "eliminatedIds" to newEliminated,
                "votes" to emptyMap<String, String>(),
                "status" to "FINISHED",
                "winner" to if (uid == game.impostorId) "CREWMATES" else game.winner,
                "lastEventText" to "$leftName left the pyramid — round ended (minimum 3 active players needed).",
                "roundResultSummary" to "$leftName left the pyramid.",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        } else {
            mapOf(
                "playerIds" to newPlayers,
                "acceptedIds" to newAccepted,
                "eliminatedIds" to newEliminated,
                "votes" to newVotes,
                "lastEventText" to "$leftName left the room.",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
        return try {
            docRef.update(update).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "impostor_games/${game.id}")
            Result.failure(e)
        }
    }

    suspend fun sendClueMessage(
        ownerId: String,
        game: ImpostorGameRoom,
        sender: UserProfile,
        text: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val clean = text.trim().take(280)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        val payload = mapOf(
            "gameId" to game.id,
            "senderId" to uid,
            "senderName" to sender.displayName.ifBlank { "Player" }.take(60),
            "text" to clean,
            "watcher" to (uid in game.eliminatedIds),
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            gamesCol(ownerId).document(game.id).collection("messages").add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "impostor_games/${game.id}/messages")
            Result.failure(e)
        }
    }
}
