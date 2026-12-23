package com.example.data

import android.content.Context
import com.example.R
import com.example.util.MediaUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NglAndVerificationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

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

    private var lastNglSendAtMs: Long = 0L
    private var lastNglSentHash: String = ""

    // --- ANONYMOUS NGL MESSAGING ---

    fun observeAnonymousMessages(): Flow<List<AnonymousMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("anonymous_messages")
                .whereEqualTo("recipientId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AnonymousMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.moderationStatus != "REMOVED" }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "anonymous_messages", uid)
        )
    }

    fun observeAllAnonymousMessagesForAdmin(isAdmin: Boolean): Flow<List<AnonymousMessage>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("anonymous_messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AnonymousMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "anonymous_messages", uid)
        )
    }

    fun observeAdminSafetyAuditMap(isAdmin: Boolean): Flow<Map<String, AnonSafetyAudit>> = flow {
        if (!isAdmin) {
            emit(emptyMap())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collectionGroup("safety_audit")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AnonSafetyAudit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.messageId }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "safety_audit", uid)
        )
    }

    suspend fun sendAnonymousMessage(
        recipient: UserProfile,
        sender: UserProfile,
        messageText: String,
        senderConsentedReveal: Boolean,
        needsHelp: Boolean = false,
        angelVerified: Boolean = false,
        angelHelpSummary: String = "",
        helpTicketId: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (sender.suspended || sender.restricted) {
            return Result.failure(IllegalStateException("Your account is currently restricted from sending anonymous messages."))
        }
        val cleanText = messageText.trim().take(1500)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please write a message first."))
        }
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastNglSendAtMs < 15_000L) {
            val waitSec = ((15_000L - (nowMs - lastNglSendAtMs)) / 1000L).coerceAtLeast(1L)
            return Result.failure(IllegalStateException("Anti-spam protection: please wait ${waitSec}s before sending another anonymous note."))
        }
        val sendHash = MediaUtils.sha256Short("${recipient.userId}:${cleanText.lowercase()}")
        if (sendHash.isNotBlank() && sendHash == lastNglSentHash) {
            return Result.failure(IllegalArgumentException("Duplicate message prevented by anti-spam protection."))
        }
        if (!recipient.allowAnonymousMessages) {
            return Result.failure(IllegalStateException("${recipient.displayName} has paused incoming anonymous messages."))
        }
        val lowered = cleanText.lowercase()
        val matchedBlocked = recipient.nglBlockedWords.firstOrNull { word ->
            val cleanWord = word.trim().lowercase()
            cleanWord.isNotEmpty() && lowered.contains(cleanWord)
        }
        if (matchedBlocked != null) {
            return Result.failure(IllegalArgumentException("Message blocked by ${recipient.displayName}'s word filter."))
        }

        val msgId = "ngl_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "anonymous_messages/$msgId"
        return try {
            val safetyDigest = MediaUtils.sha256Short("angelryn_safety_${uid}")
            val safeSummary = angelHelpSummary.trim().take(500)
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipient.userId.take(128),
                "recipientUsername" to recipient.username.ifBlank { "poet" }.take(40),
                "recipientName" to recipient.displayName.ifBlank { "Writer" }.take(80),
                "promptQuestion" to recipient.nglPrompt.ifBlank { DEFAULT_NGL_PROMPT }.take(160),
                "messageText" to cleanText,
                "blocked" to false,
                "repliedText" to "",
                "isSharedAsPost" to false,
                "senderConsentedReveal" to senderConsentedReveal,
                "identityRevealed" to false,
                "moderationStatus" to "ACTIVE",
                "adminSafetyNote" to "",
                "safetyDigest" to safetyDigest,
                "needsHelp" to needsHelp,
                "angelVerified" to angelVerified,
                "angelHelpSummary" to safeSummary,
                "helpTicketId" to helpTicketId.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (senderConsentedReveal) {
                payload["revealedSenderId"] = uid.take(128)
                payload["revealedSenderName"] = sender.displayName.ifBlank { "ANGELRYN Poet" }.take(80)
                payload["revealedSenderUsername"] = sender.username.ifBlank { "poet" }.take(40)
                payload["revealedSenderAvatarKey"] = sender.avatarKey.ifBlank { "quill_navy" }.take(60)
            } else {
                payload["revealedSenderId"] = ""
                payload["revealedSenderName"] = ""
                payload["revealedSenderUsername"] = ""
                payload["revealedSenderAvatarKey"] = "quill_navy"
            }

            db.collection("anonymous_messages").document(msgId).set(payload).await()

            // Founder-only safety audit record (strictly unreadable by recipients or other users)
            runCatching {
                db.collection("anonymous_messages").document(msgId)
                    .collection("safety_audit").document("sender_ref")
                    .set(
                        mapOf(
                            "messageId" to msgId,
                            "senderId" to uid.take(128),
                            "senderName" to sender.displayName.ifBlank { "ANGELRYN Poet" }.take(80),
                            "senderUsername" to sender.username.ifBlank { "poet" }.take(40),
                            "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                            "needsHelp" to needsHelp,
                            "angelVerified" to angelVerified,
                            "angelSummary" to safeSummary,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            lastNglSendAtMs = System.currentTimeMillis()
            lastNglSentHash = sendHash

            val notifId = "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            runCatching {
                db.collection("users").document(recipient.userId)
                    .collection("notifications").document(notifId)
                    .set(
                        mapOf(
                            "recipientId" to recipient.userId,
                            "actorId" to "anonymous",
                            "actorName" to "Anonymous Whisper",
                            "actorUsername" to "anonymous",
                            "actorAvatarKey" to "anonymous",
                            "type" to NotificationType.ANONYMOUS_MESSAGE.name,
                            "message" to "New anonymous NGL note: \"${cleanText.take(90)}\"",
                            "targetId" to msgId,
                            "readStatus" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun replyAnonymousMessage(messageId: String, replyText: String): Result<Unit> {
        val path = "anonymous_messages/$messageId"
        return try {
            requireUserId()
            val cleanReply = replyText.trim().take(1500)
            require(cleanReply.isNotEmpty()) { "Reply cannot be empty." }
            db.collection("anonymous_messages").document(messageId).update(
                mapOf(
                    "repliedText" to cleanReply,
                    "repliedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBlockAnonymousMessage(msg: AnonymousMessage): Result<Unit> {
        val path = "anonymous_messages/${msg.id}"
        return try {
            requireUserId()
            db.collection("anonymous_messages").document(msg.id).update(
                mapOf(
                    "blocked" to !msg.blocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAnonymousMessageShared(messageId: String): Result<Unit> {
        val path = "anonymous_messages/$messageId"
        return try {
            requireUserId()
            db.collection("anonymous_messages").document(messageId).update(
                mapOf(
                    "isSharedAsPost" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revealConsentedSenderIdentity(msg: AnonymousMessage, viewerProfile: UserProfile): Result<Unit> {
        val path = "anonymous_messages/${msg.id}"
        return try {
            requireUserId()
            if (!viewerProfile.anonymousRevealUnlocked) {
                return Result.failure(IllegalStateException("Unlock Anonymous Identity Disclosure (₱49) first."))
            }
            if (!msg.senderConsentedReveal || msg.revealedSenderId.isBlank()) {
                return Result.failure(IllegalStateException("This message was sent strictly anonymously without sender disclosure consent."))
            }
            db.collection("anonymous_messages").document(msg.id).update(
                mapOf(
                    "identityRevealed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminModerateAnonymousMessage(
        messageId: String,
        moderationStatus: String,
        blocked: Boolean,
        safetyNote: String
    ): Result<Unit> {
        val path = "anonymous_messages/$messageId"
        return try {
            requireUserId()
            val normalizedStatus = when (moderationStatus) {
                "ACTIVE", "UNDER_REVIEW", "REMOVED" -> moderationStatus
                else -> "UNDER_REVIEW"
            }
            db.collection("anonymous_messages").document(messageId).update(
                mapOf(
                    "moderationStatus" to normalizedStatus,
                    "blocked" to blocked,
                    "adminSafetyNote" to safetyNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnonymousMessage(messageId: String): Result<Unit> {
        val path = "anonymous_messages/$messageId"
        return try {
            requireUserId()
            db.collection("anonymous_messages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNglSettings(
        prompt: String,
        allowAnonymousMessages: Boolean,
        blockedWords: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanWords = blockedWords.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().take(30)
            db.collection("users").document(uid).update(
                mapOf(
                    "nglPrompt" to prompt.trim().ifBlank { DEFAULT_NGL_PROMPT }.take(160),
                    "allowAnonymousMessages" to allowAnonymousMessages,
                    "nglBlockedWords" to cleanWords,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- VERIFICATION & PAYMENT QR MANAGEMENT ---

    fun observePaymentConfig(): Flow<PaymentConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payment_config").document("official")
                .snapshots()
                .map { snap ->
                    snap.toObject(PaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PaymentConfig()
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.GET, "payment_config/official", uid)
        )
    }

    suspend fun savePaymentConfig(
        gcashQrData: String,
        gcashAccountName: String,
        stapayQrData: String,
        stapayAccountName: String,
        instructions: String,
        blueBadgeRequireFounderUnlock: Boolean = true,
        autoUnlockRecognizedWriters: Boolean = false,
        minFollowersForBlueBadge: Long = 50L,
        minPoemsForBlueBadge: Long = 10L,
        blueBadgeLockReason: String = PaymentConfig().blueBadgeLockReason
    ): Result<Unit> {
        val path = "payment_config/official"
        return try {
            requireUserId()
            val cleanLockReason = blueBadgeLockReason.trim().ifBlank { PaymentConfig().blueBadgeLockReason }.take(400)
            db.collection("payment_config").document("official").set(
                mapOf(
                    "gcashQrData" to gcashQrData.take(295000),
                    "gcashAccountName" to gcashAccountName.trim().take(80),
                    "stapayQrData" to stapayQrData.take(295000),
                    "stapayAccountName" to stapayAccountName.trim().take(80),
                    "instructions" to instructions.trim().take(1000),
                    "feeAmountPhp" to VERIFICATION_FEE_PHP.toLong(),
                    "blueBadgeRequireFounderUnlock" to blueBadgeRequireFounderUnlock,
                    "autoUnlockRecognizedWriters" to autoUnlockRecognizedWriters,
                    "minFollowersForBlueBadge" to minFollowersForBlueBadge.coerceIn(0L, 100000L),
                    "minPoemsForBlueBadge" to minPoemsForBlueBadge.coerceIn(0L, 10000L),
                    "blueBadgeLockReason" to cleanLockReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyVerificationRequests(): Flow<List<VerificationRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("verification_requests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "verification_requests", uid)
        )
    }

    fun observeAllVerificationRequests(isAdmin: Boolean): Flow<List<VerificationRequest>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("verification_requests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<VerificationRequest> {
                                when (it.status) {
                                    VerificationStatus.PENDING.name -> 0
                                    VerificationStatus.REJECTED.name -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "verification_requests", uid)
        )
    }

    suspend fun submitVerificationRequest(
        user: UserProfile,
        featureType: VerificationFeatureType,
        paymentMethod: PaymentMethodType,
        transactionReference: String,
        proofImageData: String
    ): Result<Unit> {
        if (PAYMENTS_TEMPORARILY_LOCKED) {
            return Result.failure(IllegalStateException(PAYMENTS_LOCKED_MESSAGE))
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanRef = transactionReference.trim().take(80)
        if (cleanRef.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a valid transaction or receipt reference number."))
        }
        if (proofImageData.length < 20) {
            return Result.failure(IllegalArgumentException("Please upload a screenshot of your ₱49 payment proof."))
        }
        val docId = "${uid}_${featureType.name}".take(128)
        val path = "verification_requests/$docId"
        return try {
            if (featureType == VerificationFeatureType.BLUE_BADGE) {
                val freshUser = db.collection("users").document(uid).get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: user
                val freshConfig = runCatching {
                    db.collection("payment_config").document("official").get().await()
                        .toObject(PaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull() ?: PaymentConfig()
                if (!freshUser.isRecognizedForBlueBadge(freshConfig)) {
                    val reason = freshConfig.blueBadgeLockReason.ifBlank { PaymentConfig().blueBadgeLockReason }
                    return Result.failure(IllegalStateException(reason))
                }
            }
            val docRef = db.collection("verification_requests").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val existingStatus = existing.getString("status").orEmpty()
                if (existingStatus == VerificationStatus.PENDING.name) {
                    return Result.failure(IllegalStateException("You already have a pending submission awaiting Founder review."))
                }
                if (existingStatus == VerificationStatus.APPROVED.name) {
                    return Result.failure(IllegalStateException("${featureType.label} is already approved on your account."))
                }
                docRef.update(
                    mapOf(
                        "paymentMethod" to paymentMethod.name,
                        "transactionReference" to cleanRef,
                        "proofImageData" to proofImageData.take(285000),
                        "status" to VerificationStatus.PENDING.name,
                        "adminNote" to "",
                        "reviewedBy" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to user.username.ifBlank { "poet" }.take(40),
                        "displayName" to user.displayName.ifBlank { "Poet" }.take(80),
                        "featureType" to featureType.name,
                        "amountPhp" to VERIFICATION_FEE_PHP.toLong(),
                        "paymentMethod" to paymentMethod.name,
                        "transactionReference" to cleanRef,
                        "proofImageData" to proofImageData.take(285000),
                        "status" to VerificationStatus.PENDING.name,
                        "adminNote" to "",
                        "reviewedBy" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewVerificationRequest(
        req: VerificationRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "verification_requests/${req.id}"
        return try {
            val nextStatus = if (approve) VerificationStatus.APPROVED.name else VerificationStatus.REJECTED.name
            val cleanNote = adminNote.trim().take(400)
            db.collection("verification_requests").document(req.id).update(
                mapOf(
                    "status" to nextStatus,
                    "adminNote" to cleanNote,
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val feature = VerificationFeatureType.fromRaw(req.featureType)
            if (approve) {
                val targetUserRef = db.collection("users").document(req.userId)
                val targetSnap = targetUserRef.get().await()
                val currentTier = targetSnap.getString("verifiedBadgeTier") ?: "NONE"
                val userPatch = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (feature == VerificationFeatureType.BLUE_BADGE && currentTier != VerifiedBadgeTier.GOLD.name) {
                    userPatch["verifiedBadgeTier"] = VerifiedBadgeTier.BLUE.name
                } else if (feature == VerificationFeatureType.ANON_IDENTITY_REVEAL) {
                    userPatch["anonymousRevealUnlocked"] = true
                }
                if (userPatch.size > 1) {
                    targetUserRef.update(userPatch).await()
                }
            }

            val notifId = "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val statusMessage = if (approve) {
                "Founder approved your ₱49 ${feature.label}!"
            } else {
                val reasonSuffix = if (cleanNote.isNotBlank()) " Reason: $cleanNote" else ""
                "Your ₱49 ${feature.label} submission was declined.$reasonSuffix"
            }
            runCatching {
                db.collection("users").document(req.userId)
                    .collection("notifications").document(notifId)
                    .set(
                        mapOf(
                            "recipientId" to req.userId,
                            "actorId" to adminUid,
                            "actorName" to FOUNDER_NAME,
                            "actorUsername" to FOUNDER_USERNAME,
                            "actorAvatarKey" to "sampaguita_gold",
                            "type" to NotificationType.VERIFICATION.name,
                            "message" to statusMessage.take(300),
                            "targetId" to req.featureType.take(128),
                            "readStatus" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
