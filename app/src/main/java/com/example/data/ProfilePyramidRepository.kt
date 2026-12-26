package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

class ProfilePyramidRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun pyramidDoc(ownerId: String) =
        db.collection("profile_pyramids").document(ownerId)

    fun observeConfig(ownerId: String): Flow<ProfilePyramidConfig> = callbackFlow {
        if (ownerId.isBlank()) {
            trySend(ProfilePyramidConfig())
            close()
            return@callbackFlow
        }
        val listener = pyramidDoc(ownerId).addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.GET, "profile_pyramids/$ownerId")
                trySend(ProfilePyramidConfig(ownerId = ownerId))
                return@addSnapshotListener
            }
            val cfg = snap?.toObject(
                ProfilePyramidConfig::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.copy(ownerId = ownerId) ?: ProfilePyramidConfig(ownerId = ownerId)
            trySend(cfg)
        }
        awaitClose { listener.remove() }
    }

    fun observeMessages(ownerId: String): Flow<List<ProfilePyramidMessage>> = callbackFlow {
        if (ownerId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = pyramidDoc(ownerId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "profile_pyramids/$ownerId/messages")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        ProfilePyramidMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id, ownerId = ownerId)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    /**
     * Observes the unified Pyramid Connection chat feed across [primaryOwnerId] and
     * all connected friends in [connectedOwnerIds] so messages posted by connected users
     * on their own Pyramids or on this Pyramid are all visible together.
     */
    fun observeConnectionMessages(
        primaryOwnerId: String,
        connectedOwnerIds: List<String> = emptyList()
    ): Flow<List<ProfilePyramidMessage>> {
        val targets = (listOf(primaryOwnerId) + connectedOwnerIds)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(25)
        if (targets.isEmpty()) return flowOf(emptyList())
        if (targets.size == 1) return observeMessages(targets.first())
        val perOwnerFlows = targets.map { oid ->
            observeMessages(oid).onStart { emit(emptyList()) }
        }
        return combine(perOwnerFlows) { lists ->
            mergePyramidConnectionMessages(lists.toList())
        }
    }

    suspend fun saveConfig(
        title: String,
        motto: String,
        ownerNote: String,
        layout: ProfilePyramidLayout,
        theme: ProfilePyramidTheme,
        pinnedFriendIds: List<String>,
        chatEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val payload = mapOf(
            "ownerId" to uid,
            "title" to title.trim().ifBlank { "Pyramid Connection" }.take(60),
            "motto" to motto.trim().take(160),
            "ownerNote" to ownerNote.trim().ifBlank { "Chat" }.take(40),
            "layout" to layout.name,
            "theme" to theme.name,
            "pinnedFriendIds" to pinnedFriendIds.distinct().filter { it.isNotBlank() && it != uid }.take(50),
            "chatEnabled" to chatEnabled,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            pyramidDoc(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "profile_pyramids/$uid")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        ownerId: String,
        sender: UserProfile,
        text: String,
        replyToName: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(500)
        if (ownerId.isBlank() || cleanText.isBlank()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty"))
        }
        val payload = mutableMapOf<String, Any>(
            "ownerId" to ownerId,
            "senderId" to uid,
            "senderName" to sender.displayName.ifBlank { "Writer" }.take(80),
            "senderUsername" to sender.username.ifBlank { "writer" }.take(40),
            "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
            "text" to cleanText,
            "replyToName" to replyToName.trim().take(80),
            "seenBy" to listOf(uid),
            "createdAt" to FieldValue.serverTimestamp()
        )
        sender.avatarData?.takeIf { it.isNotBlank() }?.let {
            payload["senderAvatarData"] = it.take(195000)
        }
        return try {
            pyramidDoc(ownerId).collection("messages").add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "profile_pyramids/$ownerId/messages")
            Result.failure(e)
        }
    }

    suspend fun markMessagesSeen(fallbackOwnerId: String, messages: List<ProfilePyramidMessage>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (messages.isEmpty()) return Result.success(Unit)
        val unseen = messages.filter {
            it.id.isNotBlank() && it.senderId != uid && uid !in it.seenBy
        }.takeLast(30)
        if (unseen.isEmpty()) return Result.success(Unit)
        var lastError: Exception? = null
        var lastTargetOwnerId = fallbackOwnerId
        unseen.groupBy { it.ownerId.ifBlank { fallbackOwnerId } }.forEach { (targetOwnerId, groupMsgs) ->
            if (targetOwnerId.isBlank()) return@forEach
            lastTargetOwnerId = targetOwnerId
            val col = pyramidDoc(targetOwnerId).collection("messages")
            groupMsgs.forEach { msg ->
                runCatching {
                    col.document(msg.id).update("seenBy", FieldValue.arrayUnion(uid)).await()
                }.onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    lastError = err as? Exception
                }
            }
        }
        return if (lastError != null) {
            handleFirestoreError(lastError!!, OperationType.UPDATE, "profile_pyramids/$lastTargetOwnerId/messages")
            Result.failure(lastError!!)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteMessage(ownerId: String, messageId: String): Result<Unit> {
        if (ownerId.isBlank() || messageId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message ID"))
        }
        return try {
            pyramidDoc(ownerId).collection("messages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, "profile_pyramids/$ownerId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(fallbackOwnerId: String, message: ProfilePyramidMessage): Result<Unit> =
        deleteMessage(message.ownerId.ifBlank { fallbackOwnerId }, message.id)
}
