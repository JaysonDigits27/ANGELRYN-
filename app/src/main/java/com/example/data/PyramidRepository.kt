package com.example.data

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

class PyramidRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to enter the Voice Pyramid.")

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

    fun observePyramidRooms(): Flow<List<PyramidRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("pyramid_rooms")
                .whereIn("status", listOf(PyramidStatus.LIVE.name, PyramidStatus.ENDED.name))
                .snapshots()
                .map { snap ->
                    snap.toObjects(PyramidRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .distinctBy { it.id }
                        .sortedWith(
                            compareBy<PyramidRoom> { if (it.status == PyramidStatus.LIVE.name) 0 else 1 }
                                .thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "pyramid_rooms", uid)
        )
    }

    fun observePyramidSeats(roomId: String): Flow<List<PyramidSeat>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("pyramid_rooms").document(roomId).collection("seats")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PyramidSeat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .distinctBy { it.seatNumber }
                        .sortedBy { it.seatNumber }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "pyramid_rooms/$roomId/seats", uid)
        )
    }

    fun observePyramidMessages(roomId: String): Flow<List<PyramidChatMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("pyramid_rooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PyramidChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .distinctBy { it.id }
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "pyramid_rooms/$roomId/messages", uid)
        )
    }

    suspend fun createPyramidRoom(
        host: UserProfile,
        title: String,
        category: String,
        roundDurationSec: Long
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val roomId = "pyr_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "pyramid_rooms/$roomId"
        return try {
            val cleanTitle = title.trim().ifBlank { "Tatsulok Voice Arena" }.take(140)
            val duration = if (roundDurationSec <= 0L) 0L else roundDurationSec.coerceIn(60L, 18000L)
            val nowMs = System.currentTimeMillis()
            val roomPayload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "category" to category.ifBlank { "Voice Battle" }.take(60),
                "hostId" to uid,
                "hostName" to host.displayName.ifBlank { "Host" }.take(80),
                "hostUsername" to host.username.ifBlank { "host" }.take(40),
                "hostAvatarKey" to host.avatarKey.ifBlank { "quill_navy" }.take(60),
                "status" to PyramidStatus.LIVE.name,
                "roundNumber" to 1L,
                "roundDurationSec" to duration,
                "roundEndsAtMs" to if (duration > 0L) (nowMs + duration * 1000L) else 0L,
                "winnerUserId" to "",
                "winnerName" to "",
                "viewerCount" to 1L,
                "likesCount" to 0L,
                "hostActive" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            host.avatarData?.takeIf { it.isNotBlank() }?.let { roomPayload["hostAvatarData"] = it.take(195000) }
            db.collection("pyramid_rooms").document(roomId).set(roomPayload).await()

            // Host takes Apex Seat #1 by default
            val seatPayload = mutableMapOf<String, Any>(
                "roomId" to roomId,
                "seatNumber" to 1L,
                "userId" to uid,
                "displayName" to host.displayName.ifBlank { "Host" }.take(80),
                "username" to host.username.ifBlank { "host" }.take(40),
                "avatarKey" to host.avatarKey.ifBlank { "quill_navy" }.take(60),
                "score" to 0L,
                "muted" to false,
                "speaking" to false,
                "joinedAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            host.avatarData?.takeIf { it.isNotBlank() }?.let { seatPayload["avatarData"] = it.take(195000) }
            db.collection("pyramid_rooms").document(roomId).collection("seats").document("seat_1").set(seatPayload).await()

            postMessageInternal(
                roomId = roomId,
                sender = host,
                type = "SYSTEM",
                targetSeat = 1L,
                text = "🔺 ${host.displayName} opened a 12-Seat Voice Pyramid! Tap any open seat to join the competition."
            )
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun takeSeat(
        roomId: String,
        seatNumber: Int,
        user: UserProfile,
        previousSeatNumber: Int? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (seatNumber !in 1..PYRAMID_SEAT_COUNT) {
            return Result.failure(IllegalArgumentException("Seat must be between 1 and $PYRAMID_SEAT_COUNT."))
        }
        val seatRef = db.collection("pyramid_rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            val nowMs = System.currentTimeMillis()
            val payload = mutableMapOf<String, Any>(
                "roomId" to roomId,
                "seatNumber" to seatNumber.toLong(),
                "userId" to uid,
                "displayName" to user.displayName.ifBlank { "Contestant" }.take(80),
                "username" to user.username.ifBlank { "poet" }.take(40),
                "avatarKey" to user.avatarKey.ifBlank { "quill_navy" }.take(60),
                "score" to 0L,
                "muted" to false,
                "speaking" to false,
                "joinedAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user.avatarData?.takeIf { it.isNotBlank() }?.let { payload["avatarData"] = it.take(195000) }
            db.runTransaction { tx ->
                val snap = tx.get(seatRef)
                val occupantId = snap.getString("userId").orEmpty()
                if (snap.exists() && occupantId.isNotBlank() && occupantId != uid) {
                    throw IllegalStateException("Seat #$seatNumber is already occupied.")
                }
                tx.set(seatRef, payload)
            }.await()
            if (previousSeatNumber != null && previousSeatNumber != seatNumber && previousSeatNumber in 1..PYRAMID_SEAT_COUNT) {
                runCatching {
                    db.collection("pyramid_rooms").document(roomId)
                        .collection("seats").document("seat_$previousSeatNumber").delete().await()
                }
            }
            postMessageInternal(
                roomId = roomId,
                sender = user,
                type = "SYSTEM",
                targetSeat = seatNumber.toLong(),
                text = "🎤 ${user.displayName} took Seat #$seatNumber (${pyramidTierLabel(seatNumber)})!"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun leaveSeat(roomId: String, seatNumber: Int): Result<Unit> {
        val seatRef = db.collection("pyramid_rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            requireUserId()
            seatRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateSeatMicState(
        roomId: String,
        seatNumber: Int,
        muted: Boolean,
        speaking: Boolean
    ): Result<Unit> {
        val seatRef = db.collection("pyramid_rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            requireUserId()
            seatRef.update(
                mapOf(
                    "muted" to muted,
                    "speaking" to (speaking && !muted),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishVoiceClip(
        roomId: String,
        seatNumber: Int,
        speaker: UserProfile,
        audioBase64: String,
        durationSec: Long
    ): Result<Unit> {
        val seatRef = db.collection("pyramid_rooms").document(roomId).collection("seats").document("seat_$seatNumber")
        return try {
            requireUserId()
            require(audioBase64.isNotBlank() && audioBase64.length <= 255_000) {
                "Voice clip is too large. Keep it under 30 seconds."
            }
            val safeDur = durationSec.coerceIn(1L, 45L)
            seatRef.update(
                mapOf(
                    "latestAudioData" to audioBase64,
                    "latestAudioSec" to safeDur,
                    "latestAudioAtMs" to System.currentTimeMillis(),
                    "speaking" to true,
                    "muted" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            postMessageInternal(
                roomId = roomId,
                sender = speaker,
                type = "VOICE",
                targetSeat = seatNumber.toLong(),
                text = "🎙️ ${speaker.displayName} (Seat #$seatNumber) dropped a ${safeDur}s live voice performance! Tap their seat to listen."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun cheerSeat(
        room: PyramidRoom,
        seat: PyramidSeat,
        sender: UserProfile,
        gift: PyramidCheerGift
    ): Result<Unit> {
        val seatRef = db.collection("pyramid_rooms").document(room.id).collection("seats").document("seat_${seat.seatNumber}")
        val roomRef = db.collection("pyramid_rooms").document(room.id)
        return try {
            requireUserId()
            seatRef.update(
                mapOf(
                    "score" to FieldValue.increment(gift.points),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            roomRef.update(
                mapOf(
                    "likesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            postMessageInternal(
                roomId = room.id,
                sender = sender,
                type = "CHEER",
                targetSeat = seat.seatNumber,
                text = "${gift.emoji} ${sender.displayName} sent ${gift.label} (+${gift.points} pts) to ${seat.displayName} (Seat #${seat.seatNumber})!"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, seatRef.path)
            Result.failure(e)
        }
    }

    suspend fun finishRound(
        room: PyramidRoom,
        seats: List<PyramidSeat>,
        actor: UserProfile
    ): Result<Unit> {
        val roomRef = db.collection("pyramid_rooms").document(room.id)
        return try {
            requireUserId()
            val winner = computePyramidWinner(seats)
            roomRef.update(
                mapOf(
                    "status" to PyramidStatus.ENDED.name,
                    "winnerUserId" to (winner?.userId ?: ""),
                    "winnerName" to (winner?.displayName ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val winText = if (winner != null) {
                "🏆 Round ${room.roundNumber} Champion: ${winner.displayName} (Seat #${winner.seatNumber}) with ${winner.score} pts!"
            } else {
                "🏁 Round ${room.roundNumber} has ended."
            }
            postMessageInternal(room.id, actor, "SYSTEM", winner?.seatNumber ?: 0L, winText)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun startNextRound(
        room: PyramidRoom,
        seats: List<PyramidSeat>,
        actor: UserProfile
    ): Result<Unit> {
        val roomRef = db.collection("pyramid_rooms").document(room.id)
        return try {
            requireUserId()
            val nowMs = System.currentTimeMillis()
            val nextRound = room.roundNumber + 1L
            val safeDuration = if (room.roundDurationSec <= 0L) 0L else room.roundDurationSec.coerceIn(60L, 18000L)
            val endsAt = if (safeDuration > 0L) nowMs + safeDuration * 1000L else 0L
            roomRef.update(
                mapOf(
                    "status" to PyramidStatus.LIVE.name,
                    "hostActive" to true,
                    "roundNumber" to nextRound,
                    "roundEndsAtMs" to endsAt,
                    "winnerUserId" to "",
                    "winnerName" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val batch = db.batch()
            seats.forEach { seat ->
                val sRef = roomRef.collection("seats").document("seat_${seat.seatNumber}")
                batch.update(sRef, mapOf("score" to 0L, "updatedAt" to FieldValue.serverTimestamp()))
            }
            if (seats.isNotEmpty()) batch.commit().await()
            postMessageInternal(
                room.id,
                actor,
                "SYSTEM",
                0L,
                "🔥 Round $nextRound started! All scores reset — go live and claim the Apex Crown!"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun setHostActive(roomId: String, active: Boolean): Result<Unit> {
        val roomRef = db.collection("pyramid_rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "hostActive" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun endPyramidRoom(roomId: String, host: UserProfile): Result<Unit> {
        val roomRef = db.collection("pyramid_rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "status" to PyramidStatus.ENDED.name,
                    "hostActive" to false,
                    "roundEndsAtMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                postMessageInternal(
                    roomId,
                    host,
                    "SYSTEM",
                    0L,
                    "🛑 ${host.displayName} ended the Tatsulok live stream."
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePyramidRoom(roomId: String): Result<Unit> {
        val roomRef = db.collection("pyramid_rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun adjustViewerCount(roomId: String, delta: Long): Result<Unit> {
        val safeDelta = delta.coerceIn(-1L, 1L)
        if (safeDelta == 0L) return Result.success(Unit)
        return try {
            requireUserId()
            val roomRef = db.collection("pyramid_rooms").document(roomId)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) return@runTransaction
                val cur = snap.getLong("viewerCount") ?: 0L
                val next = (cur + safeDelta).coerceAtLeast(0L)
                if (next != cur) {
                    tx.update(
                        roomRef,
                        mapOf(
                            "viewerCount" to next,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun sendChatMessage(
        roomId: String,
        sender: UserProfile,
        text: String
    ): Result<Unit> = postMessageInternal(roomId, sender, "CHAT", 0L, text)

    fun observeJoinRequests(roomId: String): Flow<List<PyramidJoinRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("pyramid_rooms").document(roomId).collection("join_requests")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PyramidJoinRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .distinctBy { it.userId }
                        .sortedByDescending { it.updatedAt?.seconds ?: Long.MAX_VALUE }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "pyramid_rooms/$roomId/join_requests", uid)
        )
    }

    suspend fun submitJoinRequest(
        roomId: String,
        user: UserProfile,
        preferredSeatNumber: Long = 0L
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("pyramid_rooms").document(roomId).collection("join_requests").document(uid)
        return try {
            val payload = mutableMapOf<String, Any>(
                "roomId" to roomId,
                "userId" to uid,
                "displayName" to user.displayName.ifBlank { "Challenger" }.take(80),
                "username" to user.username.ifBlank { "poet" }.take(40),
                "avatarKey" to user.avatarKey.ifBlank { "quill_navy" }.take(60),
                "preferredSeatNumber" to preferredSeatNumber.coerceIn(0L, PYRAMID_SEAT_COUNT.toLong()),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user.avatarData?.takeIf { it.isNotBlank() }?.let { payload["avatarData"] = it.take(195000) }
            ref.set(payload).await()
            postMessageInternal(
                roomId = roomId,
                sender = user,
                type = "SYSTEM",
                targetSeat = preferredSeatNumber,
                text = "✋ ${user.displayName} requested to enter the Tatsulok Voice Pyramid!"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun respondJoinRequest(
        roomId: String,
        request: PyramidJoinRequest,
        host: UserProfile,
        approved: Boolean,
        seats: List<PyramidSeat>
    ): Result<Unit> {
        val ref = db.collection("pyramid_rooms").document(roomId)
            .collection("join_requests").document(request.userId)
        return try {
            requireUserId()
            val newStatus = if (approved) "APPROVED" else "DECLINED"
            ref.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (approved) {
                val occupied = seats.map { it.seatNumber.toInt() }.toSet()
                val preferred = request.preferredSeatNumber.toInt()
                val seatNo = if (preferred in 1..PYRAMID_SEAT_COUNT && preferred !in occupied) {
                    preferred
                } else {
                    (2..PYRAMID_SEAT_COUNT).firstOrNull { it !in occupied }
                }
                val noteText = if (seatNo != null) {
                    "👑 ${host.displayName} approved ${request.displayName} to enter Seat #$seatNo!"
                } else {
                    "👑 ${host.displayName} approved ${request.displayName} — tap any open seat to join!"
                }
                postMessageInternal(roomId, host, "SYSTEM", seatNo?.toLong() ?: 0L, noteText)
                runCatching {
                    val notifId = "pyr_app_${java.util.UUID.randomUUID().toString().replace("-", "").take(14)}"
                    db.collection("users").document(request.userId).collection("notifications").document(notifId).set(
                        mapOf(
                            "recipientId" to request.userId,
                            "actorId" to host.userId,
                            "actorName" to host.displayName.ifBlank { "Host" }.take(80),
                            "actorUsername" to host.username.take(40),
                            "actorAvatarKey" to host.avatarKey.ifBlank { "quill_navy" }.take(60),
                            "type" to NotificationType.EVENT.name,
                            "message" to "👑 You were approved to enter the Tatsulok Voice Pyramid! Tap to take the mic.",
                            "targetId" to roomId,
                            "secondaryTargetId" to "PYRAMID",
                            "readStatus" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun inviteFriendToPyramid(
        room: PyramidRoom,
        sender: UserProfile,
        friendId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val notifId = "pyr_inv_${java.util.UUID.randomUUID().toString().replace("-", "").take(14)}"
        return try {
            db.collection("users").document(friendId).collection("notifications").document(notifId).set(
                mapOf(
                    "recipientId" to friendId,
                    "actorId" to uid,
                    "actorName" to sender.displayName.ifBlank { "A friend" }.take(80),
                    "actorUsername" to sender.username.take(40),
                    "actorAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                    "type" to NotificationType.EVENT.name,
                    "message" to "🔺 ${sender.displayName} invited you to the live Voice Pyramid: \"${room.title}\"!",
                    "targetId" to room.id,
                    "secondaryTargetId" to "PYRAMID",
                    "readStatus" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            postMessageInternal(
                roomId = room.id,
                sender = sender,
                type = "SYSTEM",
                targetSeat = 0L,
                text = "📩 ${sender.displayName} sent a live voice invite!"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$friendId/notifications/$notifId")
            Result.failure(e)
        }
    }

    private suspend fun postMessageInternal(
        roomId: String,
        sender: UserProfile,
        type: String,
        targetSeat: Long,
        text: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = text.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val msgId = "pm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "pyramid_rooms/$roomId/messages/$msgId"
        return try {
            db.collection("pyramid_rooms").document(roomId)
                .collection("messages").document(msgId)
                .set(
                    mapOf(
                        "roomId" to roomId,
                        "senderId" to uid,
                        "senderName" to sender.displayName.ifBlank { "Listener" }.take(80),
                        "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                        "messageType" to type,
                        "targetSeatNumber" to targetSeat.coerceIn(0L, PYRAMID_SEAT_COUNT.toLong()),
                        "text" to clean.take(500),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
