package com.example.data

import android.content.Context
import android.net.Uri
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private const val QUIZ_AI_TAG = "PyramidQuizAI"
private const val QUIZ_PRIMARY_TIMEOUT_MS = 25_000L
private const val QUIZ_FALLBACK_TIMEOUT_MS = 35_000L
private const val QUIZ_MAX_INLINE_FILE_BYTES = 10 * 1024 * 1024 // 10 MB safe ceiling

private val QUIZ_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val QUIZ_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val QUIZ_TRANSIENT_PHRASES = listOf(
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

class PyramidQuizRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun roomsCol() = db.collection("pyramid_quiz_rooms")
    private fun roomDoc(roomId: String) = roomsCol().document(roomId)

    private val quizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "prompt" to Schema.string(description = "Clear quiz question prompt"),
                            "type" to Schema.string(description = "Exactly MULTIPLE_CHOICE or IDENTIFICATION"),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "4 distinct answer options A..D for MULTIPLE_CHOICE, or empty list for IDENTIFICATION"
                            ),
                            "correctIndex" to Schema.integer(description = "0-based index (0..3) of correct option for MULTIPLE_CHOICE; 0 for IDENTIFICATION"),
                            "acceptedAnswer" to Schema.string(description = "Exact concise correct answer text for IDENTIFICATION (empty for MULTIPLE_CHOICE)"),
                            "explanation" to Schema.string(description = "1 short sentence explaining the answer")
                        )
                    ),
                    description = "List of generated quiz questions"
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
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are ANGELRYN Quiz Master AI. Generate fun, accurate, school & general-knowledge Kahoot-style quiz questions " +
                        "for friends racing with 2D animal characters. " +
                        "Follow requested format strictly: MULTIPLE_CHOICE questions MUST have exactly 4 distinct concise options and a valid correctIndex (0..3); " +
                        "IDENTIFICATION questions MUST have a clear short acceptedAnswer (1-4 words) that players can type directly and options=[] ."
                )
            }
        )

    private val primaryModel by lazy { createQuizModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModel by lazy { createQuizModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || QUIZ_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return QUIZ_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                QUIZ_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(QUIZ_PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(QUIZ_AI_TAG, "Primary quiz model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(QUIZ_AI_TAG, "Primary quiz model hit transient failure; falling back", e)
        }
        return withTimeout(QUIZ_FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private suspend fun generateBatch(
        promptText: String,
        inlineBytes: ByteArray? = null,
        inlineMimeType: String? = null,
        startIndex: Int = 1
    ): List<PyramidQuizQuestion> {
        val rawJson = runWithFallback { model ->
            val buf = StringBuilder()
            val reqContent = content {
                if (inlineBytes != null && !inlineMimeType.isNullOrBlank()) {
                    inlineData(inlineBytes, inlineMimeType)
                }
                text(promptText)
            }
            model.generateContentStream(reqContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buf.append(delta)
            }
            buf.toString()
        }
        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty quiz response. Please try again.")
        }
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("questions")
            ?: throw IllegalStateException("AI did not return quiz questions. Please retry.")

        val out = mutableListOf<PyramidQuizQuestion>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val prompt = item.optString("prompt", "").trim().take(260)
            if (prompt.isBlank()) continue
            val rawType = item.optString("type", QuizQuestionType.MULTIPLE_CHOICE.name).trim()
            val qType = if (rawType.equals("IDENTIFICATION", true)) {
                QuizQuestionType.IDENTIFICATION
            } else {
                QuizQuestionType.MULTIPLE_CHOICE
            }
            if (qType == QuizQuestionType.IDENTIFICATION) {
                val accepted = item.optString("acceptedAnswer", "").trim().take(140)
                if (accepted.isBlank()) continue
                out.add(
                    PyramidQuizQuestion(
                        id = "aiq_${startIndex + out.size}",
                        prompt = prompt,
                        type = QuizQuestionType.IDENTIFICATION.name,
                        options = emptyList(),
                        correctIndex = 0,
                        acceptedAnswer = accepted,
                        explanation = item.optString("explanation", "").trim().take(180),
                        points = 1000L
                    )
                )
            } else {
                val optsJson = item.optJSONArray("options") ?: continue
                val opts = mutableListOf<String>()
                for (j in 0 until minOf(4, optsJson.length())) {
                    val opt = optsJson.optString(j, "").trim().take(120)
                    if (opt.isNotBlank()) opts.add(opt)
                }
                if (opts.size < 2) continue
                while (opts.size < 4) {
                    opts.add("Option ${'A' + opts.size}")
                }
                val correctIdx = item.optInt("correctIndex", 0).coerceIn(0, 3)
                out.add(
                    PyramidQuizQuestion(
                        id = "aiq_${startIndex + out.size}",
                        prompt = prompt,
                        type = QuizQuestionType.MULTIPLE_CHOICE.name,
                        options = opts.take(4),
                        correctIndex = correctIdx,
                        acceptedAnswer = "",
                        explanation = item.optString("explanation", "").trim().take(180),
                        points = 1000L
                    )
                )
            }
        }
        return out
    }

    /**
     * Generates up to 50 quiz questions via Firebase AI Logic (supports optional picked file or URL/text).
     * Automatically batches >25 requests into two calls so all 50 arrive without truncation.
     */
    suspend fun generateAiQuiz(
        topic: String,
        requestedCount: Int,
        format: QuizGenerationFormat,
        sourceUrlOrNotes: String = "",
        pickedUri: Uri? = null,
        context: Context? = null
    ): Result<List<PyramidQuizQuestion>> = withContext(Dispatchers.IO) {
        try {
            val totalCount = clampAiQuizQuestionCount(requestedCount)
            val cleanTopic = topic.trim().ifBlank { "General Knowledge" }.take(120)
            var extractedText = ""
            var inlineBytes: ByteArray? = null
            var inlineMime: String? = null

            // 1. Read optional picked file safely using ContentResolver (zero broad storage permissions)
            if (pickedUri != null && context != null) {
                val mime = context.contentResolver.getType(pickedUri)?.lowercase().orEmpty()
                val isTextMime = mime.startsWith("text/") ||
                    mime.contains("json") ||
                    mime.contains("csv") ||
                    mime.contains("xml") ||
                    pickedUri.toString().lowercase().let {
                        it.endsWith(".txt") || it.endsWith(".md") || it.endsWith(".csv")
                    }
                if (isTextMime) {
                    context.contentResolver.openInputStream(pickedUri)?.use { stream ->
                        extractedText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
                            .readText()
                            .take(28_000)
                    }
                } else if (mime.startsWith("image/") || mime == "application/pdf") {
                    context.contentResolver.openInputStream(pickedUri)?.use { stream ->
                        val bytes = stream.readBytes()
                        if (bytes.size > QUIZ_MAX_INLINE_FILE_BYTES) {
                            throw IllegalArgumentException("Selected file is larger than 10 MB. Please choose a smaller file.")
                        }
                        inlineBytes = bytes
                        inlineMime = mime
                    }
                } else {
                    context.contentResolver.openInputStream(pickedUri)?.use { stream ->
                        val bytes = stream.readBytes()
                        if (bytes.size <= QUIZ_MAX_INLINE_FILE_BYTES) {
                            val candidateText = bytes.toString(Charsets.UTF_8).trim()
                            if (candidateText.count { it.isLetterOrDigit() } > candidateText.length / 4) {
                                extractedText = candidateText.take(28_000)
                            } else {
                                throw IllegalArgumentException("Unsupported file type. Pick a PDF, image, TXT, MD, or CSV file.")
                            }
                        } else {
                            throw IllegalArgumentException("Selected file is too large (max 10 MB).")
                        }
                    }
                }
            }

            // 2. Handle optional pasted URL or study notes
            val cleanSource = sourceUrlOrNotes.trim()
            if (cleanSource.isNotBlank()) {
                val trimmedLine = cleanSource.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                if ((trimmedLine.startsWith("https://", true) || trimmedLine.startsWith("http://", true)) &&
                    cleanSource.lines().size <= 2
                ) {
                    val fetched = fetchReadableUrlText(trimmedLine)
                    if (fetched.isNotBlank()) {
                        extractedText = buildString {
                            if (extractedText.isNotBlank()) appendLine(extractedText)
                            append(fetched)
                        }.take(28_000)
                    } else if (inlineBytes == null) {
                        throw IllegalArgumentException(
                            "Could not download text from that link directly. Paste the text notes or upload the file instead."
                        )
                    }
                } else {
                    extractedText = buildString {
                        if (extractedText.isNotBlank()) appendLine(extractedText)
                        append(cleanSource)
                    }.take(28_000)
                }
            }

            val formatInstruction = when (format) {
                QuizGenerationFormat.MULTIPLE_CHOICE ->
                    "ALL questions MUST have type=\"MULTIPLE_CHOICE\" with 4 options and correctIndex (0..3)."
                QuizGenerationFormat.IDENTIFICATION ->
                    "ALL questions MUST have type=\"IDENTIFICATION\" with options=[] and short exact acceptedAnswer."
                QuizGenerationFormat.MIXED ->
                    "Mix roughly 65% MULTIPLE_CHOICE (A/B/C/D) and 35% IDENTIFICATION (short typed answer)."
            }

            val sourceClause = if (extractedText.isNotBlank()) {
                "Base every question directly on this study material/document:\n---\n$extractedText\n---"
            } else if (inlineBytes != null) {
                "Base every question directly on the attached file/document above."
            } else {
                "Topic / Subject: \"$cleanTopic\"."
            }

            val batchCounts = if (totalCount <= 25) listOf(totalCount) else listOf(25, totalCount - 25)
            val collected = mutableListOf<PyramidQuizQuestion>()
            batchCounts.forEachIndexed { bIdx, batchSize ->
                val avoidList = if (collected.isNotEmpty()) {
                    "\nDo NOT repeat these existing questions:\n" +
                        collected.takeLast(25).joinToString("\n") { "- ${it.prompt}" }
                } else ""
                val prompt = """
                    Generate EXACTLY $batchSize distinct, engaging quiz questions for ANGELRYN's 2D Kahoot Quiz Race.
                    Topic label: "$cleanTopic".
                    $formatInstruction
                    $sourceClause
                    $avoidList
                """.trimIndent()

                val batchQuestions = generateBatch(
                    promptText = prompt,
                    inlineBytes = if (bIdx == 0) inlineBytes else inlineBytes,
                    inlineMimeType = inlineMime,
                    startIndex = collected.size + 1
                )
                batchQuestions.forEach { q ->
                    if (collected.size < PYRAMID_QUIZ_AI_MAX_QUESTIONS &&
                        collected.none { it.prompt.equals(q.prompt, ignoreCase = true) }
                    ) {
                        collected.add(q.copy(id = "aiq_${collected.size + 1}"))
                    }
                }
            }

            require(collected.isNotEmpty()) { "AI could not build questions from this input. Please try again." }
            Result.success(collected.take(PYRAMID_QUIZ_AI_MAX_QUESTIONS))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchReadableUrlText(urlString: String): String = try {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "ANGELRYN-QuizBot/1.0")
        }
        try {
            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().take(80_000) }
                raw.replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
                    .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
                    .replace(Regex("<[^>]+>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(24_000)
            } else ""
        } finally {
            conn.disconnect()
        }
    } catch (_: Exception) {
        ""
    }

    private fun observeHostRooms(uid: String): Flow<List<PyramidQuizRoom>> = callbackFlow {
        val reg = roomsCol()
            .whereEqualTo("hostId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "pyramid_quiz_rooms")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(PyramidQuizRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    private fun observeInvitedRooms(uid: String): Flow<List<PyramidQuizRoom>> = callbackFlow {
        val reg = roomsCol()
            .whereArrayContains("invitedUserIds", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "pyramid_quiz_rooms")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(PyramidQuizRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    private fun observeRoomById(roomId: String): Flow<PyramidQuizRoom?> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val reg = roomDoc(roomId).addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.GET, "pyramid_quiz_rooms/$roomId")
                trySend(null)
                return@addSnapshotListener
            }
            val room = snap?.toObject(
                PyramidQuizRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.takeIf { snap.exists() }?.copy(id = snap.id)
            trySend(room)
        }
        awaitClose { reg.remove() }
    }

    fun observeAccessibleQuizRooms(userId: String, deepLinkedRoomId: String? = null): Flow<List<PyramidQuizRoom>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val deepFlow = if (!deepLinkedRoomId.isNullOrBlank()) {
            observeRoomById(deepLinkedRoomId).onStart { emit(null) }
        } else {
            flowOf(null)
        }
        return combine(
            observeHostRooms(userId).onStart { emit(emptyList()) },
            observeInvitedRooms(userId).onStart { emit(emptyList()) },
            deepFlow
        ) { hosted, invited, linked ->
            val merged = LinkedHashMap<String, PyramidQuizRoom>()
            (hosted + invited + listOfNotNull(linked)).forEach { room ->
                if (room.id.isNotBlank()) merged[room.id] = room
            }
            merged.values.sortedWith(
                compareBy<PyramidQuizRoom> {
                    when (it.status) {
                        "PLAYING" -> 0
                        "LOBBY" -> 1
                        else -> 2
                    }
                }.thenByDescending { it.updatedAt?.seconds ?: Long.MAX_VALUE }
            )
        }
    }

    fun observeQuestionSet(roomId: String): Flow<List<PyramidQuizQuestion>> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = roomDoc(roomId).collection("question_sets").document("main")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.GET, "pyramid_quiz_rooms/$roomId/question_sets/main")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val set = snap?.toObject(PyramidQuizQuestionSet::class.java)
                trySend(set?.questions.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    fun observePlayers(roomId: String): Flow<List<PyramidQuizPlayer>> = callbackFlow {
        if (roomId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = roomDoc(roomId).collection("players")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "pyramid_quiz_rooms/$roomId/players")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(PyramidQuizPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(userId = doc.id)
                }.orEmpty()
                trySend(rankQuizPlayers(list))
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchRoomById(roomId: String): Result<PyramidQuizRoom?> {
        val clean = roomId.trim()
        if (clean.isBlank()) return Result.success(null)
        return try {
            val snap = roomDoc(clean).get().await()
            val room = snap.toObject(
                PyramidQuizRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.takeIf { snap.exists() }?.copy(id = snap.id)
            Result.success(room)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.GET, "pyramid_quiz_rooms/$clean")
            Result.failure(e)
        }
    }

    suspend fun createQuizRoom(
        ownerId: String,
        host: UserProfile,
        hostNickname: String,
        hostAnimal: QuizAnimal,
        title: String,
        topic: String,
        sourceType: QuizSourceType,
        inviteAllFriends: Boolean,
        invitedFriends: List<UserProfile>,
        eliminateOnWrong: Boolean,
        secondsPerQuestion: Int,
        questions: List<PyramidQuizQuestion>
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (questions.isEmpty()) return Result.failure(IllegalArgumentException("Add at least 1 question before creating the quiz."))
        val maxCap = if (sourceType == QuizSourceType.CUSTOM_ADMIN) PYRAMID_QUIZ_CUSTOM_MAX_QUESTIONS else PYRAMID_QUIZ_AI_MAX_QUESTIONS
        val cleanQuestions = questions.take(maxCap).mapIndexed { i, q ->
            q.copy(
                id = q.id.ifBlank { "q_${i + 1}" },
                prompt = q.prompt.trim().take(260),
                options = if (q.typeEnum() == QuizQuestionType.MULTIPLE_CHOICE) q.options.take(4) else emptyList(),
                acceptedAnswer = q.acceptedAnswer.trim().take(140),
                explanation = q.explanation.trim().take(180)
            )
        }
        val roomId = "pquiz_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val invitedIds = (listOf(uid) + invitedFriends.map { it.userId })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(250)
        val cleanTitle = title.trim().ifBlank { "Pyramid Quiz Race" }.take(80)
        val cleanTopic = topic.trim().ifBlank { "General Knowledge" }.take(60)
        val cleanHostName = host.displayName.trim().ifBlank { "Host" }.take(80)
        val safeSec = secondsPerQuestion.coerceIn(PYRAMID_QUIZ_MIN_SECONDS, PYRAMID_QUIZ_MAX_SECONDS).toLong()

        val roomPayload = mapOf(
            "ownerId" to ownerId.ifBlank { uid },
            "hostId" to uid,
            "hostName" to cleanHostName,
            "title" to cleanTitle,
            "topic" to cleanTopic,
            "sourceType" to sourceType.name,
            "inviteAllFriends" to inviteAllFriends,
            "invitedUserIds" to invitedIds,
            "status" to "LOBBY",
            "phase" to "QUESTION",
            "eliminateOnWrong" to eliminateOnWrong,
            "secondsPerQuestion" to safeSec,
            "questionCount" to cleanQuestions.size.toLong(),
            "currentQuestionIndex" to 0L,
            "questionStartedAtMs" to 0L,
            "questionEndsAtMs" to 0L,
            "rankingEndsAtMs" to 0L,
            "feedShared" to false,
            "winnerName" to "",
            "winnerScore" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val questionSetPayload = mapOf(
            "roomId" to roomId,
            "hostId" to uid,
            "questions" to cleanQuestions.map { q ->
                mapOf(
                    "id" to q.id,
                    "prompt" to q.prompt,
                    "type" to q.type,
                    "options" to q.options,
                    "correctIndex" to q.correctIndex,
                    "acceptedAnswer" to q.acceptedAnswer,
                    "explanation" to q.explanation,
                    "points" to q.points
                )
            }
        )
        val hostPlayerPayload = mapOf(
            "roomId" to roomId,
            "displayName" to cleanHostName,
            "nickname" to hostNickname.trim().ifBlank { cleanHostName }.take(24),
            "animalKey" to hostAnimal.key,
            "avatarKey" to host.avatarKey.ifBlank { "quill_navy" }.take(60),
            "score" to 0L,
            "streak" to 0L,
            "correctCount" to 0L,
            "wrongCount" to 0L,
            "eliminated" to false,
            "eliminatedAtQuestion" to -1L,
            "answeredQuestionIndices" to emptyList<Long>(),
            "lastAnswerCorrect" to null,
            "lastPointsEarned" to 0L,
            "lastSubmittedText" to "",
            "joinedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val ref = roomDoc(roomId)
            ref.set(roomPayload).await()
            ref.collection("question_sets").document("main").set(questionSetPayload).await()
            ref.collection("players").document(uid).set(hostPlayerPayload).await()

            // Best-effort invite notifications so every invited friend receives an instant deep-link invite
            invitedFriends
                .filter { it.userId.isNotBlank() && it.userId != uid }
                .distinctBy { it.userId }
                .take(200)
                .forEach { friend ->
                    runCatching {
                        val nid = "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                        db.collection("users").document(friend.userId).collection("notifications").document(nid)
                            .set(
                                mapOf(
                                    "recipientId" to friend.userId,
                                    "actorId" to uid,
                                    "actorName" to cleanHostName,
                                    "actorUsername" to host.username.ifBlank { "writer" }.take(40),
                                    "actorAvatarKey" to host.avatarKey.ifBlank { "quill_navy" }.take(60),
                                    "type" to NotificationType.QUIZ_INVITE.name,
                                    "message" to "invited you to 2D Quiz ($roomId): \"$cleanTitle\" (${cleanQuestions.size}Q)!",
                                    "targetId" to roomId,
                                    "secondaryTargetId" to ownerId.ifBlank { uid },
                                    "readStatus" to false,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                }
            Result.success(roomId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "pyramid_quiz_rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun joinOrUpdateRacer(
        room: PyramidQuizRoom,
        profile: UserProfile,
        nickname: String,
        animal: QuizAnimal
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = roomDoc(room.id)
        val playerRef = ref.collection("players").document(uid)
        return try {
            if (uid !in room.invitedUserIds) {
                runCatching {
                    ref.update(
                        mapOf(
                            "invitedUserIds" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            val cleanNickname = nickname.trim().ifBlank { profile.displayName }.ifBlank { "Racer" }.take(24)
            val snap = playerRef.get().await()
            if (snap.exists()) {
                playerRef.update(
                    mapOf(
                        "nickname" to cleanNickname,
                        "animalKey" to animal.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                playerRef.set(
                    mapOf(
                        "roomId" to room.id,
                        "displayName" to profile.displayName.ifBlank { "Racer" }.take(80),
                        "nickname" to cleanNickname,
                        "animalKey" to animal.key,
                        "avatarKey" to profile.avatarKey.ifBlank { "quill_navy" }.take(60),
                        "score" to 0L,
                        "streak" to 0L,
                        "correctCount" to 0L,
                        "wrongCount" to 0L,
                        "eliminated" to false,
                        "eliminatedAtQuestion" to -1L,
                        "answeredQuestionIndices" to emptyList<Long>(),
                        "lastAnswerCorrect" to null,
                        "lastPointsEarned" to 0L,
                        "lastSubmittedText" to "",
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "pyramid_quiz_rooms/${room.id}/players/$uid")
            Result.failure(e)
        }
    }

    suspend fun startQuizRace(room: PyramidQuizRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid != room.hostId) return Result.failure(IllegalStateException("Only the Quiz Admin can start the race."))
        val now = System.currentTimeMillis()
        val ends = now + room.clampedSeconds() * 1000L
        return try {
            roomDoc(room.id).update(
                mapOf(
                    "status" to "PLAYING",
                    "phase" to "QUESTION",
                    "currentQuestionIndex" to 0L,
                    "questionStartedAtMs" to now,
                    "questionEndsAtMs" to ends,
                    "rankingEndsAtMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "pyramid_quiz_rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun startQuestionRankingPhase(room: PyramidQuizRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid != room.hostId) return Result.failure(IllegalStateException("Only the Quiz Admin can advance phases."))
        if (room.status != "PLAYING" || room.isRankingPhase()) return Result.success(Unit)
        val now = System.currentTimeMillis()
        val rankEnds = now + PYRAMID_QUIZ_RANK_SECONDS * 1000L
        return try {
            roomDoc(room.id).update(
                mapOf(
                    "phase" to "RANKING",
                    "rankingEndsAtMs" to rankEnds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "pyramid_quiz_rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun submitPlayerAnswer(
        room: PyramidQuizRoom,
        player: PyramidQuizPlayer,
        question: PyramidQuizQuestion,
        chosenOptionIndex: Int? = null,
        typedAnswer: String? = null
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (room.status != "PLAYING") return Result.failure(IllegalStateException("The quiz race is not active."))
        if (room.isRankingPhase()) return Result.failure(IllegalStateException("Time's up! Viewing the 10-second live rankings."))
        if (player.eliminated) return Result.failure(IllegalStateException("You are eliminated from the race, but you can still watch the scores!"))
        val qIdx = room.activeQuestionIdx().toLong()
        if (qIdx in player.answeredQuestionIndices) {
            return Result.success(player.lastAnswerCorrect == true)
        }
        val correct = isQuizAnswerCorrect(question, chosenOptionIndex, typedAnswer)
        val now = System.currentTimeMillis()
        val remaining = (room.questionEndsAtMs - now).coerceAtLeast(0L)
        val totalMs = room.clampedSeconds() * 1000L
        val earned = computeKahootPoints(correct, remaining, totalMs, player.streak, question.points)
        val nextScore = player.score + earned
        val nextStreak = if (correct) player.streak + 1L else 0L
        val nextCorrect = if (correct) player.correctCount + 1L else player.correctCount
        val nextWrong = if (!correct) player.wrongCount + 1L else player.wrongCount
        val nextEliminated = room.eliminateOnWrong && !correct
        val nextElimAt = if (nextEliminated) qIdx else player.eliminatedAtQuestion
        val submittedSummary = when (question.typeEnum()) {
            QuizQuestionType.MULTIPLE_CHOICE -> chosenOptionIndex?.let { "${'A' + it}" }.orEmpty()
            QuizQuestionType.IDENTIFICATION -> typedAnswer.orEmpty().trim().take(80)
        }
        return try {
            roomDoc(room.id).collection("players").document(uid).update(
                mapOf(
                    "score" to nextScore,
                    "streak" to nextStreak,
                    "correctCount" to nextCorrect,
                    "wrongCount" to nextWrong,
                    "eliminated" to nextEliminated,
                    "eliminatedAtQuestion" to nextElimAt,
                    "answeredQuestionIndices" to (player.answeredQuestionIndices + qIdx).distinct().take(300),
                    "lastAnswerCorrect" to correct,
                    "lastPointsEarned" to earned,
                    "lastSubmittedText" to submittedSummary,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(correct)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "pyramid_quiz_rooms/${room.id}/players/$uid")
            Result.failure(e)
        }
    }

    suspend fun advanceOrFinishQuiz(
        room: PyramidQuizRoom,
        rankedPlayers: List<PyramidQuizPlayer>,
        forceFinish: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid != room.hostId) return Result.failure(IllegalStateException("Only Quiz Admin can advance questions."))
        val nextIdx = room.activeQuestionIdx() + 1
        val shouldFinish = forceFinish || nextIdx >= room.questionCount.toInt()
        return try {
            if (shouldFinish) {
                val winner = rankedPlayers.firstOrNull()
                roomDoc(room.id).update(
                    mapOf(
                        "status" to "FINISHED",
                        "phase" to "FINISHED",
                        "rankingEndsAtMs" to 0L,
                        "winnerName" to (winner?.effectiveNickname() ?: ""),
                        "winnerScore" to (winner?.score ?: 0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val now = System.currentTimeMillis()
                val ends = now + room.clampedSeconds() * 1000L
                roomDoc(room.id).update(
                    mapOf(
                        "phase" to "QUESTION",
                        "rankingEndsAtMs" to 0L,
                        "currentQuestionIndex" to nextIdx.toLong(),
                        "questionStartedAtMs" to now,
                        "questionEndsAtMs" to ends,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "pyramid_quiz_rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun markFeedShared(roomId: String): Result<Unit> = try {
        roomDoc(roomId).update(
            mapOf(
                "feedShared" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "pyramid_quiz_rooms/$roomId")
        Result.failure(e)
    }

    suspend fun deleteQuizRoom(roomId: String): Result<Unit> = try {
        roomDoc(roomId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "pyramid_quiz_rooms/$roomId")
        Result.failure(e)
    }
}
