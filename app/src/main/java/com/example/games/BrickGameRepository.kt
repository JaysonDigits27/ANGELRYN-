package com.example.games

import com.example.data.NotificationType
import com.example.data.OperationType
import com.example.data.UserProfile
import com.example.data.handleFirestoreError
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

class BrickGameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to play 1v1 Brick Game matches.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fs == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(fs ?: (error as Exception), op, path)
            }
            throw error
        }

    fun observeMatches(): Flow<List<BrickMatchRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("brick_matches")
                .whereIn("status", listOf("WAITING", "DECLINED", "PLAYING", "FINISHED"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(BrickMatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .distinctBy { it.id }
                        .sortedWith(
                            compareBy<BrickMatchRoom> {
                                when {
                                    it.status == "WAITING" && it.invitedFriendId == uid -> 0
                                    it.status == "PLAYING" && (it.hostId == uid || it.guestId == uid) -> 1
                                    it.status == "WAITING" && it.hostId == uid -> 2
                                    it.status == "PLAYING" -> 3
                                    it.status == "WAITING" -> 4
                                    it.status == "DECLINED" -> 5
                                    else -> 6
                                }
                            }.thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "brick_matches", uid)
        )
    }

    suspend fun createMatch(
        host: UserProfile,
        gameType: BrickGameType,
        invitedFriend: UserProfile? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val matchId = "bm_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val code = UUID.randomUUID().toString().replace("-", "").take(5).uppercase()
        return try {
            db.collection("brick_matches").document(matchId).set(
                mapOf(
                    "gameType" to gameType.name,
                    "status" to "WAITING",
                    "invitedFriendId" to (invitedFriend?.userId ?: "").take(128),
                    "invitedFriendName" to (invitedFriend?.displayName ?: "").take(80),
                    "hostId" to uid,
                    "hostName" to host.displayName.ifBlank { "Player 1" }.take(80),
                    "hostAvatarKey" to host.avatarKey.ifBlank { "quill_navy" }.take(60),
                    "hostScore" to 0L,
                    "hostAlive" to true,
                    "hostGrid" to "",
                    "hostLevel" to 1L,
                    "hostMuted" to false,
                    "guestId" to "",
                    "guestName" to "",
                    "guestAvatarKey" to "quill_navy",
                    "guestScore" to 0L,
                    "guestAlive" to true,
                    "guestGrid" to "",
                    "guestLevel" to 1L,
                    "guestMuted" to false,
                    "winnerId" to "",
                    "inviteCode" to code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (invitedFriend != null) {
                inviteFriendToMatch(host, invitedFriend.userId, matchId, gameType)
            }
            Result.success(matchId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "brick_matches/$matchId")
            Result.failure(e)
        }
    }

    suspend fun joinMatch(matchId: String, guest: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("brick_matches").document(matchId)
        return try {
            ref.update(
                mapOf(
                    "status" to "PLAYING",
                    "guestId" to uid,
                    "guestName" to guest.displayName.ifBlank { "Player 2" }.take(80),
                    "guestAvatarKey" to guest.avatarKey.ifBlank { "quill_navy" }.take(60),
                    "guestMuted" to false,
                    "guestGrid" to "",
                    "guestLevel" to 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun declineMatch(matchId: String, guest: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("brick_matches").document(matchId)
        return try {
            ref.update(
                mapOf(
                    "status" to "DECLINED",
                    "guestId" to uid,
                    "guestName" to guest.displayName.ifBlank { "Player" }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun cancelMatch(matchId: String): Result<Unit> {
        val ref = db.collection("brick_matches").document(matchId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "status" to "FINISHED",
                    "winnerId" to "CANCELLED",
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

    suspend fun updateScore(
        match: BrickMatchRoom,
        isHost: Boolean,
        score: Long,
        alive: Boolean,
        grid: String = "",
        level: Int = 1
    ): Result<Unit> {
        val ref = db.collection("brick_matches").document(match.id)
        return try {
            requireUserId()
            val safeGrid = grid.take(256)
            val safeLevel = level.coerceIn(0, MAX_BRICK_LEVEL).toLong()
            val fields = if (isHost) {
                mutableMapOf<String, Any>(
                    "hostScore" to score.coerceAtLeast(0L),
                    "hostAlive" to alive,
                    "hostLevel" to safeLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).also { if (safeGrid.isNotBlank()) it["hostGrid"] = safeGrid }
            } else {
                mutableMapOf<String, Any>(
                    "guestScore" to score.coerceAtLeast(0L),
                    "guestAlive" to alive,
                    "guestLevel" to safeLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).also { if (safeGrid.isNotBlank()) it["guestGrid"] = safeGrid }
            }
            val otherAlive = if (isHost) match.guestAlive else match.hostAlive
            if (!alive && !otherAlive && match.status == "PLAYING") {
                val hScore = if (isHost) score else match.hostScore
                val gScore = if (isHost) match.guestScore else score
                fields["status"] = "FINISHED"
                fields["winnerId"] = when {
                    hScore > gScore -> match.hostId
                    gScore > hScore -> match.guestId
                    else -> "DRAW"
                }
            }
            ref.update(fields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishVoiceClip(
        match: BrickMatchRoom,
        isHost: Boolean,
        audioBase64: String,
        durationSec: Long
    ): Result<Unit> {
        val ref = db.collection("brick_matches").document(match.id)
        return try {
            requireUserId()
            require(audioBase64.isNotBlank() && audioBase64.length <= 255_000) {
                "Voice clip too large. Keep it under 30 seconds."
            }
            val safeDur = durationSec.coerceIn(1L, 45L)
            val nowMs = System.currentTimeMillis()
            val fields = if (isHost) {
                mapOf(
                    "hostAudioData" to audioBase64,
                    "hostAudioSec" to safeDur,
                    "hostAudioAtMs" to nowMs,
                    "hostMuted" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "guestAudioData" to audioBase64,
                    "guestAudioSec" to safeDur,
                    "guestAudioAtMs" to nowMs,
                    "guestMuted" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            ref.update(fields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun setMuted(
        match: BrickMatchRoom,
        isHost: Boolean,
        muted: Boolean
    ): Result<Unit> {
        val ref = db.collection("brick_matches").document(match.id)
        return try {
            requireUserId()
            val field = if (isHost) "hostMuted" else "guestMuted"
            ref.update(
                mapOf(
                    field to muted,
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

    suspend fun inviteFriendToMatch(
        sender: UserProfile,
        friendId: String,
        matchId: String,
        game: BrickGameType
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val notifId = "bginv_${matchId}_${friendId}".take(128)
        return try {
            db.collection("users").document(friendId).collection("notifications").document(notifId).set(
                mapOf(
                    "recipientId" to friendId,
                    "actorId" to uid,
                    "actorName" to sender.displayName.ifBlank { "A friend" }.take(80),
                    "actorUsername" to sender.username.take(40),
                    "actorAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                    "type" to NotificationType.CHALLENGE.name,
                    "message" to "🎮 ${sender.displayName} invited you to 1v1 ${game.shortTitle}! Open Games to Accept or Decline.",
                    "targetId" to matchId,
                    "secondaryTargetId" to game.name,
                    "readStatus" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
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
}
