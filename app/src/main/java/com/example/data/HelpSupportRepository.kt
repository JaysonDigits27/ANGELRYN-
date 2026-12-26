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

class HelpSupportRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Help Support.")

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

    fun observeMyHelpTickets(): Flow<List<HelpTicket>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("help_tickets")
                .whereEqualTo("requesterId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HelpTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "help_tickets", uid)
        )
    }

    fun observeAllHelpTicketsForAdmin(isAdmin: Boolean): Flow<List<HelpTicket>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("help_tickets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HelpTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<HelpTicket> {
                                when (it.status) {
                                    "VERIFIED_FOR_FOUNDER" -> 0
                                    "IN_PROGRESS" -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "help_tickets", uid)
        )
    }

    fun observeHelpMessages(ticketId: String, isAdmin: Boolean): Flow<List<HelpChatMessage>> = flow {
        val uid = requireUserId()
        val path = "help_tickets/$ticketId/messages"
        val baseCollection = db.collection("help_tickets").document(ticketId).collection("messages")
        val query = if (isAdmin) baseCollection else baseCollection.whereEqualTo("requesterId", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(HelpChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    private suspend fun resolveFounderRecipientId(): String? {
        val byGold = runCatching {
            db.collection("users")
                .whereEqualTo("publicAccount", true)
                .whereEqualTo("verifiedBadgeTier", VerifiedBadgeTier.GOLD.name)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
                ?.id
        }.getOrNull()
        if (!byGold.isNullOrBlank()) return byGold

        return runCatching {
            db.collection("users")
                .whereEqualTo("publicAccount", true)
                .whereEqualTo("username", FOUNDER_USERNAME)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
                ?.id
        }.getOrNull()
    }

    private suspend fun sendHelpNotification(
        recipientUserId: String,
        actorId: String,
        actorName: String,
        actorUsername: String,
        actorAvatarKey: String,
        message: String,
        ticketId: String
    ) {
        if (recipientUserId.isBlank()) return
        val notifId = "nh_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        runCatching {
            db.collection("users").document(recipientUserId)
                .collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "recipientId" to recipientUserId,
                        "actorId" to actorId,
                        "actorName" to actorName.take(80),
                        "actorUsername" to actorUsername.take(40),
                        "actorAvatarKey" to actorAvatarKey.take(60),
                        "type" to NotificationType.HELP_SUPPORT.name,
                        "message" to message.take(300),
                        "targetId" to ticketId.take(128),
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    suspend fun createVerifiedHelpTicket(
        requester: UserProfile,
        concernText: String,
        sourceType: String,
        verification: AngelHelpVerificationResult,
        relatedAnonMessageId: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanConcern = concernText.trim().take(2000)
        if (cleanConcern.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please describe what you need help with."))
        }
        val normalizedSource = if (sourceType == "ANONYMOUS_HELP") "ANONYMOUS_HELP" else "SETTINGS_HELP"
        val normalizedUrgency = when (verification.urgency.uppercase()) {
            "URGENT", "HIGH", "NORMAL" -> verification.urgency.uppercase()
            else -> "NORMAL"
        }
        val ticketId = "ht_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "help_tickets/$ticketId"
        return try {
            val subjectText = "${verification.category.replace("_", " ")} • ${cleanConcern.take(80)}".take(160)
            val safeSummary = verification.summaryForFounder.ifBlank { cleanConcern.take(220) }.take(600)
            val safeReply = verification.angelReply.ifBlank {
                "Verified by Angel. Your concern has been routed to the Founder Help Inbox."
            }.take(1500)

            val ticketPayload = mutableMapOf<String, Any>(
                "requesterId" to uid.take(128),
                "requesterName" to requester.displayName.ifBlank { "ANGELRYN Poet" }.take(80),
                "requesterUsername" to requester.username.ifBlank { "poet" }.take(40),
                "requesterAvatarKey" to requester.avatarKey.ifBlank { "quill_navy" }.take(60),
                "sourceType" to normalizedSource,
                "subject" to subjectText,
                "initialConcern" to cleanConcern,
                "category" to verification.category.take(60),
                "urgency" to normalizedUrgency,
                "angelVerified" to true,
                "angelReply" to safeReply,
                "angelSummary" to safeSummary,
                "status" to "VERIFIED_FOR_FOUNDER",
                "lastMessageText" to safeReply.take(2000),
                "lastSenderId" to "angel_assistant",
                "unreadByFounder" to true,
                "unreadByUser" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (relatedAnonMessageId.isNotBlank()) {
                ticketPayload["relatedAnonMessageId"] = relatedAnonMessageId.take(128)
            }

            db.collection("help_tickets").document(ticketId).set(ticketPayload).await()

            val msg1Id = "hm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("help_tickets").document(ticketId).collection("messages").document(msg1Id).set(
                mapOf(
                    "ticketId" to ticketId,
                    "requesterId" to uid,
                    "senderId" to uid,
                    "senderName" to requester.displayName.ifBlank { "Member" }.take(80),
                    "senderRole" to "USER",
                    "text" to cleanConcern,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val msg2Id = "hm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("help_tickets").document(ticketId).collection("messages").document(msg2Id).set(
                mapOf(
                    "ticketId" to ticketId,
                    "requesterId" to uid,
                    "senderId" to "angel_assistant",
                    "senderName" to "AI Assistant (Angel)",
                    "senderRole" to "ANGEL_AI",
                    "text" to safeReply,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            resolveFounderRecipientId()?.let { founderUid ->
                val prefix = if (normalizedSource == "ANONYMOUS_HELP") "Anonymous Urgent Help" else "Help Request"
                sendHelpNotification(
                    recipientUserId = founderUid,
                    actorId = "angel_assistant",
                    actorName = "AI Assistant (Angel)",
                    actorUsername = "angel_ai",
                    actorAvatarKey = "quill_gold",
                    message = "[$normalizedUrgency] $prefix verified by Angel for ${requester.displayName}: ${safeSummary.take(160)}",
                    ticketId = ticketId
                )
            }

            Result.success(ticketId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createDirectFounderSupportTicketForAnonUser(
        msg: AnonymousMessage,
        audit: AnonSafetyAudit
    ): Result<String> {
        val founderUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (msg.helpTicketId.isNotBlank()) {
            return Result.success(msg.helpTicketId)
        }
        val ticketId = "ht_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "help_tickets/$ticketId"
        return try {
            val introText = "Hello ${audit.senderName.ifBlank { "friend" }}, I am the ANGELRYN Founder reaching out privately regarding your anonymous safety/help note. How can I help you today?"
            val summaryText = msg.angelHelpSummary.ifBlank { audit.angelSummary }
                .ifBlank { "Founder opened direct support chat from Anonymous Safety review." }
            db.collection("help_tickets").document(ticketId).set(
                mapOf(
                    "requesterId" to audit.senderId.take(128),
                    "requesterName" to audit.senderName.ifBlank { "Member" }.take(80),
                    "requesterUsername" to audit.senderUsername.ifBlank { "poet" }.take(40),
                    "requesterAvatarKey" to audit.senderAvatarKey.ifBlank { "quill_navy" }.take(60),
                    "sourceType" to "ANONYMOUS_HELP",
                    "relatedAnonMessageId" to msg.id.take(128),
                    "subject" to "Founder Support • Anonymous Help Follow-Up".take(160),
                    "initialConcern" to msg.messageText.take(2000),
                    "category" to "COMMUNITY_SUPPORT",
                    "urgency" to if (msg.needsHelp) "URGENT" else "HIGH",
                    "angelVerified" to true,
                    "angelReply" to "Founder stepped in to help directly via private Help Support.",
                    "angelSummary" to summaryText.take(600),
                    "status" to "IN_PROGRESS",
                    "lastMessageText" to introText.take(2000),
                    "lastSenderId" to founderUid,
                    "unreadByFounder" to false,
                    "unreadByUser" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val msgId = "hm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("help_tickets").document(ticketId).collection("messages").document(msgId).set(
                mapOf(
                    "ticketId" to ticketId,
                    "requesterId" to audit.senderId.take(128),
                    "senderId" to founderUid,
                    "senderName" to FOUNDER_NAME,
                    "senderRole" to "FOUNDER",
                    "text" to introText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("anonymous_messages").document(msg.id).update(
                mapOf(
                    "helpTicketId" to ticketId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendHelpNotification(
                recipientUserId = audit.senderId,
                actorId = founderUid,
                actorName = FOUNDER_NAME,
                actorUsername = FOUNDER_USERNAME,
                actorAvatarKey = "sampaguita_gold",
                message = "Founder Jayson Angeles opened a private Help Support chat to assist you.",
                ticketId = ticketId
            )

            Result.success(ticketId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendHelpChatMessage(
        ticket: HelpTicket,
        sender: UserProfile,
        text: String,
        isFounderSender: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(2500)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a message."))
        }
        val path = "help_tickets/${ticket.id}/messages"
        return try {
            val msgId = "hm_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val role = if (isFounderSender) "FOUNDER" else "USER"
            val senderName = if (isFounderSender) FOUNDER_NAME else sender.displayName.ifBlank { "Member" }.take(80)

            db.collection("help_tickets").document(ticket.id).collection("messages").document(msgId).set(
                mapOf(
                    "ticketId" to ticket.id,
                    "requesterId" to ticket.requesterId,
                    "senderId" to uid,
                    "senderName" to senderName,
                    "senderRole" to role,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val nextStatus = when {
                isFounderSender && ticket.status == "VERIFIED_FOR_FOUNDER" -> "IN_PROGRESS"
                !isFounderSender && ticket.status == "RESOLVED" -> "VERIFIED_FOR_FOUNDER"
                else -> ticket.status
            }

            db.collection("help_tickets").document(ticket.id).update(
                mapOf(
                    "status" to nextStatus,
                    "lastMessageText" to cleanText.take(2000),
                    "lastSenderId" to uid,
                    "unreadByFounder" to !isFounderSender,
                    "unreadByUser" to isFounderSender,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (isFounderSender) {
                sendHelpNotification(
                    recipientUserId = ticket.requesterId,
                    actorId = uid,
                    actorName = FOUNDER_NAME,
                    actorUsername = FOUNDER_USERNAME,
                    actorAvatarKey = "sampaguita_gold",
                    message = "Founder replied in Help Support: \"${cleanText.take(120)}\"",
                    ticketId = ticket.id
                )
            } else {
                resolveFounderRecipientId()?.let { founderUid ->
                    sendHelpNotification(
                        recipientUserId = founderUid,
                        actorId = uid,
                        actorName = sender.displayName.ifBlank { "Member" },
                        actorUsername = sender.username.ifBlank { "poet" },
                        actorAvatarKey = sender.avatarKey.ifBlank { "quill_navy" },
                        message = "Help reply from ${sender.displayName}: \"${cleanText.take(120)}\"",
                        ticketId = ticket.id
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTicketStatus(ticket: HelpTicket, newStatus: String): Result<Unit> {
        val path = "help_tickets/${ticket.id}"
        return try {
            requireUserId()
            val normalized = when (newStatus) {
                "VERIFIED_FOR_FOUNDER", "IN_PROGRESS", "RESOLVED" -> newStatus
                else -> "IN_PROGRESS"
            }
            db.collection("help_tickets").document(ticket.id).update(
                mapOf(
                    "status" to normalized,
                    "unreadByFounder" to false,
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

    suspend fun markTicketRead(ticket: HelpTicket, isAdminViewer: Boolean) {
        val fieldName = if (isAdminViewer) "unreadByFounder" else "unreadByUser"
        val currentlyUnread = if (isAdminViewer) ticket.unreadByFounder else ticket.unreadByUser
        if (!currentlyUnread) return
        runCatching {
            db.collection("help_tickets").document(ticket.id).update(
                mapOf(
                    fieldName to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
