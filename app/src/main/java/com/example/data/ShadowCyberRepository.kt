package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ShadowCyberRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val eventsCol get() = db.collection("cyber_security_events")
    private val blackBoxCol get() = db.collection("cyber_black_box")
    private val historyCol get() = db.collection("cyber_command_history")

    fun observeSecurityEvents(): Flow<List<CyberSecurityEvent>> = callbackFlow {
        val listener = eventsCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "cyber_security_events")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        CyberSecurityEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeBlackBox(): Flow<List<CyberBlackBoxEntry>> = callbackFlow {
        val listener = blackBoxCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "cyber_black_box")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        CyberBlackBoxEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeCommandHistory(): Flow<List<CyberCommandLogEntry>> = callbackFlow {
        val listener = historyCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "cyber_command_history")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        CyberCommandLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun recordCommandAction(
        action: String,
        target: String,
        result: String,
        simulated: Boolean = false
    ): Result<Unit> {
        val email = auth.currentUser?.email.orEmpty().take(120)
        val payload = mapOf(
            "action" to action.trim().take(100),
            "target" to target.trim().take(120),
            "result" to result.trim().take(160),
            "actorEmail" to email,
            "simulated" to simulated,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            historyCol.add(payload).await()
            val bbPayload = mapOf(
                "eventType" to if (simulated) "SIMULATION" else "FOUNDER_ACTION",
                "service" to "SECURITY_COMMAND",
                "severity" to CyberRiskLevel.LOW.name,
                "summary" to "${if (simulated) "[TEST MODE] " else ""}$action → $target ($result)".take(280),
                "dateKey" to todayCyberDateKey(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            runCatching { blackBoxCol.add(bbPayload).await() }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "cyber_command_history")
            Result.failure(e)
        }
    }

    suspend fun logSecurityEvent(
        title: String,
        eventType: String,
        service: String,
        riskLevel: CyberRiskLevel,
        reason: String,
        targetUserRef: String = "",
        simulated: Boolean = false
    ): Result<Unit> {
        val payload = mapOf(
            "title" to title.trim().take(120),
            "eventType" to eventType.trim().take(40),
            "service" to service.trim().take(40),
            "riskLevel" to riskLevel.name,
            "reason" to reason.trim().take(360),
            "targetUserRef" to targetUserRef.trim().take(128),
            "status" to "OPEN",
            "dismissNote" to "",
            "simulated" to simulated,
            "reviewedBy" to "",
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            eventsCol.add(payload).await()
            val bbPayload = mapOf(
                "eventType" to eventType.trim().take(40),
                "service" to service.trim().take(40),
                "severity" to riskLevel.name,
                "summary" to "${if (simulated) "[TEST MODE] " else ""}$title — $reason".take(280),
                "dateKey" to todayCyberDateKey(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            runCatching { blackBoxCol.add(bbPayload).await() }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "cyber_security_events")
            Result.failure(e)
        }
    }

    suspend fun reviewSecurityEvent(
        eventId: String,
        newStatus: String,
        note: String
    ): Result<Unit> {
        val email = auth.currentUser?.email.orEmpty().take(120)
        val safeStatus = if (newStatus == "DISMISSED") "DISMISSED" else "REVIEWED"
        return try {
            eventsCol.document(eventId).update(
                mapOf(
                    "status" to safeStatus,
                    "dismissNote" to note.trim().take(240),
                    "reviewedBy" to email,
                    "reviewedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordCommandAction(
                action = "Event $safeStatus",
                target = eventId,
                result = note.ifBlank { "Reviewed by Founder" },
                simulated = false
            )
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "cyber_security_events/$eventId")
            Result.failure(e)
        }
    }

    suspend fun runLiveDiagnostic(
        users: List<UserProfile>,
        posts: List<Post>,
        books: List<Book>,
        angelAiErrors: List<AngelAiErrorLog>
    ): CyberDiagnosticReport {
        val nowMs = System.currentTimeMillis()
        val lines = mutableListOf<String>()
        lines.add("[${todayCyberDateKey(nowMs)}] SHADOW CYBER DIAGNOSTIC LAB v1.0")
        lines.add("> Zero-Impact passive read-only scan initiated...")

        // 1. Live Firebase Auth check
        val currentUser = auth.currentUser
        val authVerified = currentUser?.isEmailVerified == true
        val recentAuth = isRecentAuthValid(currentUser?.metadata?.lastSignInTimestamp, nowMs)
        val authStatus = when {
            currentUser == null -> CyberServiceStatus.OFFLINE
            !authVerified -> CyberServiceStatus.WARNING
            else -> CyberServiceStatus.ONLINE
        }
        lines.add("> AUTH: ${authStatus.label} (verified=$authVerified, recentAuth=$recentAuth)")

        // 2. Live Firestore DB ping latency
        val pingStart = System.nanoTime()
        var dbStatus = CyberServiceStatus.ONLINE
        var dbDetail = "Named Firestore database responded cleanly."
        var dbFix = "No action needed."
        val pingOk = runCatching {
            db.collection("angel_ai_config").document("official").get().await()
            true
        }.getOrElse { err ->
            dbStatus = CyberServiceStatus.WARNING
            dbDetail = "Ping check returned: ${err.localizedMessage ?: "restricted/offline"}"
            dbFix = "Check network connectivity and verify Firestore rules deployment."
            false
        }
        val pingMs = ((System.nanoTime() - pingStart) / 1_000_000L).coerceAtLeast(1L)
        if (pingOk && pingMs > 1800L) {
            dbStatus = CyberServiceStatus.WARNING
            dbDetail = "High Firestore latency (${pingMs}ms)."
            dbFix = "Monitor query sizes and confirm regional database proximity."
        } else if (pingOk) {
            dbDetail = "Connected • ${pingMs}ms read ping."
        }
        lines.add("> FIRESTORE: ${dbStatus.label} (${pingMs}ms)")

        // 3. Media Storage consumption estimate (Firestore inline Base64)
        val mediaKb = estimateBase64MediaBytes(posts, users, books) / 1024L
        val storageStatus = when {
            mediaKb > 50_000L -> CyberServiceStatus.WARNING
            else -> CyberServiceStatus.ONLINE
        }
        val storageFix = if (storageStatus == CyberServiceStatus.WARNING) {
            "Plan migration of large photos to Firebase Storage buckets to keep Firestore documents lean."
        } else {
            "Inline Base64 media footprint is within healthy bounds."
        }
        lines.add("> STORAGE_ESTIMATE: ${storageStatus.label} (~${mediaKb} KB across ${posts.size} posts)")

        // 4. Cloud Functions / Backend Rules posture
        val functionsStatus = CyberServiceStatus.WARNING
        lines.add("> CLOUD_FUNCTIONS: WARNING (client-side rules active; no /functions server deployed in this Android build)")

        // 5. AI Logic / Error Telemetry check
        val recentAiErrors = angelAiErrors.size
        val aiStatus = if (recentAiErrors >= 5) CyberServiceStatus.WARNING else CyberServiceStatus.ONLINE
        lines.add("> AI_TELEMETRY: ${aiStatus.label} ($recentAiErrors logged error(s))")
        lines.add("> SCAN_COMPLETE: Zero user records modified.")

        val checks = listOf(
            CyberDiagnosticCheck(
                name = "Firebase Authentication",
                status = authStatus,
                detail = if (authVerified) "Verified Founder session active (recent re-auth: ${if (recentAuth) "YES" else "expired >5m"})" else "Founder email verification required.",
                recommendedFix = if (recentAuth) "No action needed." else "Sign out and sign back in with Google before sensitive actions."
            ),
            CyberDiagnosticCheck(
                name = "Firestore Database",
                status = dbStatus,
                detail = dbDetail,
                recommendedFix = dbFix
            ),
            CyberDiagnosticCheck(
                name = "Media & Storage Layer",
                status = storageStatus,
                detail = "Estimated inline media payload: ~${mediaKb} KB across posts, books, and avatars.",
                recommendedFix = storageFix
            ),
            CyberDiagnosticCheck(
                name = "Cloud Functions / Server Hooks",
                status = functionsStatus,
                detail = "Enforcement currently runs via Firestore Security Rules; dedicated Cloud Functions are not attached to this Android project.",
                recommendedFix = "Deploy optional Cloud Functions if server-side rate limiting, IP anomalies, or custom claims are needed."
            ),
            CyberDiagnosticCheck(
                name = "ANGEL AI Telemetry",
                status = aiStatus,
                detail = "$recentAiErrors sanitized error log(s) observed.",
                recommendedFix = if (recentAiErrors >= 5) "Inspect App Check / quota telemetry in the ANGEL AI tab." else "Error rate looks normal."
            )
        )

        return CyberDiagnosticReport(
            executedAtMs = nowMs,
            firestorePingMs = pingMs,
            estimatedMediaKb = mediaKb,
            checks = checks,
            terminalLines = lines
        )
    }
}
