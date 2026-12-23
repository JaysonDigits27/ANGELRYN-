package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val ANGEL_CHAT_TAG = "AngelAiChatRepo"
private const val CHAT_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val CHAT_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val CHAT_PRIMARY_TIMEOUT_MS = 25_000L
private const val CHAT_FALLBACK_TIMEOUT_MS = 35_000L

private val CHAT_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val CHAT_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val CHAT_TRANSIENT_PHRASES = listOf(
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

data class AngelAiStreamEvent(
    val accumulatedText: String,
    val modelUsed: String
)

/**
 * Repository for ANGEL AI's dedicated, per-user isolated chat conversation.
 * All data lives strictly under /users/{uid}/ai_chat/meta/... and NEVER touches
 * human-to-human /conversations/{id} collections.
 * Inference runs directly through Firebase AI Logic (no API keys stored in client).
 */
class AngelAiChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to chat with ANGEL AI.")

    private fun metaRef(uid: String) =
        db.collection("users").document(uid).collection("ai_chat").document("meta")

    private fun threadsRef(uid: String) = metaRef(uid).collection("threads")
    private fun messagesRef(uid: String) = metaRef(uid).collection("messages")
    private fun usageRef(uid: String, dateKey: String) =
        db.collection("users").document(uid).collection("ai_usage").document(dateKey)
    private fun configRef() = db.collection("angel_ai_config").document("official")
    private fun statsRef(dateKey: String) = db.collection("angel_ai_stats").document(dateKey)

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // --- Real-time Observers ---

    fun observeConfig(): Flow<AngelAiConfig> = flow {
        val uid = requireUserId()
        emitAll(
            configRef()
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) AngelAiConfig()
                    else snap.toObject(AngelAiConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AngelAiConfig()
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.GET, "angel_ai_config/official", uid)
        )
    }

    fun observeMeta(): Flow<AngelAiChatMeta?> = flow {
        val uid = requireUserId()
        emitAll(
            metaRef(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(AngelAiChatMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.GET, "users/$uid/ai_chat/meta", uid)
        )
    }

    fun observeThreads(): Flow<List<AngelAiThread>> = flow {
        val uid = requireUserId()
        emitAll(
            threadsRef(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AngelAiThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/ai_chat/meta/threads", uid)
        )
    }

    fun observeMessagesForThread(threadId: String): Flow<List<AngelAiMessage>> = flow {
        val uid = requireUserId()
        val cleanThread = threadId.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID }
        emitAll(
            messagesRef(uid)
                .whereEqualTo("threadId", cleanThread)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AngelAiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<AngelAiMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                                .thenBy { it.createdAt?.nanoseconds ?: 0 }
                                .thenBy { it.id }
                        )
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/ai_chat/meta/messages", uid)
        )
    }

    fun observeTodayUsage(): Flow<AngelAiUsage?> = flow {
        val uid = requireUserId()
        val dateKey = manilaDateKey()
        emitAll(
            usageRef(uid, dateKey)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(AngelAiUsage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.GET, "users/$uid/ai_usage/$dateKey", uid)
        )
    }

    // --- Founder-Only Observers ---

    fun observeDailyStats(isAdmin: Boolean): Flow<List<AngelAiDailyStats>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("angel_ai_stats")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(14)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AngelAiDailyStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "angel_ai_stats", uid)
        )
    }

    fun observeRecentErrors(isAdmin: Boolean): Flow<List<AngelAiErrorLog>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("angel_ai_errors")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AngelAiErrorLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "angel_ai_errors", uid)
        )
    }

    // --- Metadata & Thread Management (Guarantees Single Conversation Per User) ---

    suspend fun ensureConversationExists(): Result<AngelAiChatMeta> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/ai_chat/meta"
        try {
            val docRef = metaRef(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(AngelAiChatMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AngelAiChatMeta(userId = uid, conversationId = angelAiConversationId(uid))
                val activeTid = existing.activeThreadId.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID }
                val activeThreadRef = threadsRef(uid).document(activeTid)
                val threadSnap = activeThreadRef.get().await()
                if (!threadSnap.exists()) {
                    activeThreadRef.set(
                        mapOf(
                            "userId" to uid,
                            "title" to if (existing.lastMessagePreview.isNotBlank()) buildThreadTitleFromMessage(existing.lastMessagePreview) else "Chat with ANGEL AI",
                            "lastMessagePreview" to existing.lastMessagePreview.take(300),
                            "messageCount" to existing.messageCount.coerceAtLeast(0L),
                            "createdAt" to (existing.createdAt ?: FieldValue.serverTimestamp()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return@withContext Result.success(existing)
            }
            val initialThreadId = ANGEL_AI_DEFAULT_THREAD_ID
            val metaPayload = mapOf(
                "userId" to uid,
                "conversationId" to angelAiConversationId(uid),
                "activeThreadId" to initialThreadId,
                "lastMessagePreview" to "",
                "lastSenderRole" to "NONE",
                "hasUnread" to false,
                "hiddenFromInbox" to false,
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(metaPayload).await()
            threadsRef(uid).document(initialThreadId).set(
                mapOf(
                    "userId" to uid,
                    "title" to "Chat with ANGEL AI",
                    "lastMessagePreview" to "",
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                AngelAiChatMeta(
                    id = "meta",
                    userId = uid,
                    conversationId = angelAiConversationId(uid),
                    activeThreadId = initialThreadId
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markRead(): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext Result.success(Unit)
        try {
            val snap = metaRef(uid).get().await()
            if (snap.exists() && snap.getBoolean("hasUnread") == true) {
                metaRef(uid).update(
                    mapOf(
                        "hasUnread" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/ai_chat/meta")
            Result.failure(e)
        }
    }

    suspend fun setHiddenFromInbox(hidden: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext Result.success(Unit)
        try {
            ensureConversationExists().getOrThrow()
            metaRef(uid).update(
                mapOf(
                    "hiddenFromInbox" to hidden,
                    "hasUnread" to if (hidden) false else FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != FieldValue.delete() }
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/ai_chat/meta")
            Result.failure(e)
        }
    }

    suspend fun startNewThread(): Result<String> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val newThreadId = "thr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        try {
            ensureConversationExists().getOrThrow()
            threadsRef(uid).document(newThreadId).set(
                mapOf(
                    "userId" to uid,
                    "title" to "New Chat",
                    "lastMessagePreview" to "",
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            metaRef(uid).update(
                mapOf(
                    "activeThreadId" to newThreadId,
                    "lastMessagePreview" to "",
                    "lastSenderRole" to "NONE",
                    "hasUnread" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newThreadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/ai_chat/meta/threads/$newThreadId")
            Result.failure(e)
        }
    }

    suspend fun switchToThread(thread: AngelAiThread): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        try {
            metaRef(uid).update(
                mapOf(
                    "activeThreadId" to thread.id,
                    "lastMessagePreview" to thread.lastMessagePreview.take(300),
                    "hasUnread" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/ai_chat/meta")
            Result.failure(e)
        }
    }

    suspend fun saveUserMessage(
        threadId: String,
        text: String,
        isFirstMessageInThread: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(6000)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        val safeThreadId = threadId.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID }
        val msgId = "aim_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        try {
            ensureConversationExists().getOrThrow()
            messagesRef(uid).document(msgId).set(
                mapOf(
                    "userId" to uid,
                    "threadId" to safeThreadId,
                    "role" to "USER",
                    "text" to cleanText,
                    "isError" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val preview = cleanText.take(300)
            val threadRef = threadsRef(uid).document(safeThreadId)
            val threadSnap = threadRef.get().await()
            if (!threadSnap.exists()) {
                threadRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to buildThreadTitleFromMessage(cleanText),
                        "lastMessagePreview" to preview,
                        "messageCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "lastMessagePreview" to preview,
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isFirstMessageInThread) {
                    updates["title"] = buildThreadTitleFromMessage(cleanText)
                }
                threadRef.update(updates).await()
            }

            metaRef(uid).update(
                mapOf(
                    "activeThreadId" to safeThreadId,
                    "lastMessagePreview" to preview,
                    "lastSenderRole" to "USER",
                    "hasUnread" to false,
                    "hiddenFromInbox" to false,
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/ai_chat/meta/messages/$msgId")
            Result.failure(e)
        }
    }

    suspend fun saveAiMessage(
        threadId: String,
        text: String,
        modelUsed: String,
        markUnread: Boolean,
        replaceMessageId: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(6000)
        val safeThreadId = threadId.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID }
        val msgId = replaceMessageId?.takeIf { it.isNotBlank() }
            ?: "aim_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        try {
            val tRef = threadsRef(uid).document(safeThreadId)
            val tSnap = tRef.get().await()
            if (replaceMessageId.isNullOrBlank()) {
                messagesRef(uid).document(msgId).set(
                    mapOf(
                        "userId" to uid,
                        "threadId" to safeThreadId,
                        "role" to "ANGEL_AI",
                        "text" to cleanText,
                        "modelUsed" to modelUsed.take(80),
                        "isError" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (tSnap.exists()) {
                    tRef.update(
                        mapOf(
                            "lastMessagePreview" to cleanText.take(300),
                            "messageCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    tRef.set(
                        mapOf(
                            "userId" to uid,
                            "title" to "Chat with ANGEL AI",
                            "lastMessagePreview" to cleanText.take(300),
                            "messageCount" to 1L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                metaRef(uid).update(
                    mapOf(
                        "lastMessagePreview" to cleanText.take(300),
                        "lastSenderRole" to "ANGEL_AI",
                        "hasUnread" to markUnread,
                        "hiddenFromInbox" to false,
                        "messageCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                messagesRef(uid).document(msgId).update(
                    mapOf(
                        "text" to cleanText,
                        "modelUsed" to modelUsed.take(80),
                        "isError" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (tSnap.exists()) {
                    tRef.update(
                        mapOf(
                            "lastMessagePreview" to cleanText.take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                metaRef(uid).update(
                    mapOf(
                        "lastMessagePreview" to cleanText.take(300),
                        "lastSenderRole" to "ANGEL_AI",
                        "hasUnread" to markUnread,
                        "hiddenFromInbox" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/ai_chat/meta/messages/$msgId")
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(threadId: String, messageId: String, remainingPreview: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val uid = auth.currentUser?.uid
                ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
            try {
                messagesRef(uid).document(messageId).delete().await()
                val tRef = threadsRef(uid).document(threadId.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID })
                if (tRef.get().await().exists()) {
                    tRef.update(
                        mapOf(
                            "lastMessagePreview" to remainingPreview.take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (metaRef(uid).get().await().exists()) {
                    metaRef(uid).update(
                        mapOf(
                            "lastMessagePreview" to remainingPreview.take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, "users/$uid/ai_chat/meta/messages/$messageId")
                Result.failure(e)
            }
        }

    suspend fun clearThread(threadId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val safeThreadId = threadId.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID }
        try {
            val snap = messagesRef(uid).whereEqualTo("threadId", safeThreadId).get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            threadsRef(uid).document(safeThreadId).set(
                mapOf(
                    "userId" to uid,
                    "title" to "Chat with ANGEL AI",
                    "lastMessagePreview" to "",
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            metaRef(uid).update(
                mapOf(
                    "lastMessagePreview" to "",
                    "lastSenderRole" to "NONE",
                    "hasUnread" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/ai_chat/meta/messages")
            Result.failure(e)
        }
    }

    suspend fun deleteThread(threadId: String, nextActiveThreadId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val uid = auth.currentUser?.uid
                ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
            try {
                val snap = messagesRef(uid).whereEqualTo("threadId", threadId).get().await()
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.delete(threadsRef(uid).document(threadId))
                batch.commit().await()
                if (nextActiveThreadId.isNotBlank()) {
                    val nextSnap = threadsRef(uid).document(nextActiveThreadId).get().await()
                    metaRef(uid).update(
                        mapOf(
                            "activeThreadId" to nextActiveThreadId,
                            "lastMessagePreview" to nextSnap.getString("lastMessagePreview").orEmpty().take(300),
                            "hasUnread" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, "users/$uid/ai_chat/meta/threads/$threadId")
                Result.failure(e)
            }
        }

    // --- Usage Tracking & Aggregated Founder Telemetry (ZERO private message content!) ---

    suspend fun recordUsageAndStats(
        isRegeneration: Boolean = false,
        isError: Boolean = false,
        errorType: String = ""
    ) = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid ?: return@withContext
        val dateKey = manilaDateKey()
        // Per-user usage counter
        runCatching {
            val uRef = usageRef(uid, dateKey)
            val snap = uRef.get().await()
            if (!snap.exists()) {
                uRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "messageCount" to if (isError) 0L else 1L,
                        "errorCount" to if (isError) 1L else 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (isError) updates["errorCount"] = FieldValue.increment(1L)
                else updates["messageCount"] = FieldValue.increment(1L)
                uRef.update(updates).await()
            }
        }
        // Aggregated Founder stats (no userId, no email, no message text)
        runCatching {
            val sRef = statsRef(dateKey)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (isError) {
                updates["totalErrors"] = FieldValue.increment(1L)
                if (errorType.isNotBlank()) updates["lastErrorType"] = errorType.take(60)
            } else if (isRegeneration) {
                updates["totalRegenerations"] = FieldValue.increment(1L)
            } else {
                updates["totalMessages"] = FieldValue.increment(1L)
            }
            try {
                sRef.update(updates).await()
            } catch (notFound: FirebaseFirestoreException) {
                if (notFound.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    val createPayload = mutableMapOf<String, Any>(
                        "dateKey" to dateKey,
                        "totalMessages" to if (!isError && !isRegeneration) 1L else 0L,
                        "totalRegenerations" to if (!isError && isRegeneration) 1L else 0L,
                        "totalErrors" to if (isError) 1L else 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (isError && errorType.isNotBlank()) {
                        createPayload["lastErrorType"] = errorType.take(60)
                    }
                    sRef.set(createPayload).await()
                } else {
                    throw notFound
                }
            }
        }
    }

    suspend fun recordSanitizedError(error: Throwable, modelName: String) = withContext(Dispatchers.IO) {
        if (auth.currentUser == null) return@withContext
        val (errorType, safeMessage) = sanitizeAiErrorForTelemetry(error)
        runCatching {
            val errId = "err_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("angel_ai_errors").document(errId).set(
                mapOf(
                    "errorType" to errorType.take(60),
                    "modelName" to modelName.take(80),
                    "sanitizedMessage" to safeMessage.take(300),
                    "dateKey" to manilaDateKey(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        recordUsageAndStats(isError = true, errorType = errorType)
    }

    suspend fun adminClearErrorLogs(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            requireUserId()
            val snap = db.collection("angel_ai_errors").limit(40).get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "angel_ai_errors")
            Result.failure(e)
        }
    }

    suspend fun adminSaveConfig(config: AngelAiConfig): Result<Unit> = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        try {
            val validStatus = when (config.availabilityStatus.uppercase()) {
                "ONLINE", "BUSY", "MAINTENANCE" -> config.availabilityStatus.uppercase()
                else -> "ONLINE"
            }
            configRef().set(
                mapOf(
                    "enabled" to config.enabled,
                    "availabilityStatus" to validStatus,
                    "availabilityNotice" to config.availabilityNotice.trim().take(240),
                    "personalityPreset" to config.personalityPreset.trim().take(40).ifBlank { "FRIENDLY" },
                    "systemInstruction" to config.effectiveSystemInstruction().take(2000),
                    "dailyMessageLimit" to config.dailyMessageLimit.coerceIn(0L, 500L),
                    "maxHistoryTurns" to config.maxHistoryTurns.coerceIn(2L, 30L),
                    "maxOutputTokens" to config.maxOutputTokens.coerceIn(256L, 2048L),
                    "welcomeMessage" to config.welcomeMessage.trim().take(400).ifBlank { DEFAULT_ANGEL_AI_WELCOME },
                    "updatedBy" to uid.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "angel_ai_config/official")
            Result.failure(e)
        }
    }

    // --- Real Multi-Turn AI Streaming via Firebase AI Logic ---

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: String,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = maxTokens.coerceIn(256, 2048)
            temperature = 0.85f
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(systemInstruction)
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || CHAT_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return CHAT_TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                CHAT_TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private fun buildHistoryContent(
        priorMessages: List<AngelAiMessage>,
        maxTurns: Int
    ): List<Content> {
        val valid = priorMessages
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(maxTurns.coerceIn(2, 30))
        // Gemini chat history should begin with a user turn when possible
        val trimmedStart = valid.dropWhile { it.role != "USER" }
        return trimmedStart.map { msg ->
            val role = if (msg.role == "ANGEL_AI") "model" else "user"
            content(role) { text(msg.text.trim()) }
        }
    }

    fun streamChatReply(
        priorMessages: List<AngelAiMessage>,
        latestUserMessage: String,
        config: AngelAiConfig
    ): Flow<AngelAiStreamEvent> = flow {
        val sysPrompt = config.effectiveSystemInstruction()
        val maxTokens = config.maxOutputTokens.toInt().coerceIn(256, 2048)
        val history = buildHistoryContent(priorMessages, config.maxHistoryTurns.toInt())

        val primary by lazy {
            buildModel(CHAT_PRIMARY_MODEL, ThinkingLevel.LOW, sysPrompt, maxTokens)
        }
        val fallback by lazy {
            buildModel(CHAT_FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysPrompt, maxTokens)
        }

        var emittedAny = false
        var fallbackNeeded = false
        try {
            withTimeout(CHAT_PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(latestUserMessage.trim()).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAny = true
                        accumulated.append(delta)
                        emit(AngelAiStreamEvent(accumulated.toString(), CHAT_PRIMARY_MODEL))
                    }
                }
                if (accumulated.isBlank()) {
                    throw IllegalStateException("Model returned an empty response.")
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAny) throw e
            Log.w(ANGEL_CHAT_TAG, "Primary chat model timed out; trying fallback", e)
            fallbackNeeded = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAny || !isTransientAiFailure(e)) throw e
            Log.w(ANGEL_CHAT_TAG, "Primary chat model hit transient error; trying fallback", e)
            fallbackNeeded = true
        }

        if (fallbackNeeded) {
            withTimeout(CHAT_FALLBACK_TIMEOUT_MS) {
                val chat = fallback.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(latestUserMessage.trim()).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAny = true
                        accumulated.append(delta)
                        emit(AngelAiStreamEvent(accumulated.toString(), CHAT_FALLBACK_MODEL))
                    }
                }
                if (accumulated.isBlank()) {
                    throw IllegalStateException("Fallback model returned an empty response.")
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun generateGroupHelpReply(
        groupName: String,
        recentMessages: List<DirectMessage>,
        requesterName: String,
        userQuestion: String,
        config: AngelAiConfig
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isAvailableForChat()) {
            return@withContext Result.failure(
                IllegalStateException(config.availabilityNotice.ifBlank { "ANGEL AI is currently unavailable." })
            )
        }
        val cleanQuestion = stripAngelAiMention(userQuestion)
            .ifBlank { userQuestion.trim() }
            .take(1500)
        val contextLines = recentMessages
            .filter { it.text.isNotBlank() && it.messageType != "SYSTEM" }
            .takeLast(8)
            .joinToString("\n") { msg ->
                val who = if (msg.isAiAssistant) "ANGEL AI" else msg.senderName.ifBlank { "Member" }
                "$who: ${msg.text.replace("\n", " ").take(200)}"
            }
        val systemPrompt = buildString {
            append(config.effectiveSystemInstruction())
            append("\n\nYou were explicitly tagged with @Angel AI inside a Messenger group chat")
            if (groupName.isNotBlank()) append(" named \"$groupName\"")
            append(". Reply directly, warmly, and concisely (1–4 sentences unless more detail is asked).")
            append(" Match the user's language (Tagalog, Taglish, English, or Ilocano).")
            append(" Address $requesterName naturally and help the group.")
            append(" Never invent fake facts or claim actions you cannot perform.")
        }
        val prompt = buildString {
            if (contextLines.isNotBlank()) {
                append("Recent group messages:\n")
                append(contextLines)
                append("\n\n")
            }
            append("$requesterName tagged you and asked: $cleanQuestion")
        }
        try {
            val primary = buildModel(CHAT_PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt, 512)
            val replyText = try {
                withTimeout(CHAT_PRIMARY_TIMEOUT_MS) {
                    primary.generateContent(prompt).text.orEmpty().trim()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e) && e !is TimeoutCancellationException) throw e
                val fallback = buildModel(CHAT_FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt, 512)
                withTimeout(CHAT_FALLBACK_TIMEOUT_MS) {
                    fallback.generateContent(prompt).text.orEmpty().trim()
                }
            }
            if (replyText.isBlank()) {
                Result.failure(IllegalStateException("ANGEL AI returned an empty response."))
            } else {
                Result.success(replyText.take(2800))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyAngelAiErrorMessage(e), e))
        }
    }
}

private val ANGEL_AI_MENTION_REGEX = Regex("""(?i)(^|\s)@angel[\s_]*ai\b""")

fun mentionsAngelAi(text: String): Boolean =
    text.isNotBlank() && ANGEL_AI_MENTION_REGEX.containsMatchIn(text)

fun stripAngelAiMention(text: String): String =
    ANGEL_AI_MENTION_REGEX.replace(text, " ").trim().replace(Regex("\\s+"), " ")

