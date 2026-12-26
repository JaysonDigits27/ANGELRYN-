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

class MessengerRepository(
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

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Conversation> { uid in it.pinnedBy }
                                .thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations", uid)
        )
    }

    fun observeFeaturedGroups(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereEqualTo("featuredGroup", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.isGroup() }
                        .sortedByDescending { it.participantIds.size }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations", uid)
        )
    }

    fun observeAllGroupsForAdmin(isAdmin: Boolean): Flow<List<Conversation>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereEqualTo("conversationType", "GROUP")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations", uid)
        )
    }

    fun observeMessages(conversationId: String): Flow<List<DirectMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations/$conversationId/messages", uid)
        )
    }

    suspend fun getOrCreateDirectConversation(currentUser: UserProfile, targetUser: UserProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (currentUser.suspended || currentUser.restricted) {
            return Result.failure(IllegalStateException("Your account is restricted from starting chats."))
        }
        val pair = listOf(uid, targetUser.userId).sorted()
        val convId = "conv_${pair[0].take(16)}_${pair[1].take(16)}".take(128)
        val path = "conversations/$convId"
        return try {
            val docRef = db.collection("conversations").document(convId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "conversationType" to "DIRECT",
                        "participantIds" to pair,
                        "participantNames" to mapOf(
                            uid to currentUser.displayName.ifBlank { "Poet" }.take(80),
                            targetUser.userId to targetUser.displayName.ifBlank { "Writer" }.take(80)
                        ),
                        "lastMessageText" to "",
                        "lastSenderId" to "",
                        "blockedBy" to emptyList<String>(),
                        "unreadBy" to emptyList<String>(),
                        "typingBy" to emptyList<String>(),
                        "pinnedBy" to emptyList<String>(),
                        "archivedBy" to emptyList<String>(),
                        "mutedBy" to emptyList<String>(),
                        "featuredGroup" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroupConversation(
        creator: UserProfile,
        groupName: String,
        groupDescription: String,
        groupAvatarData: String?,
        initialMembers: List<UserProfile>
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (creator.suspended || creator.restricted) {
            return Result.failure(IllegalStateException("Restricted accounts cannot create group chats."))
        }
        val cleanName = groupName.trim().take(80)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Group name must be at least 2 characters."))
        }
        val convId = "grp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val inviteCode = "ANG-${UUID.randomUUID().toString().uppercase().replace("-", "").take(6)}"
        val members = (listOf(creator) + initialMembers).distinctBy { it.userId }.take(100)
        val participantIds = members.map { it.userId }
        val participantNames = members.associate { it.userId to it.displayName.ifBlank { "Poet" }.take(80) }
        val path = "conversations/$convId"
        return try {
            val payload = mutableMapOf<String, Any>(
                "conversationType" to "GROUP",
                "participantIds" to participantIds,
                "participantNames" to participantNames,
                "lastMessageText" to "${creator.displayName} created \"$cleanName\"",
                "lastSenderId" to uid,
                "blockedBy" to emptyList<String>(),
                "unreadBy" to participantIds.filter { it != uid },
                "typingBy" to emptyList<String>(),
                "pinnedBy" to emptyList<String>(),
                "archivedBy" to emptyList<String>(),
                "mutedBy" to emptyList<String>(),
                "groupName" to cleanName,
                "groupDescription" to groupDescription.trim().take(400),
                "groupAnnouncement" to "",
                "inviteCode" to inviteCode,
                "createdBy" to uid,
                "adminIds" to listOf(uid),
                "moderatorIds" to emptyList<String>(),
                "featuredGroup" to false,
                "pinnedMessageId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            groupAvatarData?.takeIf { it.isNotBlank() }?.let {
                payload["groupAvatarData"] = it.take(215000)
            }
            db.collection("conversations").document(convId).set(payload).await()

            members.filter { it.userId != uid }.forEach { member ->
                sendNotif(
                    recipientId = member.userId,
                    actor = creator,
                    type = NotificationType.GROUP_INVITE,
                    message = "${creator.displayName} added you to group \"$cleanName\"",
                    targetId = convId
                )
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGroupByInviteCode(rawInput: String, user: UserProfile): Result<Conversation> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (user.suspended || user.restricted) {
            return Result.failure(IllegalStateException("Restricted accounts cannot join groups."))
        }
        val cleanCode = rawInput.trim()
            .substringAfterLast("/")
            .substringAfterLast("=")
            .trim()
            .uppercase()
            .take(40)
        if (cleanCode.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid ANGELRYN group invite code or link."))
        }
        return try {
            val snap = db.collection("conversations")
                .whereEqualTo("inviteCode", cleanCode)
                .limit(5)
                .get()
                .await()
            val matched = snap.documents
                .firstNotNullOfOrNull { doc ->
                    val decoded = doc.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (decoded != null && decoded.conversationType == "GROUP") doc to decoded else null
                }
                ?: return Result.failure(IllegalArgumentException("No group found for invite code \"$cleanCode\"."))
            val (doc, conv) = matched
            if (uid !in conv.participantIds) {
                val updatedIds = (conv.participantIds + uid).distinct().take(100)
                val updatedNames = conv.participantNames.toMutableMap().apply {
                    put(uid, user.displayName.ifBlank { "Poet" }.take(80))
                }
                doc.reference.update(
                    mapOf(
                        "participantIds" to updatedIds,
                        "participantNames" to updatedNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(conv.copy(participantIds = updatedIds, participantNames = updatedNames))
            }
            Result.success(conv)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun joinFeaturedGroup(conv: Conversation, user: UserProfile): Result<Conversation> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid in conv.participantIds) return Result.success(conv)
        return try {
            val updatedIds = (conv.participantIds + uid).distinct().take(100)
            val updatedNames = conv.participantNames.toMutableMap().apply {
                put(uid, user.displayName.ifBlank { "Poet" }.take(80))
            }
            db.collection("conversations").document(conv.id).update(
                mapOf(
                    "participantIds" to updatedIds,
                    "participantNames" to updatedNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(conv.copy(participantIds = updatedIds, participantNames = updatedNames))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conv.id}")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        sender: UserProfile,
        text: String,
        sharedPost: Post? = null,
        messageType: String = "TEXT",
        mediaData: String? = null,
        mediaUri: String? = null,
        videoDurationSec: Long = 0L,
        documentName: String? = null,
        documentMimeType: String? = null,
        documentData: String? = null,
        audioData: String? = null,
        audioDurationSec: Long = 0L,
        voiceTitle: String? = null,
        replyTo: DirectMessage? = null,
        mentionUsers: List<UserProfile> = emptyList()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (sender.suspended || sender.restricted) {
            return Result.failure(IllegalStateException("Your account is restricted from sending messages."))
        }
        val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "conversations/${conversation.id}/messages/$msgId"
        return try {
            val validType = when (messageType) {
                "IMAGE", "VIDEO", "DOCUMENT", "VOICE", "VOICE_POETRY", "SYSTEM" -> messageType
                else -> "TEXT"
            }
            val cleanText = text.trim()
            val messageText = when {
                cleanText.isNotEmpty() -> cleanText.take(3000)
                sharedPost != null -> "Shared \"${sharedPost.title.ifBlank { sharedPost.postType }}\""
                validType == "VOICE_POETRY" -> "🎙️ Voice Poetry: ${voiceTitle?.ifBlank { "Spoken Verse" } ?: "Spoken Verse"}"
                validType == "VOICE" -> "🎤 Voice note (${audioDurationSec.formatMmSs()})"
                validType == "IMAGE" -> "📷 Sent a photo"
                validType == "VIDEO" -> "🎬 Sent a video"
                validType == "DOCUMENT" -> "📄 Document: ${documentName ?: "Attachment"}"
                else -> ""
            }
            require(messageText.isNotEmpty()) { "Message cannot be empty." }

            val mentionIds = mentionUsers.map { it.userId }.distinct().take(50)
            val payload = mutableMapOf<String, Any>(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "senderName" to sender.displayName.ifBlank { "Poet" }.take(80),
                "senderUsername" to sender.username.ifBlank { "poet" }.take(40),
                "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                "participantIds" to conversation.participantIds.take(100),
                "text" to messageText,
                "messageType" to validType,
                "reactions" to emptyMap<String, List<String>>(),
                "mentionUserIds" to mentionIds,
                "readBy" to listOf(uid),
                "pinned" to false,
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            sender.avatarData?.takeIf { it.isNotBlank() }?.let { payload["senderAvatarData"] = it.take(195000) }
            mediaData?.takeIf { it.isNotBlank() }?.let { payload["mediaData"] = it.take(255000) }
            mediaUri?.takeIf { it.isNotBlank() }?.let { payload["mediaUri"] = it.take(990) }
            if (!documentName.isNullOrBlank()) payload["documentName"] = documentName.take(160)
            if (!documentMimeType.isNullOrBlank()) payload["documentMimeType"] = documentMimeType.take(120)
            documentData?.takeIf { it.isNotBlank() }?.let { payload["documentData"] = it.take(275000) }
            if (!audioData.isNullOrBlank()) {
                payload["audioData"] = audioData.take(255000)
                payload["audioDurationSec"] = audioDurationSec.coerceIn(0L, 180L)
            } else if (videoDurationSec > 0L) {
                payload["audioDurationSec"] = videoDurationSec.coerceIn(0L, 180L)
            }
            if (!voiceTitle.isNullOrBlank()) payload["voiceTitle"] = voiceTitle.trim().take(120)
            if (replyTo != null) {
                payload["replyToMessageId"] = replyTo.id.take(128)
                payload["replyToText"] = replyTo.text.take(280)
                payload["replyToSenderName"] = replyTo.senderName.take(80)
            }
            if (sharedPost != null) {
                payload["sharedPostId"] = sharedPost.id.take(128)
                payload["sharedPostTitle"] = sharedPost.title.ifBlank { sharedPost.postType }.take(160)
                payload["sharedPostExcerpt"] = sharedPost.body.take(280)
            }

            db.collection("conversations").document(conversation.id)
                .collection("messages").document(msgId)
                .set(payload).await()

            val unreadRecipients = conversation.participantIds.filter { it != uid && it !in conversation.mutedBy }.take(100)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessageText" to messageText.take(500),
                    "lastSenderId" to uid,
                    "unreadBy" to unreadRecipients,
                    "typingBy" to (conversation.typingBy - uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val titlePrefix = if (conversation.isGroup()) "[${conversation.groupName.ifBlank { "Group" }}] " else ""
            if (!conversation.isGroup()) {
                val partnerId = conversation.participantIds.firstOrNull { it != uid }
                if (partnerId != null && partnerId !in conversation.mutedBy) {
                    sendNotif(
                        recipientId = partnerId,
                        actor = sender,
                        type = NotificationType.MESSAGE,
                        message = "${sender.displayName} sent a message: \"${messageText.take(80)}\"",
                        targetId = conversation.id
                    )
                }
            }
            mentionIds.filter { it != uid && it in conversation.participantIds }.forEach { mentionedUid ->
                sendNotif(
                    recipientId = mentionedUid,
                    actor = sender,
                    type = NotificationType.MENTION,
                    message = "$titlePrefix${sender.displayName} mentioned you: \"${messageText.take(80)}\"",
                    targetId = conversation.id,
                    secondaryTargetId = msgId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendAngelAiGroupReply(
        conversation: Conversation,
        replyText: String,
        replyToMessageId: String? = null,
        replyToText: String? = null,
        replyToSenderName: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!conversation.isGroup()) {
            return Result.failure(IllegalStateException("ANGEL AI only replies when tagged inside group chats."))
        }
        val cleanText = replyText.trim().take(2900)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Empty AI reply."))
        val msgId = "ai_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "conversations/${conversation.id}/messages/$msgId"
        return try {
            val payload = mutableMapOf<String, Any>(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "senderName" to "ANGEL AI",
                "senderUsername" to "angel_ai",
                "senderAvatarKey" to "angel_ai",
                "participantIds" to conversation.participantIds.take(100),
                "text" to cleanText,
                "messageType" to "TEXT",
                "reactions" to emptyMap<String, List<String>>(),
                "mentionUserIds" to emptyList<String>(),
                "readBy" to listOf(uid),
                "pinned" to false,
                "edited" to false,
                "isAiAssistant" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!replyToMessageId.isNullOrBlank()) {
                payload["replyToMessageId"] = replyToMessageId.take(128)
                payload["replyToText"] = (replyToText ?: "").take(280)
                payload["replyToSenderName"] = (replyToSenderName ?: "Member").take(80)
            }
            db.collection("conversations").document(conversation.id)
                .collection("messages").document(msgId)
                .set(payload).await()

            val unreadRecipients = conversation.participantIds.filter { it != uid && it !in conversation.mutedBy }.take(100)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessageText" to "ANGEL AI: ${cleanText.take(460)}".take(500),
                    "lastSenderId" to uid,
                    "unreadBy" to unreadRecipients,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleMessageReaction(conversationId: String, msg: DirectMessage, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/$conversationId/messages/${msg.id}"
        return try {
            val nextMap = msg.reactions.mapValues { it.value.toMutableList() }.toMutableMap()
            val list = nextMap.getOrPut(emoji) { mutableListOf() }
            if (uid in list) list.remove(uid) else list.add(uid)
            if (list.isEmpty()) nextMap.remove(emoji)
            db.collection("conversations").document(conversationId)
                .collection("messages").document(msg.id)
                .update(
                    mapOf(
                        "reactions" to nextMap,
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

    suspend fun markMessagesSeen(conversation: Conversation, messages: List<DirectMessage>) {
        val uid = auth.currentUser?.uid ?: return
        val unseen = messages.filter { it.senderId != uid && uid !in it.readBy }.takeLast(20)
        unseen.forEach { msg ->
            runCatching {
                db.collection("conversations").document(conversation.id)
                    .collection("messages").document(msg.id)
                    .update(
                        mapOf(
                            "readBy" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        }
    }

    suspend fun togglePinMessage(conversation: Conversation, msg: DirectMessage): Result<Unit> {
        val path = "conversations/${conversation.id}/messages/${msg.id}"
        return try {
            requireUserId()
            val nextPinned = !msg.pinned
            db.collection("conversations").document(conversation.id)
                .collection("messages").document(msg.id)
                .update(mapOf("pinned" to nextPinned, "updatedAt" to FieldValue.serverTimestamp())).await()
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "pinnedMessageId" to if (nextPinned) msg.id else "",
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

    suspend fun editDirectMessage(
        conversationId: String,
        messageId: String,
        newText: String,
        isLatestMessage: Boolean
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            val cleanText = newText.trim().take(3000)
            require(cleanText.isNotEmpty()) { "Edited message cannot be empty." }
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(mapOf("text" to cleanText, "edited" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            if (isLatestMessage) {
                runCatching {
                    db.collection("conversations").document(conversationId)
                        .update(mapOf("lastMessageText" to cleanText.take(500), "updatedAt" to FieldValue.serverTimestamp())).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectMessage(
        conversationId: String,
        messageId: String,
        isLatestMessage: Boolean
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId).delete().await()
            if (isLatestMessage) {
                runCatching {
                    db.collection("conversations").document(conversationId)
                        .update(mapOf("lastMessageText" to "Message deleted", "updatedAt" to FieldValue.serverTimestamp())).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversation: Conversation) {
        val uid = auth.currentUser?.uid ?: return
        if (uid !in conversation.unreadBy) return
        runCatching {
            db.collection("conversations").document(conversation.id).update(
                mapOf("unreadBy" to (conversation.unreadBy - uid), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun setTypingStatus(conversation: Conversation, isTyping: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        if ((uid in conversation.typingBy) == isTyping) return
        runCatching {
            val next = if (isTyping) (conversation.typingBy + uid).distinct().take(10) else conversation.typingBy - uid
            db.collection("conversations").document(conversation.id).update(
                mapOf("typingBy" to next, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun toggleConversationListFlag(conversation: Conversation, fieldName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val currentList = when (fieldName) {
            "pinnedBy" -> conversation.pinnedBy
            "archivedBy" -> conversation.archivedBy
            "mutedBy" -> conversation.mutedBy
            "blockedBy" -> conversation.blockedBy
            else -> return Result.failure(IllegalArgumentException("Unsupported conversation flag"))
        }
        val next = if (uid in currentList) currentList - uid else (currentList + uid).distinct().take(100)
        return try {
            db.collection("conversations").document(conversation.id).update(
                mapOf(fieldName to next, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
            Result.failure(e)
        }
    }

    // --- GROUP MANAGEMENT ---

    suspend fun updateGroupDetails(
        conversation: Conversation,
        groupName: String,
        description: String,
        announcement: String,
        groupAvatarData: String?
    ): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "groupName" to groupName.trim().ifBlank { conversation.groupName }.take(80),
                "groupDescription" to description.trim().take(400),
                "groupAnnouncement" to announcement.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (groupAvatarData != null) {
                payload["groupAvatarData"] = groupAvatarData.take(215000)
            }
            db.collection("conversations").document(conversation.id).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupAvatarOnly(
        conversation: Conversation,
        groupAvatarData: String
    ): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            requireUserId()
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "groupAvatarData" to groupAvatarData.take(215000),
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

    suspend fun updateMemberNickname(
        conversation: Conversation,
        targetUid: String,
        nickname: String
    ): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            requireUserId()
            val cleaned = nickname.trim().take(32)
            val updatedNicknames = conversation.memberNicknames.toMutableMap().apply {
                if (cleaned.isEmpty()) remove(targetUid) else put(targetUid, cleaned)
            }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "memberNicknames" to updatedNicknames,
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

    suspend fun addMemberToGroup(conversation: Conversation, member: UserProfile, actor: UserProfile): Result<Unit> {
        val path = "conversations/${conversation.id}"
        if (member.userId in conversation.participantIds) return Result.success(Unit)
        return try {
            requireUserId()
            val updatedIds = (conversation.participantIds + member.userId).distinct().take(100)
            val updatedNames = conversation.participantNames.toMutableMap().apply {
                put(member.userId, member.displayName.ifBlank { "Poet" }.take(80))
            }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "participantIds" to updatedIds,
                    "participantNames" to updatedNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotif(
                recipientId = member.userId,
                actor = actor,
                type = NotificationType.GROUP_INVITE,
                message = "${actor.displayName} added you to \"${conversation.groupName}\"",
                targetId = conversation.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeMemberFromGroup(conversation: Conversation, targetUid: String): Result<Unit> {
        val path = "conversations/${conversation.id}"
        if (targetUid == conversation.createdBy) {
            return Result.failure(IllegalStateException("Group founder cannot be removed."))
        }
        return try {
            requireUserId()
            val updatedIds = conversation.participantIds - targetUid
            val updatedNames = conversation.participantNames.toMutableMap().apply { remove(targetUid) }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "participantIds" to updatedIds,
                    "participantNames" to updatedNames,
                    "adminIds" to (conversation.adminIds - targetUid),
                    "moderatorIds" to (conversation.moderatorIds - targetUid),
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

    suspend fun setGroupMemberRole(conversation: Conversation, targetUid: String, role: String): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            requireUserId()
            val nextAdmins = conversation.adminIds.toMutableSet()
            val nextMods = conversation.moderatorIds.toMutableSet()
            when (role) {
                "ADMIN" -> { nextAdmins.add(targetUid); nextMods.remove(targetUid) }
                "MODERATOR" -> { if (targetUid != conversation.createdBy) nextAdmins.remove(targetUid); nextMods.add(targetUid) }
                else -> { if (targetUid != conversation.createdBy) nextAdmins.remove(targetUid); nextMods.remove(targetUid) }
            }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "adminIds" to nextAdmins.toList().take(50),
                    "moderatorIds" to nextMods.toList().take(50),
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

    suspend fun leaveGroup(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/${conversation.id}"
        return try {
            if (conversation.participantIds.size <= 1) {
                db.collection("conversations").document(conversation.id).delete().await()
            } else {
                val updatedIds = conversation.participantIds - uid
                val updatedNames = conversation.participantNames.toMutableMap().apply { remove(uid) }
                db.collection("conversations").document(conversation.id).update(
                    mapOf(
                        "participantIds" to updatedIds,
                        "participantNames" to updatedNames,
                        "adminIds" to (conversation.adminIds - uid),
                        "moderatorIds" to (conversation.moderatorIds - uid),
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

    suspend fun adminToggleFeaturedGroup(conversation: Conversation): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            requireUserId()
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "featuredGroup" to !conversation.featuredGroup,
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

    // --- GROUP POLLS ---

    fun observeGroupPolls(conversationId: String): Flow<List<GroupPoll>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(conversationId).collection("polls")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations/$conversationId/polls", uid)
        )
    }

    suspend fun createGroupPoll(
        conversationId: String,
        creator: UserProfile,
        question: String,
        options: List<String>,
        allowMultiple: Boolean,
        isAnonymous: Boolean,
        durationHours: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanOpts = options.map { it.trim().take(100) }.filter { it.isNotEmpty() }.distinct().take(8)
        if (question.trim().length < 2 || cleanOpts.size < 2) {
            return Result.failure(IllegalArgumentException("Provide a question and at least 2 poll options."))
        }
        val pollId = "poll_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val closesAtMs = if (durationHours > 0L) System.currentTimeMillis() + durationHours * 3_600_000L else 0L
        return try {
            db.collection("conversations").document(conversationId).collection("polls").document(pollId).set(
                mapOf(
                    "conversationId" to conversationId,
                    "creatorId" to uid,
                    "creatorName" to creator.displayName.ifBlank { "Poet" }.take(80),
                    "question" to question.trim().take(250),
                    "options" to cleanOpts,
                    "allowMultiple" to allowMultiple,
                    "isAnonymous" to isAnonymous,
                    "closesAtMs" to closesAtMs,
                    "closed" to false,
                    "votesByUser" to emptyMap<String, List<Int>>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$conversationId/polls/$pollId")
            Result.failure(e)
        }
    }

    suspend fun voteInPoll(poll: GroupPoll, selectedIndices: List<Int>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (poll.isClosedNow()) return Result.failure(IllegalStateException("This poll has already closed."))
        if (uid in poll.votesByUser) return Result.failure(IllegalStateException("You have already voted in this poll."))
        val valid = selectedIndices.filter { it in poll.options.indices }.distinct()
            .let { if (poll.allowMultiple) it else it.take(1) }
        if (valid.isEmpty()) return Result.failure(IllegalArgumentException("Select at least one option."))
        return try {
            val nextVotes = poll.votesByUser.toMutableMap().apply { put(uid, valid) }
            db.collection("conversations").document(poll.conversationId).collection("polls").document(poll.id).update(
                mapOf("votesByUser" to nextVotes, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${poll.conversationId}/polls/${poll.id}")
            Result.failure(e)
        }
    }

    suspend fun closeGroupPoll(poll: GroupPoll): Result<Unit> = runCatching {
        requireUserId()
        db.collection("conversations").document(poll.conversationId).collection("polls").document(poll.id)
            .update(mapOf("closed" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    // --- UNIQUE GROUP CREATIVE FEATURES (A-F) ---

    fun observeCollaborativePoems(convId: String): Flow<List<CollaborativePoem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(convId).collection("collab_poems").snapshots()
                .map { s -> s.toObjects(CollaborativePoem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.updatedAt?.seconds ?: 0L } }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations/$convId/collab_poems", uid)
        )
    }

    suspend fun createCollaborativePoem(convId: String, creator: UserProfile, title: String, theme: String, openingStanza: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = title.trim().take(140)
        val cleanStanza = openingStanza.trim().take(800)
        if (cleanTitle.isEmpty() || cleanStanza.isEmpty()) {
            return Result.failure(IllegalArgumentException("Title and opening lines are required."))
        }
        val poemId = "cp_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val first = mapOf(
            "id" to "st_1",
            "authorId" to uid,
            "authorName" to creator.displayName.ifBlank { "Poet" }.take(80),
            "lines" to cleanStanza,
            "createdAtMs" to System.currentTimeMillis()
        )
        return try {
            db.collection("conversations").document(convId).collection("collab_poems").document(poemId).set(
                mapOf(
                    "conversationId" to convId,
                    "title" to cleanTitle,
                    "theme" to theme.trim().take(100),
                    "creatorId" to uid,
                    "creatorName" to creator.displayName.ifBlank { "Poet" }.take(80),
                    "stanzas" to listOf(first),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun addStanzaToPoem(poem: CollaborativePoem, author: UserProfile, lines: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = lines.trim().take(800)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Write at least one line to add."))
        val updated = poem.stanzas.map {
            mapOf("id" to it.id, "authorId" to it.authorId, "authorName" to it.authorName, "lines" to it.lines, "createdAtMs" to it.createdAtMs)
        } + mapOf(
            "id" to "st_${poem.stanzas.size + 1}_${uid.take(4)}",
            "authorId" to uid,
            "authorName" to author.displayName.ifBlank { "Poet" }.take(80),
            "lines" to clean,
            "createdAtMs" to System.currentTimeMillis()
        )
        return try {
            db.collection("conversations").document(poem.conversationId).collection("collab_poems").document(poem.id)
                .update(mapOf("stanzas" to updated.take(80), "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    fun observeDailyQuestions(convId: String): Flow<List<GroupDailyQuestion>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(convId).collection("daily_questions").snapshots()
                .map { s -> s.toObjects(GroupDailyQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations/$convId/daily_questions", uid)
        )
    }

    suspend fun postDailyQuestion(convId: String, author: UserProfile, question: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = question.trim().take(400)
        if (clean.length < 3) return Result.failure(IllegalArgumentException("Question is too short."))
        val qId = "qotd_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return try {
            db.collection("conversations").document(convId).collection("daily_questions").document(qId).set(
                mapOf(
                    "conversationId" to convId,
                    "authorId" to uid,
                    "authorName" to author.displayName.ifBlank { "Moderator" }.take(80),
                    "question" to clean,
                    "responses" to emptyList<Map<String, Any>>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun answerDailyQuestion(qotd: GroupDailyQuestion, user: UserProfile, answer: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = answer.trim().take(500)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Response cannot be empty."))
        val updated = qotd.responses.map {
            mapOf("id" to it.id, "userId" to it.userId, "userName" to it.userName, "responseText" to it.responseText, "createdAtMs" to it.createdAtMs)
        } + mapOf(
            "id" to "r_${UUID.randomUUID().toString().replace("-", "").take(8)}",
            "userId" to uid,
            "userName" to user.displayName.ifBlank { "Poet" }.take(80),
            "responseText" to clean,
            "createdAtMs" to System.currentTimeMillis()
        )
        return try {
            db.collection("conversations").document(qotd.conversationId).collection("daily_questions").document(qotd.id)
                .update(mapOf("responses" to updated.take(120), "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    fun observeReadingRoom(convId: String): Flow<List<GroupReadingItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(convId).collection("reading_room").snapshots()
                .map { s -> s.toObjects(GroupReadingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations/$convId/reading_room", uid)
        )
    }

    suspend fun shareToReadingRoom(
        convId: String,
        sharer: UserProfile,
        itemType: String,
        refId: String,
        title: String,
        authorName: String,
        excerpt: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val itemId = "rr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return try {
            db.collection("conversations").document(convId).collection("reading_room").document(itemId).set(
                mapOf(
                    "conversationId" to convId,
                    "sharedById" to uid,
                    "sharedByName" to sharer.displayName.ifBlank { "Reader" }.take(80),
                    "itemType" to if (itemType == "BOOK") "BOOK" else "POEM",
                    "refId" to refId.take(128),
                    "title" to title.trim().ifBlank { "Shared Literary Work" }.take(160),
                    "authorName" to authorName.trim().ifBlank { "ANGELRYN Author" }.take(80),
                    "excerpt" to excerpt.trim().take(2000),
                    "currentReaderCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    fun observeGroupEvents(convId: String): Flow<List<GroupEvent>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(convId).collection("events").snapshots()
                .map { s -> s.toObjects(GroupEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations/$convId/events", uid)
        )
    }

    suspend fun createGroupEvent(
        conversation: Conversation,
        creator: UserProfile,
        title: String,
        description: String,
        eventType: String,
        scheduledAtLabel: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = title.trim().take(140)
        val cleanTime = scheduledAtLabel.trim().take(100)
        if (cleanTitle.length < 2 || cleanTime.length < 2) {
            return Result.failure(IllegalArgumentException("Provide an event title and schedule."))
        }
        val eventId = "ev_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return try {
            db.collection("conversations").document(conversation.id).collection("events").document(eventId).set(
                mapOf(
                    "conversationId" to conversation.id,
                    "creatorId" to uid,
                    "creatorName" to creator.displayName.ifBlank { "Host" }.take(80),
                    "title" to cleanTitle,
                    "description" to description.trim().take(600),
                    "eventType" to eventType.take(60),
                    "scheduledAtLabel" to cleanTime,
                    "attendeeIds" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            conversation.participantIds.filter { it != uid && it !in conversation.mutedBy }.take(25).forEach { memberId ->
                sendNotif(
                    recipientId = memberId,
                    actor = creator,
                    type = NotificationType.GROUP_EVENT,
                    message = "${conversation.groupName}: Upcoming $eventType — \"$cleanTitle\" ($cleanTime)",
                    targetId = conversation.id
                )
            }
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun toggleEventRsvp(event: GroupEvent): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val next = if (uid in event.attendeeIds) event.attendeeIds - uid else (event.attendeeIds + uid).distinct().take(100)
        return try {
            db.collection("conversations").document(event.conversationId).collection("events").document(event.id)
                .update(mapOf("attendeeIds" to next, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    fun observePoemPermissionRequests(convId: String): Flow<List<PoemPermissionRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(convId).collection("poem_requests").snapshots()
                .map { s -> s.toObjects(PoemPermissionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations/$convId/poem_requests", uid)
        )
    }

    suspend fun requestMessageToPoem(conv: Conversation, msg: DirectMessage, requester: UserProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reqId = "m2p_${msg.id}_${uid}".take(128)
        val autoApprove = msg.senderId == uid
        val initialStatus = if (autoApprove) "APPROVED" else "PENDING"
        return try {
            db.collection("conversations").document(conv.id).collection("poem_requests").document(reqId).set(
                mapOf(
                    "conversationId" to conv.id,
                    "messageId" to msg.id,
                    "messageText" to msg.text.take(3000),
                    "authorId" to msg.senderId,
                    "authorName" to msg.senderName.ifBlank { "Author" }.take(80),
                    "requesterId" to uid,
                    "requesterName" to requester.displayName.ifBlank { "Poet" }.take(80),
                    "status" to initialStatus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!autoApprove) {
                sendNotif(
                    recipientId = msg.senderId,
                    actor = requester,
                    type = NotificationType.POEM_PERMISSION,
                    message = "${requester.displayName} asks permission to turn your message into a poem: \"${msg.text.take(60)}\"",
                    targetId = conv.id,
                    secondaryTargetId = reqId
                )
            }
            Result.success(initialStatus)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun respondPoemPermissionRequest(req: PoemPermissionRequest, responder: UserProfile, approve: Boolean): Result<Unit> {
        val next = if (approve) "APPROVED" else "DECLINED"
        return try {
            requireUserId()
            db.collection("conversations").document(req.conversationId).collection("poem_requests").document(req.id)
                .update(mapOf("status" to next, "updatedAt" to FieldValue.serverTimestamp())).await()
            sendNotif(
                recipientId = req.requesterId,
                actor = responder,
                type = NotificationType.POEM_PERMISSION,
                message = if (approve) "${responder.displayName} approved turning their message into a poem!" else "${responder.displayName} declined your Message-to-Poem request.",
                targetId = req.conversationId,
                secondaryTargetId = req.id
            )
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    private suspend fun sendNotif(
        recipientId: String,
        actor: UserProfile,
        type: NotificationType,
        message: String,
        targetId: String,
        secondaryTargetId: String = ""
    ) {
        runCatching {
            val uid = auth.currentUser?.uid ?: return@runCatching
            val notifId = "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipientId,
                "actorId" to uid,
                "actorName" to actor.displayName.ifBlank { "A writer" }.take(80),
                "actorUsername" to actor.username.take(40),
                "actorAvatarKey" to actor.avatarKey.ifBlank { "quill_navy" }.take(60),
                "type" to type.name,
                "message" to message.take(300),
                "targetId" to targetId.take(128),
                "secondaryTargetId" to secondaryTargetId.take(128),
                "readStatus" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            actor.avatarData?.takeIf { it.isNotBlank() }?.let { payload["actorAvatarData"] = it.take(195000) }
            db.collection("users").document(recipientId).collection("notifications").document(notifId).set(payload).await()
        }
    }
}
