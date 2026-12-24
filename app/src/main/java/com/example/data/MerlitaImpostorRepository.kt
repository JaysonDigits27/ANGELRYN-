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
private const val MERLITA_FAST_TIMEOUT_MS = 12_000L
private const val MERLITA_BACKUP_TIMEOUT_MS = 25_000L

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

data class MerlitaVerdictResult(
    val verdictText: String,
    val suspectId: String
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

    private val judgeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "verdict" to Schema.string(description = "Lively 2-3 sentence Taglish/English detective analysis from Merlita AI commenting on submitted note cards, praising clever clues like 'Aww aww', flagging literal secret word leaks, and giving a sharp takeaway without crashing."),
                "suspectId" to Schema.string(description = "The exact userId of the player whose note card sounds MOST suspicious or leaked the secret word. Empty string if unclear.")
            )
        )
    }

    private fun createWordModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = wordPairSchema
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Merlita AI, the lively, smart, and warm game master for ANGELRYN's Pyramid 'Guess the Impostor'. " +
                        "Always pick VERY EASY, relatable everyday Filipino/English word pairs that anyone can immediately understand and describe " +
                        "(examples of style: Kape / Tsaa, Mangga / Saging, Aso / Kubeta, Sapatos / Tsinelas, Ulan / Bagyo, Gitara / Piano). " +
                        "Never use obscure, academic, or hard words. Ensure crewWord and impostorWord are clearly different yet fun to bluff."
                )
            }
        )

    private fun createJudgeModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = judgeSchema
                maxOutputTokens = 900
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Merlita AI, the sharp, witty, fair Taglish/English judge for ANGELRYN's Pyramid 'Guess the Impostor' note card game. " +
                        "Players write 1 short clue card each. Saying the exact secret word directly (e.g., typing 'aso' when the word is 'Aso') is a WORD LEAK / caught penalty clue! " +
                        "Playful indirect clues like 'Aww aww' for 'Aso' are GOOD and valid clues. " +
                        "Analyze every submitted note card carefully, spot suspicious bluffing or contradictions, keep it concise (2-3 crisp sentences), " +
                        "and output ONLY valid JSON matching the schema."
                )
            }
        )

    private val fastWordModel by lazy {
        createWordModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val backupWordModel by lazy {
        createWordModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fastJudgeModel by lazy {
        createJudgeModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val backupJudgeModel by lazy {
        createJudgeModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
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

    private suspend fun <T> runFastWithFallback(
        primary: GenerativeModel,
        backup: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(MERLITA_FAST_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(MERLITA_TAG, "Fast Merlita AI timed out after ${MERLITA_FAST_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(MERLITA_TAG, "Fast Merlita AI hit transient error; falling back", e)
        }
        return withTimeout(MERLITA_BACKUP_TIMEOUT_MS) { block(backup) }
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
            Make sure ordinary people can easily write 1 short fun note card clue in Tagalog or English.
            Include a playful 1-sentence merlitaNote welcoming the pyramid round without revealing either word.
        """.trimIndent()

        val jsonString = runFastWithFallback(fastWordModel, backupWordModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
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
            .ifBlank { "Isulat ang short clue note card mo — bawal sabihin mismo ang word!" }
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

    private suspend fun analyzeNoteCardsWithMerlitaAi(
        game: ImpostorGameRoom,
        noteCards: Map<String, String>,
        leakedIds: List<String>,
        revealFinalWinner: Boolean
    ): MerlitaVerdictResult = withContext(Dispatchers.IO) {
        val active = game.activePlayerIds()
        val lines = active.joinToString("\n") { pid ->
            val name = game.playerNames[pid] ?: "Player"
            val card = noteCards[pid]?.trim().orEmpty().ifBlank { "(no note submitted)" }
            val leakTag = if (pid in leakedIds) " [LITERAL_WORD_LEAK]" else ""
            val roleTag = if (revealFinalWinner) {
                if (pid == game.impostorId) " [ACTUAL_IMPOSTOR]" else " [CREWMATE]"
            } else ""
            "- userId=$pid | name=$name$roleTag$leakTag | noteCard=\"$card\""
        }
        val modeInstruction = if (revealFinalWinner) {
            "This is the FINAL verdict. You MAY announce who stood out as the Impostor and praise clever clues vs busted clues. Secret Crew word: \"${game.crewWord}\", Impostor word: \"${game.impostorWord}\"."
        } else {
            "Do NOT explicitly reveal either secret word yet — give detective commentary on the note cards so players can vote wisely! Flag anyone marked [LITERAL_WORD_LEAK] because they blurted out their secret word."
        }
        val prompt = """
            Round ${game.roundNumber} • Topic: ${game.topic.ifBlank { "Mystery" }}
            $modeInstruction

            Submitted Player Note Cards:
            $lines

            Return a sharp, warm, playful 2-3 sentence Taglish/English verdict and the exact userId of the most suspicious player (or "" if unclear).
        """.trimIndent()

        val jsonString = runFastWithFallback(fastJudgeModel, backupJudgeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Merlita AI verdict was empty. Please tap Retry.")
        }
        val root = JSONObject(jsonString)
        val verdict = root.optString("verdict", "").trim().take(550)
        val rawSuspect = root.optString("suspectId", "").trim()
        val validSuspect = if (rawSuspect in active) rawSuspect else ""
        require(verdict.isNotBlank()) { "Merlita AI couldn't finalize commentary right now." }
        MerlitaVerdictResult(verdictText = verdict, suspectId = validSuspect)
    }

    /**
     * Step 1: Create a LOBBY room. Strictly requires host + at least 2 invited friends (3+ players total).
     * Timer is strictly clamped between 1 and 5 minutes.
     */
    suspend fun createLobby(
        ownerId: String,
        host: UserProfile,
        invitedFriends: List<UserProfile>,
        topicHint: String,
        durationMinutes: Int = DEFAULT_IMPOSTOR_DURATION_MIN
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val participants = (listOf(host) + invitedFriends).distinctBy { it.userId }.take(12)
        if (participants.size < MIN_IMPOSTOR_PLAYERS) {
            return Result.failure(
                IllegalArgumentException("Need at least 3 players total (you + 2 invited friends) so two players aren't both the impostor!")
            )
        }
        val clampedMin = clampImpostorDurationMinutes(durationMinutes)
        val namesMap = participants.associate { it.userId to it.displayName.ifBlank { "Player" }.take(60) }
        val scoresMap = participants.associate { it.userId to 0L }
        val cleanTopic = topicHint.trim().take(50)
        val payload = mapOf(
            "ownerId" to ownerId,
            "hostId" to uid,
            "hostName" to host.displayName.ifBlank { "Host" }.take(60),
            "status" to "LOBBY",
            "phase" to "NOTE_CARDS",
            "topic" to cleanTopic,
            "crewWord" to "",
            "impostorWord" to "",
            "merlitaNote" to "Waiting for 3+ players to join • ${clampedMin}m timer ready!",
            "aiVerdictText" to "",
            "aiSuspectId" to "",
            "generatedBy" to "Merlita AI",
            "playerIds" to participants.map { it.userId },
            "acceptedIds" to listOf(uid),
            "playerNames" to namesMap,
            "scores" to scoresMap,
            "impostorId" to "",
            "eliminatedIds" to emptyList<String>(),
            "votes" to emptyMap<String, String>(),
            "noteCards" to emptyMap<String, String>(),
            "leakedWordPlayerIds" to emptyList<String>(),
            "durationMinutes" to clampedMin.toLong(),
            "roundStartedAtMs" to 0L,
            "roundEndsAtMs" to 0L,
            "winner" to "",
            "lastEventText" to "${host.displayName.ifBlank { "Host" }} invited ${participants.size - 1} friends (${clampedMin}m Note Card game)! Tap Accept to get ready.",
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

    /** Step 2: Invited friend taps Accept / Join inside the LOBBY. */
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
     * Sets live countdown timer (1–5 min max) and resets Note Cards phase.
     */
    suspend fun startRound(
        ownerId: String,
        game: ImpostorGameRoom,
        topicHint: String = game.topic,
        durationMinutes: Int = game.clampedDurationMinutes()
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
        val clampedMin = clampImpostorDurationMinutes(durationMinutes)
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
        val nowMs = System.currentTimeMillis()
        val endsMs = nowMs + clampedMin * 60_000L
        val impostorId = readyPlayers[Random.nextInt(readyPlayers.size)]
        val nextRound = if (game.status == "FINISHED") game.roundNumber + 1L else game.roundNumber
        val preservedScores = readyPlayers.associateWith { game.scores[it] ?: 0L } + game.scores
        val update = mapOf(
            "status" to "PLAYING",
            "phase" to "NOTE_CARDS",
            "topic" to wordPair.topic,
            "crewWord" to wordPair.crewWord,
            "impostorWord" to wordPair.impostorWord,
            "merlitaNote" to wordPair.merlitaNote,
            "aiVerdictText" to "",
            "aiSuspectId" to "",
            "impostorId" to impostorId,
            "eliminatedIds" to emptyList<String>(),
            "votes" to emptyMap<String, String>(),
            "noteCards" to emptyMap<String, String>(),
            "leakedWordPlayerIds" to emptyList<String>(),
            "durationMinutes" to clampedMin.toLong(),
            "roundStartedAtMs" to nowMs,
            "roundEndsAtMs" to endsMs,
            "winner" to "",
            "roundResultSummary" to "",
            "roundNumber" to nextRound,
            "scores" to preservedScores,
            "lastEventText" to "Round $nextRound begun (${clampedMin}m)! Write your short Note Card clue — don't say your exact word! Tap Done when ready.",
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

    /**
     * Submits a player's 1-card clue note during NOTE_CARDS phase.
     * Automatically flags literal word leaks (e.g. writing "aso" for "Aso") while allowing clever clues ("Aww aww").
     * When all active players submit, automatically advances to VOTING and asks Merlita AI to analyze.
     */
    suspend fun submitNoteCard(
        ownerId: String,
        game: ImpostorGameRoom,
        noteText: String
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (game.status != "PLAYING") return Result.failure(IllegalStateException("Round is not active."))
        if (uid in game.eliminatedIds) return Result.failure(IllegalStateException("Watchers cannot submit note cards."))
        val clean = noteText.trim().take(120)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Please type a short clue for your note card."))

        val mySecretWord = if (uid == game.impostorId) game.impostorWord else game.crewWord
        val leaked = detectLiteralWordLeak(clean, mySecretWord)
        val updatedNotes = game.noteCards.toMutableMap().apply { put(uid, clean) }
        val updatedLeaks = if (leaked) {
            (game.leakedWordPlayerIds + uid).distinct()
        } else {
            game.leakedWordPlayerIds.filter { it != uid }
        }
        val active = game.activePlayerIds()
        val allSubmitted = active.isNotEmpty() && active.all { !updatedNotes[it].isNullOrBlank() }
        val myName = game.playerNames[uid] ?: "Player"
        val update = mutableMapOf<String, Any>(
            "noteCards" to updatedNotes,
            "leakedWordPlayerIds" to updatedLeaks,
            "lastEventText" to if (allSubmitted) {
                "All ${active.size} Note Cards submitted! Merlita AI is analyzing clues..."
            } else {
                "$myName placed a Note Card (${updatedNotes.keys.count { it in active }}/${active.size})."
            },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (allSubmitted) {
            update["phase"] = "VOTING"
        }
        return try {
            gamesCol(ownerId).document(game.id).update(update).await()
            if (allSubmitted) {
                runCatching {
                    val verdict = analyzeNoteCardsWithMerlitaAi(
                        game = game.copy(noteCards = updatedNotes, leakedWordPlayerIds = updatedLeaks),
                        noteCards = updatedNotes,
                        leakedIds = updatedLeaks,
                        revealFinalWinner = false
                    )
                    gamesCol(ownerId).document(game.id).update(
                        mapOf(
                            "aiVerdictText" to verdict.verdictText,
                            "aiSuspectId" to verdict.suspectId,
                            "lastEventText" to "Cards revealed! Read Merlita AI's clue analysis & tap the suspect to vote.",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }.onFailure { err ->
                    Log.w(MERLITA_TAG, "Merlita clue analysis skipped: ${err.message}")
                }
            }
            Result.success(leaked)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "impostor_games/${game.id}")
            Result.failure(e)
        }
    }

    /**
     * "Done" button — advances NOTE_CARDS straight into VOTING even if the 1–5 min timer hasn't expired yet,
     * and calls Merlita AI to judge the submitted note cards!
     */
    suspend fun finishCluePhaseEarly(
        ownerId: String,
        game: ImpostorGameRoom
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (game.status != "PLAYING") return Result.failure(IllegalStateException("Round is not active."))
        if (uid !in game.playerIds && uid != ownerId) {
            return Result.failure(IllegalStateException("Only players in this game can tap Done."))
        }
        return try {
            gamesCol(ownerId).document(game.id).update(
                mapOf(
                    "phase" to "VOTING",
                    "lastEventText" to "Note Card phase ended! Merlita AI is reviewing clues...",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (game.noteCards.isNotEmpty()) {
                val verdict = analyzeNoteCardsWithMerlitaAi(
                    game = game,
                    noteCards = game.noteCards,
                    leakedIds = game.leakedWordPlayerIds,
                    revealFinalWinner = false
                )
                gamesCol(ownerId).document(game.id).update(
                    mapOf(
                        "aiVerdictText" to verdict.verdictText,
                        "aiSuspectId" to verdict.suspectId,
                        "lastEventText" to "Merlita AI finished checking the cards! Vote who is the Impostor.",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                gamesCol(ownerId).document(game.id).update(
                    mapOf(
                        "lastEventText" to "Time to discuss & vote the Impostor in the pyramid!",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "impostor_games/${game.id}")
            Result.failure(e)
        }
    }

    /**
     * Lets Merlita AI officially decide the winner right away from submitted note cards & leaks,
     * awarding Scoreboard Machine points cleanly.
     */
    suspend fun judgeWithMerlitaNow(
        ownerId: String,
        game: ImpostorGameRoom
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (game.status != "PLAYING") return Result.failure(IllegalStateException("Round is not active."))
        if (uid !in game.playerIds && uid != ownerId) {
            return Result.failure(IllegalStateException("Only players in this game can request Merlita AI verdict."))
        }
        return try {
            val verdict = analyzeNoteCardsWithMerlitaAi(
                game = game,
                noteCards = game.noteCards,
                leakedIds = game.leakedWordPlayerIds,
                revealFinalWinner = true
            )
            val impId = game.impostorId
            val impLeaked = impId in game.leakedWordPlayerIds
            val aiCaughtImpostor = verdict.suspectId == impId || impLeaked
            val impName = game.playerNames[impId] ?: "Impostor"
            val winner = if (aiCaughtImpostor) "CREWMATES" else "IMPOSTOR"
            val mergedScores = game.scores.toMutableMap()
            val active = game.activePlayerIds()
            val summary = if (aiCaughtImpostor) {
                active.filter { it != impId }.forEach { pid ->
                    mergedScores[pid] = (mergedScores[pid] ?: 0L) + 10L
                }
                if (impLeaked) {
                    "Merlita AI caught $impName (Impostor) for leaking their secret word! Crewmates win +10 pts each!"
                } else {
                    "Merlita AI spotted $impName (Impostor) from the note cards! Crewmates win +10 pts each!"
                }
            } else {
                mergedScores[impId] = (mergedScores[impId] ?: 0L) + 15L
                "Merlita AI cleared $impName (Impostor)! Impostor fooled the pyramid and wins +15 pts!"
            }
            gamesCol(ownerId).document(game.id).update(
                mapOf(
                    "status" to "FINISHED",
                    "phase" to "REVEAL",
                    "winner" to winner,
                    "votes" to emptyMap<String, String>(),
                    "scores" to mergedScores,
                    "aiVerdictText" to verdict.verdictText,
                    "aiSuspectId" to verdict.suspectId,
                    "roundResultSummary" to summary,
                    "lastEventText" to summary,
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

    /** Host "Stop" button — immediately stops the current round cleanly. */
    suspend fun stopGame(ownerId: String, game: ImpostorGameRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (game.hostId != uid && ownerId != uid) {
            return Result.failure(IllegalStateException("Only the host (${game.hostName}) can stop the game."))
        }
        return try {
            gamesCol(ownerId).document(game.id).update(
                mapOf(
                    "status" to "FINISHED",
                    "phase" to "REVEAL",
                    "votes" to emptyMap<String, String>(),
                    "winner" to "",
                    "roundResultSummary" to "Game stopped by ${game.hostName}.",
                    "lastEventText" to "Round stopped by host.",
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
                "phase" to if (outcome.nextStatus == "FINISHED") "REVEAL" else "VOTING",
                "winner" to outcome.winner,
                "scores" to mergedScores,
                "lastEventText" to outcome.summary,
                "roundResultSummary" to outcome.summary,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        } else {
            mapOf(
                "votes" to updatedVotes,
                "phase" to "VOTING",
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
                "phase" to "REVEAL",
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

