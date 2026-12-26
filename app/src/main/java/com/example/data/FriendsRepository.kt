package com.example.data

import android.content.Context
import com.example.R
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

class FriendsRepository(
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

    fun observeFriendships(): Flow<List<Friendship>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("friendships")
                .whereArrayContains("userIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "friendships", uid)
        )
    }

    fun observeIncomingFriendRequests(): Flow<List<FriendRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("friend_requests")
                .whereEqualTo("toUserId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "PENDING" }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "friend_requests", uid)
        )
    }

    fun observeSentFriendRequests(): Flow<List<FriendRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("friend_requests")
                .whereEqualTo("fromUserId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "PENDING" }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "friend_requests", uid)
        )
    }

    suspend fun sendFriendRequest(currentUser: UserProfile, targetUser: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == targetUser.userId) return Result.failure(IllegalArgumentException("Cannot add yourself as a friend."))
        val sortedIds = listOf(uid, targetUser.userId).sorted()
        val friendshipId = "fr_${sortedIds[0].take(20)}_${sortedIds[1].take(20)}"
        val reqId = "${uid.take(50)}_to_${targetUser.userId.take(50)}"
        val inverseReqId = "${targetUser.userId.take(50)}_to_${uid.take(50)}"
        val path = "friend_requests/$reqId"
        return try {
            val friendshipSnap = db.collection("friendships").document(friendshipId).get().await()
            if (friendshipSnap.exists()) {
                return Result.success(Unit)
            }

            val inverseSnap = db.collection("friend_requests").document(inverseReqId).get().await()
            if (inverseSnap.exists() && inverseSnap.getString("status") == "PENDING") {
                val incoming = inverseSnap.toObject(FriendRequest::class.java)
                    ?: FriendRequest(
                        id = inverseReqId,
                        fromUserId = targetUser.userId,
                        fromName = targetUser.displayName.ifBlank { "Writer" },
                        fromUsername = targetUser.username.ifBlank { "writer" },
                        fromAvatarKey = targetUser.avatarKey.ifBlank { "quill_navy" },
                        toUserId = uid,
                        toName = currentUser.displayName.ifBlank { "Poet" },
                        toUsername = currentUser.username.ifBlank { "poet" },
                        toAvatarKey = currentUser.avatarKey.ifBlank { "quill_navy" },
                        status = "PENDING"
                    )
                return acceptFriendRequest(incoming.copy(id = inverseReqId), currentUser)
            }

            val existing = db.collection("friend_requests").document(reqId).get().await()
            if (existing.exists() && existing.getString("status") == "PENDING") {
                return Result.success(Unit)
            }
            if (existing.exists()) {
                db.collection("friend_requests").document(reqId).delete().await()
            }
            db.collection("friend_requests").document(reqId).set(
                mapOf(
                    "fromUserId" to uid,
                    "fromName" to currentUser.displayName.trim().ifBlank { "Poet" }.take(80),
                    "fromUsername" to currentUser.username.trim().ifBlank { "poet" }.take(40),
                    "fromAvatarKey" to currentUser.avatarKey.trim().ifBlank { "quill_navy" }.take(60),
                    "toUserId" to targetUser.userId,
                    "toName" to targetUser.displayName.trim().ifBlank { "Writer" }.take(80),
                    "toUsername" to targetUser.username.trim().ifBlank { "writer" }.take(40),
                    "toAvatarKey" to targetUser.avatarKey.trim().ifBlank { "quill_navy" }.take(60),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendFriendNotification(
                recipientId = targetUser.userId,
                actorId = uid,
                actorName = currentUser.displayName.trim().ifBlank { "A writer" },
                actorUsername = currentUser.username.trim(),
                actorAvatarKey = currentUser.avatarKey,
                actorAvatarData = currentUser.avatarData,
                type = NotificationType.FRIEND_REQUEST,
                message = "${currentUser.displayName.trim().ifBlank { "A writer" }} sent you a friend request.",
                targetId = uid
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(request: FriendRequest, currentUser: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "friend_requests/${request.id}"
        return try {
            require(request.toUserId == uid) { "Only the recipient can accept a friend request." }
            val reqSnap = db.collection("friend_requests").document(request.id).get().await()
            if (reqSnap.exists() && reqSnap.getString("status") == "PENDING") {
                db.collection("friend_requests").document(request.id).update(
                    mapOf(
                        "status" to "ACCEPTED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val sortedIds = listOf(request.fromUserId, uid).sorted()
            val friendshipId = "fr_${sortedIds[0].take(20)}_${sortedIds[1].take(20)}"
            val existingFriendship = db.collection("friendships").document(friendshipId).get().await()
            if (!existingFriendship.exists()) {
                db.collection("friendships").document(friendshipId).set(
                    mapOf(
                        "userIds" to sortedIds,
                        "userNames" to mapOf(
                            request.fromUserId to request.fromName.trim().ifBlank { "Writer" }.take(80),
                            uid to currentUser.displayName.trim().ifBlank { "Poet" }.take(80)
                        ),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            sendFriendNotification(
                recipientId = request.fromUserId,
                actorId = uid,
                actorName = currentUser.displayName.trim().ifBlank { "A writer" },
                actorUsername = currentUser.username.trim(),
                actorAvatarKey = currentUser.avatarKey,
                actorAvatarData = currentUser.avatarData,
                type = NotificationType.FRIEND_ACCEPT,
                message = "${currentUser.displayName.trim().ifBlank { "A writer" }} accepted your friend request!",
                targetId = uid
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun declineFriendRequest(request: FriendRequest): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "friend_requests/${request.id}"
        return try {
            require(request.toUserId == uid) { "Only the recipient can decline a friend request." }
            db.collection("friend_requests").document(request.id).update(
                mapOf(
                    "status" to "DECLINED",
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

    suspend fun cancelFriendRequest(requestId: String): Result<Unit> {
        val path = "friend_requests/$requestId"
        return try {
            requireUserId()
            db.collection("friend_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun unfriend(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val sortedIds = listOf(uid, targetUserId).sorted()
        val friendshipId = "fr_${sortedIds[0].take(20)}_${sortedIds[1].take(20)}"
        val path = "friendships/$friendshipId"
        return try {
            db.collection("friendships").document(friendshipId).delete().await()
            runCatching {
                db.collection("friend_requests").document("${uid.take(50)}_to_${targetUserId.take(50)}").delete().await()
            }
            runCatching {
                db.collection("friend_requests").document("${targetUserId.take(50)}_to_${uid.take(50)}").delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendFriendNotification(
        recipientId: String,
        actorId: String,
        actorName: String,
        actorUsername: String = "",
        actorAvatarKey: String = "quill_navy",
        actorAvatarData: String? = null,
        type: NotificationType,
        message: String,
        targetId: String
    ) {
        runCatching {
            val notifId = "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipientId,
                "actorId" to actorId,
                "actorName" to actorName.take(80),
                "actorUsername" to actorUsername.take(40),
                "actorAvatarKey" to actorAvatarKey.ifBlank { "quill_navy" }.take(60),
                "type" to type.name,
                "message" to message.take(300),
                "targetId" to targetId.take(128),
                "readStatus" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            actorAvatarData?.takeIf { it.isNotBlank() }?.let {
                payload["actorAvatarData"] = it.take(195000)
            }
            db.collection("users").document(recipientId)
                .collection("notifications").document(notifId)
                .set(payload).await()
        }
    }
}
