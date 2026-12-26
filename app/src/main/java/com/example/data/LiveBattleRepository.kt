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

class LiveBattleRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before entering Live Stage.")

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

    fun observeLiveRooms(): Flow<List<LiveRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("live_rooms")
                .whereIn("status", listOf(LiveRoomStatus.WAITING_OPPONENT.name, LiveRoomStatus.LIVE.name, LiveRoomStatus.ENDED.name))
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<LiveRoom> {
                                when (it.status) {
                                    LiveRoomStatus.LIVE.name -> 0
                                    LiveRoomStatus.WAITING_OPPONENT.name -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "live_rooms", uid)
        )
    }

    fun observeRoomMessages(roomId: String): Flow<List<LiveChatMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("live_rooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "live_rooms/$roomId/messages", uid)
        )
    }

    suspend fun createLiveRoom(
        host: UserProfile,
        title: String,
        category: String,
        roomType: LiveRoomType,
        initialVerse: String,
        roundDurationSec: Long
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val roomId = "live_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "live_rooms/$roomId"
        return try {
            require(title.trim().isNotEmpty()) { "Live room title is required." }
            val duration = roundDurationSec.coerceIn(30L, 600L)
            val nowMs = System.currentTimeMillis()
            val initialStatus = if (roomType == LiveRoomType.PK_BATTLE) {
                LiveRoomStatus.WAITING_OPPONENT.name
            } else {
                LiveRoomStatus.LIVE.name
            }
            val payload = mapOf(
                "title" to title.trim().take(140),
                "category" to category.take(60).ifBlank { "Filipino Poetry" },
                "roomType" to roomType.name,
                "status" to initialStatus,
                "hostId" to uid,
                "hostName" to host.displayName.ifBlank { "Poet" }.take(80),
                "hostUsername" to host.username.ifBlank { "poet" }.take(40),
                "hostAvatarKey" to host.avatarKey.ifBlank { "quill_navy" }.take(60),
                "hostVerse" to initialVerse.trim().take(4000),
                "hostScore" to 0L,
                "opponentId" to "",
                "opponentName" to "",
                "opponentUsername" to "",
                "opponentAvatarKey" to "crescent_lavender",
                "opponentVerse" to "",
                "opponentScore" to 0L,
                "roundDurationSec" to duration,
                "battleStartedAtMs" to if (initialStatus == LiveRoomStatus.LIVE.name) nowMs else 0L,
                "battleEndsAtMs" to if (initialStatus == LiveRoomStatus.LIVE.name) nowMs + duration * 1000L else 0L,
                "viewerCount" to 1L,
                "likesCount" to 0L,
                "winnerSide" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("live_rooms").document(roomId).set(payload).await()
            postSystemMessageInternal(
                roomId = roomId,
                sender = host,
                text = if (roomType == LiveRoomType.PK_BATTLE) {
                    "${host.displayName} opened a 1v1 Live Poetry PK Stage! Tap \"Join Battle\" to challenge."
                } else {
                    "${host.displayName} is now LIVE on the ANGELRYN Spoken-Word Stage."
                }
            )
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinBattleAsOpponent(
        room: LiveRoom,
        challenger: UserProfile,
        openingVerse: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (room.hostId == uid) return Result.failure(IllegalArgumentException("You are already hosting this stage."))
        val path = "live_rooms/${room.id}"
        return try {
            val roomRef = db.collection("live_rooms").document(room.id)
            val durationSec = room.roundDurationSec.coerceIn(30L, 600L)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Live battle room no longer exists.")
                }
                val currentStatus = snap.getString("status").orEmpty()
                val currentOpponentId = snap.getString("opponentId").orEmpty()
                val hostId = snap.getString("hostId").orEmpty()
                if (hostId == uid) {
                    throw IllegalArgumentException("You are already hosting this stage.")
                }
                if (currentStatus != LiveRoomStatus.WAITING_OPPONENT.name || currentOpponentId.isNotBlank()) {
                    throw IllegalStateException("Another poet just accepted this PK challenge.")
                }
                val nowMs = System.currentTimeMillis()
                val endsAtMs = nowMs + durationSec * 1000L
                tx.update(
                    roomRef,
                    mapOf(
                        "opponentId" to uid,
                        "opponentName" to challenger.displayName.ifBlank { "Challenger" }.take(80),
                        "opponentUsername" to challenger.username.ifBlank { "poet" }.take(40),
                        "opponentAvatarKey" to challenger.avatarKey.ifBlank { "crescent_lavender" }.take(60),
                        "opponentVerse" to openingVerse.trim().take(4000),
                        "status" to LiveRoomStatus.LIVE.name,
                        "battleStartedAtMs" to nowMs,
                        "battleEndsAtMs" to endsAtMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            postSystemMessageInternal(
                roomId = room.id,
                sender = challenger,
                text = "⚔️ ${challenger.displayName} entered the stage! ${durationSec.formatMmSs()} PK Poetry Battle started!"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveVerse(room: LiveRoom, verse: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "live_rooms/${room.id}"
        return try {
            val fieldName = when (uid) {
                room.hostId -> "hostVerse"
                room.opponentId -> "opponentVerse"
                else -> return Result.failure(IllegalStateException("Only stage poets can update verses."))
            }
            db.collection("live_rooms").document(room.id).update(
                mapOf(
                    fieldName to verse.trim().take(4000),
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

    suspend fun sendBoostOrGift(
        room: LiveRoom,
        sender: UserProfile,
        targetSide: String,
        gift: LiveGiftType
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "live_rooms/${room.id}"
        return try {
            val scoreField = if (targetSide == "OPPONENT" && room.opponentId.isNotBlank()) "opponentScore" else "hostScore"
            val targetName = if (scoreField == "opponentScore") room.opponentName.ifBlank { "Challenger B" } else room.hostName.ifBlank { "Host" }
            db.collection("live_rooms").document(room.id).update(
                mapOf(
                    scoreField to FieldValue.increment(gift.points.coerceIn(1L, 100L)),
                    "likesCount" to FieldValue.increment(if (gift == LiveGiftType.TAP_BOOST) 1L else 3L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (gift != LiveGiftType.TAP_BOOST) {
                val msgId = "lm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                db.collection("live_rooms").document(room.id)
                    .collection("messages").document(msgId)
                    .set(
                        mapOf(
                            "roomId" to room.id,
                            "senderId" to uid,
                            "senderName" to sender.displayName.ifBlank { "Viewer" }.take(80),
                            "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                            "messageType" to "GIFT",
                            "targetSide" to if (scoreField == "opponentScore") "OPPONENT" else "HOST",
                            "text" to "${gift.emoji} sent ${gift.label} (+${gift.points} pts) to $targetName!",
                            "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun finalizeBattleRound(room: LiveRoom): Result<Unit> {
        val path = "live_rooms/${room.id}"
        return try {
            requireUserId()
            val roomRef = db.collection("live_rooms").document(room.id)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) return@runTransaction
                val currentStatus = snap.getString("status").orEmpty()
                val currentWinner = snap.getString("winnerSide").orEmpty()
                if (currentStatus == LiveRoomStatus.ENDED.name && currentWinner.isNotBlank()) {
                    return@runTransaction
                }
                if (currentStatus !in listOf(LiveRoomStatus.WAITING_OPPONENT.name, LiveRoomStatus.LIVE.name)) {
                    return@runTransaction
                }
                val liveRoomType = snap.getString("roomType").orEmpty()
                val hostScore = snap.getLong("hostScore") ?: 0L
                val oppScore = snap.getLong("opponentScore") ?: 0L
                val winner = when {
                    liveRoomType == LiveRoomType.SOLO.name -> "HOST"
                    hostScore > oppScore -> "HOST"
                    oppScore > hostScore -> "OPPONENT"
                    else -> "DRAW"
                }
                tx.update(
                    roomRef,
                    mapOf(
                        "status" to LiveRoomStatus.ENDED.name,
                        "winnerSide" to winner,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startRematch(room: LiveRoom, host: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (room.hostId != uid) return Result.failure(IllegalStateException("Only the host can start a rematch."))
        val path = "live_rooms/${room.id}"
        return try {
            val duration = room.roundDurationSec.coerceIn(30L, 600L)
            val nowMs = System.currentTimeMillis()
            val nextStatus = if (room.roomType == LiveRoomType.PK_BATTLE.name && room.opponentId.isBlank()) {
                LiveRoomStatus.WAITING_OPPONENT.name
            } else {
                LiveRoomStatus.LIVE.name
            }
            db.collection("live_rooms").document(room.id).update(
                mapOf(
                    "status" to nextStatus,
                    "hostScore" to 0L,
                    "opponentScore" to 0L,
                    "winnerSide" to "",
                    "battleStartedAtMs" to if (nextStatus == LiveRoomStatus.LIVE.name) nowMs else 0L,
                    "battleEndsAtMs" to if (nextStatus == LiveRoomStatus.LIVE.name) nowMs + duration * 1000L else 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            postSystemMessageInternal(
                roomId = room.id,
                sender = host,
                text = "🔥 New PK round started! Scores reset to 0."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun endLiveRoom(room: LiveRoom): Result<Unit> {
        val path = "live_rooms/${room.id}"
        return try {
            requireUserId()
            val winner = when {
                room.winnerSide.isNotBlank() -> room.winnerSide
                room.roomType == LiveRoomType.SOLO.name -> "HOST"
                room.hostScore > room.opponentScore -> "HOST"
                room.opponentScore > room.hostScore -> "OPPONENT"
                else -> "DRAW"
            }
            db.collection("live_rooms").document(room.id).update(
                mapOf(
                    "status" to LiveRoomStatus.ENDED.name,
                    "winnerSide" to winner,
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

    suspend fun sendLiveChat(roomId: String, sender: UserProfile, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = text.trim()
        if (clean.isEmpty()) return Result.success(Unit)
        val msgId = "lm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "live_rooms/$roomId/messages/$msgId"
        return try {
            db.collection("live_rooms").document(roomId)
                .collection("messages").document(msgId)
                .set(
                    mapOf(
                        "roomId" to roomId,
                        "senderId" to uid,
                        "senderName" to sender.displayName.ifBlank { "Poet" }.take(80),
                        "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                        "messageType" to "CHAT",
                        "targetSide" to "",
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

    suspend fun adjustViewerCount(room: LiveRoom, delta: Long): Result<Unit> {
        if (room.status == LiveRoomStatus.ENDED.name) return Result.success(Unit)
        val safeDelta = delta.coerceIn(-1L, 1L)
        if (safeDelta == 0L) return Result.success(Unit)
        return try {
            requireUserId()
            val roomRef = db.collection("live_rooms").document(room.id)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                if (!snap.exists()) return@runTransaction
                if (snap.getString("status") == LiveRoomStatus.ENDED.name) return@runTransaction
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
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun postSystemMessageInternal(roomId: String, sender: UserProfile, text: String) {
        runCatching {
            val msgId = "lm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("live_rooms").document(roomId)
                .collection("messages").document(msgId)
                .set(
                    mapOf(
                        "roomId" to roomId,
                        "senderId" to sender.userId.ifBlank { auth.currentUser?.uid.orEmpty() },
                        "senderName" to sender.displayName.ifBlank { "Stage" }.take(80),
                        "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                        "messageType" to "SYSTEM",
                        "targetSide" to "",
                        "text" to text.take(500),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }
}
