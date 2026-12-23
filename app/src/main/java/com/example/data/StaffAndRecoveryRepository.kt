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

class StaffAndRecoveryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val staffCol get() = db.collection("panel_staff")
    private val inquiriesCol get() = db.collection("account_recovery_inquiries")

    fun observeStaffMembers(): Flow<List<PanelStaffMember>> = callbackFlow {
        val listener = staffCol.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.LIST, "panel_staff")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject(
                    PanelStaffMember::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.copy(userId = doc.id)
            }.orEmpty()
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    fun observeMyStaffStatus(uid: String): Flow<PanelStaffMember?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = staffCol.document(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(null)
                return@addSnapshotListener
            }
            val member = snap?.toObject(
                PanelStaffMember::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.copy(userId = snap.id)
            trySend(member?.takeIf { it.active })
        }
        awaitClose { listener.remove() }
    }

    fun observeAllInquiries(): Flow<List<AccountRecoveryInquiry>> = callbackFlow {
        val listener = inquiriesCol
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(120)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "account_recovery_inquiries")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        AccountRecoveryInquiry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeMyInquiries(uid: String): Flow<List<AccountRecoveryInquiry>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = inquiriesCol
            .whereEqualTo("userId", uid)
            .limit(20)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "account_recovery_inquiries")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        AccountRecoveryInquiry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.orEmpty().sortedByDescending { it.updatedAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun inviteStaff(targetUser: UserProfile, email: String = ""): Result<Unit> {
        val founderEmail = auth.currentUser?.email.orEmpty().take(120)
        val payload = mapOf(
            "email" to email.trim().take(160),
            "displayName" to targetUser.displayName.ifBlank { "Staff" }.take(80),
            "username" to targetUser.username.ifBlank { "staff" }.take(40),
            "role" to "STAFF_SUPPORT",
            "canViewInquiries" to true,
            "canViewAnalytics" to true,
            "active" to true,
            "invitedBy" to founderEmail,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            staffCol.document(targetUser.userId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "panel_staff/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun removeStaff(userId: String): Result<Unit> {
        return try {
            staffCol.document(userId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, "panel_staff/$userId")
            Result.failure(e)
        }
    }

    suspend fun submitUserInquiry(
        profile: UserProfile,
        inquiryType: String,
        details: String,
        verificationProofNote: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val email = auth.currentUser?.email.orEmpty().take(160)
        val safeType = inquiryType.takeIf {
            it in listOf("LOGIN_PROBLEM", "DEACTIVATE", "DELETE_REQUEST", "REACTIVATE_REQUEST")
        } ?: "LOGIN_PROBLEM"
        val payload = mapOf(
            "userId" to uid,
            "userEmail" to email,
            "displayName" to profile.displayName.ifBlank { "Writer" }.take(80),
            "username" to profile.username.ifBlank { "writer" }.take(40),
            "inquiryType" to safeType,
            "details" to details.trim().ifBlank { "Account assistance requested." }.take(600),
            "verificationProofNote" to verificationProofNote.trim().take(300),
            "status" to "OPEN",
            "staffReply" to "",
            "handledByStaffName" to "",
            "founderNote" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            inquiriesCol.add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.CREATE, "account_recovery_inquiries")
            Result.failure(e)
        }
    }

    suspend fun staffReplyAndEscalate(
        inquiryId: String,
        staffName: String,
        replyText: String,
        escalateToFounder: Boolean
    ): Result<Unit> {
        val newStatus = if (escalateToFounder) "VERIFIED_FOR_FOUNDER" else "IN_REVIEW"
        return try {
            inquiriesCol.document(inquiryId).update(
                mapOf(
                    "staffReply" to replyText.trim().take(600),
                    "handledByStaffName" to staffName.ifBlank { "Staff" }.take(80),
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "account_recovery_inquiries/$inquiryId")
            Result.failure(e)
        }
    }

    /**
     * Founder-only final recovery action: reactivates a deactivated/suspended account
     * and marks the inquiry RESTORED.
     */
    suspend fun founderRestoreAccount(
        inquiry: AccountRecoveryInquiry,
        founderNote: String
    ): Result<Unit> {
        return try {
            db.collection("users").document(inquiry.userId).update(
                mapOf(
                    "suspended" to false,
                    "restricted" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            inquiriesCol.document(inquiry.id).update(
                mapOf(
                    "status" to "RESTORED",
                    "founderNote" to founderNote.trim().ifBlank { "Verified and reactivated by Founder." }.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "users/${inquiry.userId}")
            Result.failure(e)
        }
    }

    suspend fun founderCloseInquiry(inquiryId: String, note: String): Result<Unit> {
        return try {
            inquiriesCol.document(inquiryId).update(
                mapOf(
                    "status" to "CLOSED",
                    "founderNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "account_recovery_inquiries/$inquiryId")
            Result.failure(e)
        }
    }

    suspend fun deactivateMyAccount(profile: UserProfile, isDeleteRequest: Boolean, reason: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val type = if (isDeleteRequest) "DELETE_REQUEST" else "DEACTIVATE"
            val detailsText = reason.trim().ifBlank {
                if (isDeleteRequest) "User verified Gmail + PIN/Password and requested account deletion."
                else "User verified Gmail + PIN/Password and temporarily deactivated their account."
            }
            val inquiryRes = submitUserInquiry(
                profile = profile,
                inquiryType = type,
                details = detailsText,
                verificationProofNote = "Identity verified via Gmail + PIN/Password."
            )
            if (inquiryRes.isFailure) {
                return Result.failure(
                    inquiryRes.exceptionOrNull()
                        ?: IllegalStateException("Could not record your request. Please try again.")
                )
            }
            // Keep profile hidden/offline safely without destroying user data so user or Founder can restore.
            db.collection("users").document(uid).update(
                mapOf(
                    "publicAccount" to false,
                    "online" to false,
                    "activityStatus" to if (isDeleteRequest) "Pending Deletion" else "Deactivated",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun reactivateMyAccount(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "publicAccount" to true,
                    "online" to true,
                    "activityStatus" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }
}
