package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.auth.SecurityCrypto
import com.example.util.CelebrationNotifier
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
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

/**
 * Local-only store for Private Notes notification toggles and PBKDF2-hashed lock
 * supporting PIN (4–6 digits), Password (min 6 chars), or 3×3 Pattern (min 4 unique dots).
 * STRICT SECURITY: Never stores plaintext secrets.
 */
object NotePrivacyLockStore {
    private const val PREFS_NAME = "angelryn_private_notes_prefs"
    private const val MAX_LOCK_ATTEMPTS = 5
    private const val LOCKOUT_MS = 30_000L

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLockMode(context: Context, userId: String): NoteLockMode {
        val p = prefs(context)
        val hasSecret = !p.getString("pin_hash_$userId", null).isNullOrBlank() &&
            !p.getString("pin_salt_$userId", null).isNullOrBlank()
        if (!hasSecret) return NoteLockMode.NONE
        val rawMode = p.getString("lock_mode_$userId", NoteLockMode.PIN.name)
        val mode = NoteLockMode.fromRaw(rawMode)
        return if (mode == NoteLockMode.NONE) NoteLockMode.PIN else mode
    }

    fun hasPinLock(context: Context, userId: String): Boolean = getLockMode(context, userId) != NoteLockMode.NONE

    fun validateLockSecret(mode: NoteLockMode, secret: String): String? = when (mode) {
        NoteLockMode.NONE -> null
        NoteLockMode.PIN -> SecurityCrypto.validatePin(secret)
        NoteLockMode.PASSWORD -> if (secret.trim().length < 6) "Password must be at least 6 characters." else null
        NoteLockMode.PATTERN -> {
            val dots = secret.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 0..8 }.distinct()
            if (dots.size < 4) "Connect at least 4 different dots for your pattern." else null
        }
    }

    fun setLock(context: Context, userId: String, mode: NoteLockMode, secret: String): Result<Unit> {
        if (mode == NoteLockMode.NONE) {
            removePinLock(context, userId)
            return Result.success(Unit)
        }
        val normalized = if (mode == NoteLockMode.PASSWORD) secret.trim() else secret.trim()
        val err = validateLockSecret(mode, normalized)
        if (err != null) return Result.failure(IllegalArgumentException(err))
        val hashed = SecurityCrypto.hashSecret(normalized)
        prefs(context).edit()
            .putString("lock_mode_$userId", mode.name)
            .putString("pin_hash_$userId", hashed.hashHex)
            .putString("pin_salt_$userId", hashed.saltHex)
            .putInt("pin_fails_$userId", 0)
            .putLong("pin_lockout_$userId", 0L)
            .apply()
        return Result.success(Unit)
    }

    fun setPinLock(context: Context, userId: String, pin: String): Result<Unit> =
        setLock(context, userId, NoteLockMode.PIN, pin)

    fun removePinLock(context: Context, userId: String) {
        prefs(context).edit()
            .remove("lock_mode_$userId")
            .remove("pin_hash_$userId")
            .remove("pin_salt_$userId")
            .remove("pin_fails_$userId")
            .remove("pin_lockout_$userId")
            .apply()
    }

    fun resetLockAfterGoogleVerify(context: Context, userId: String) = removePinLock(context, userId)

    sealed interface PinVerifyOutcome {
        data object Success : PinVerifyOutcome
        data class Wrong(val remainingAttempts: Int) : PinVerifyOutcome
        data class LockedOut(val remainingSeconds: Long) : PinVerifyOutcome
    }

    fun verifyPin(context: Context, userId: String, candidate: String): PinVerifyOutcome {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val lockedUntil = p.getLong("pin_lockout_$userId", 0L)
        if (lockedUntil > now) {
            return PinVerifyOutcome.LockedOut(((lockedUntil - now) / 1000L).coerceAtLeast(1L))
        }
        val hash = p.getString("pin_hash_$userId", "").orEmpty()
        val salt = p.getString("pin_salt_$userId", "").orEmpty()
        if (SecurityCrypto.verifySecret(candidate.trim(), hash, salt)) {
            p.edit().putInt("pin_fails_$userId", 0).putLong("pin_lockout_$userId", 0L).apply()
            return PinVerifyOutcome.Success
        }
        val fails = p.getInt("pin_fails_$userId", 0) + 1
        return if (fails >= MAX_LOCK_ATTEMPTS) {
            p.edit().putInt("pin_fails_$userId", 0).putLong("pin_lockout_$userId", now + LOCKOUT_MS).apply()
            PinVerifyOutcome.LockedOut(LOCKOUT_MS / 1000L)
        } else {
            p.edit().putInt("pin_fails_$userId", fails).apply()
            PinVerifyOutcome.Wrong(MAX_LOCK_ATTEMPTS - fails)
        }
    }

    fun loadNotifPrefs(context: Context, userId: String): NoteNotificationPrefs {
        val p = prefs(context)
        return NoteNotificationPrefs(
            notifyShareReceived = p.getBoolean("n_share_$userId", true),
            notifyNoteViewed = p.getBoolean("n_view_$userId", true),
            notifyReminders = p.getBoolean("n_rem_$userId", true),
            notifyReactions = p.getBoolean("n_react_$userId", true),
            notifyReplies = p.getBoolean("n_reply_$userId", true),
            notifyFormResponses = p.getBoolean("n_form_$userId", true)
        )
    }

    fun saveNotifPrefs(context: Context, userId: String, np: NoteNotificationPrefs) {
        prefs(context).edit()
            .putBoolean("n_share_$userId", np.notifyShareReceived)
            .putBoolean("n_view_$userId", np.notifyNoteViewed)
            .putBoolean("n_rem_$userId", np.notifyReminders)
            .putBoolean("n_react_$userId", np.notifyReactions)
            .putBoolean("n_reply_$userId", np.notifyReplies)
            .putBoolean("n_form_$userId", np.notifyFormResponses)
            .apply()
    }
}

class PrivateNotesRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in to access Private Notes.")

    private fun notesCol(uid: String) =
        db.collection("users").document(uid).collection("private_notes")

    private fun collectionsCol(uid: String) =
        db.collection("users").document(uid).collection("note_collections")

    private fun activityCol(uid: String) =
        db.collection("users").document(uid).collection("note_activity")

    private fun sharedCol() = db.collection("shared_notes")
    private fun formsCol() = db.collection("note_forms")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fs == null && error is CancellationException) throw error
            val ex = fs ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    fun observeMyNotes(): Flow<List<PrivateNote>> = flow {
        val uid = requireUid()
        emitAll(
            notesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(PrivateNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<PrivateNote> { it.isPinned }
                                .thenByDescending { it.updatedAtMs.takeIf { ms -> ms > 0L } ?: ((it.updatedAt?.seconds ?: 0L) * 1000L) }
                        )
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/private_notes", uid)
        )
    }

    fun observeMyCollections(): Flow<List<NoteCollection>> = flow {
        val uid = requireUid()
        emitAll(
            collectionsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(NoteCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/note_collections", uid)
        )
    }

    fun observeNotesSharedByMe(): Flow<List<SharedNote>> = flow {
        val uid = requireUid()
        emitAll(
            sharedCol().whereEqualTo("ownerId", uid).snapshots()
                .map { snap ->
                    snap.toObjects(SharedNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "shared_notes", uid)
        )
    }

    fun observeNotesSharedWithMe(): Flow<List<SharedNote>> = flow {
        val uid = requireUid()
        emitAll(
            sharedCol().whereArrayContains("recipientIds", uid).snapshots()
                .map { snap ->
                    snap.toObjects(SharedNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.revoked && it.ownerId != uid }
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "shared_notes", uid)
        )
    }

    fun observeSharedNoteReplies(shareId: String): Flow<List<SharedNoteReply>> = flow {
        val uid = requireUid()
        emitAll(
            sharedCol().document(shareId).collection("replies").snapshots()
                .map { snap ->
                    snap.toObjects(SharedNoteReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "shared_notes/$shareId/replies", uid)
        )
    }

    fun observeNoteActivity(): Flow<List<NoteActivityLog>> = flow {
        val uid = requireUid()
        emitAll(
            activityCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(NoteActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAtMs.takeIf { ms -> ms > 0L } ?: ((it.createdAt?.seconds ?: 0L) * 1000L) }
                        .take(80)
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/note_activity", uid)
        )
    }

    fun observeMyForms(): Flow<List<NoteForm>> = flow {
        val uid = requireUid()
        emitAll(
            formsCol().whereEqualTo("ownerId", uid).snapshots()
                .map { snap ->
                    snap.toObjects(NoteForm::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAtMs.takeIf { ms -> ms > 0L } ?: it.createdAtMs }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "note_forms", uid)
        )
    }

    fun observeFormResponses(formId: String): Flow<List<NoteFormResponse>> = flow {
        val uid = requireUid()
        emitAll(
            formsCol().document(formId).collection("responses").snapshots()
                .map { snap ->
                    snap.toObjects(NoteFormResponse::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.submittedAtMs.takeIf { ms -> ms > 0L } ?: ((it.createdAt?.seconds ?: 0L) * 1000L) }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "note_forms/$formId/responses", uid)
        )
    }

    suspend fun fetchFormById(formId: String): Result<NoteForm> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val doc = formsCol().document(formId).get().await()
            val form = doc.toObject(NoteForm::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("This Note Form was deleted or is unavailable."))
            Result.success(form)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "note_forms/$formId")
            Result.failure(e)
        }
    }

    private fun serializeChecklist(items: List<NoteChecklistItem>): List<Map<String, Any>> =
        items.filter { it.text.isNotBlank() }.take(50).map { item ->
            mapOf(
                "id" to item.id.ifBlank { UUID.randomUUID().toString().take(8) },
                "text" to item.text.trim().take(200),
                "checked" to item.checked
            )
        }

    suspend fun saveNote(note: PrivateNote, isNew: Boolean): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val template = NoteTemplateType.fromRaw(note.templateType)
        val cleanChecklist = note.checklistItems.filter { it.text.isNotBlank() }.take(50)
        val err = validatePrivateNoteInput(note.title, note.body, template.name, cleanChecklist.isNotEmpty())
        if (err != null) return Result.failure(IllegalArgumentException(err))
        val noteId = note.id.ifBlank { "pn_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val nowMs = System.currentTimeMillis()
        val displayName = displayTitleOrSnippet(note.title, note.body, "Note")
        return try {
            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "title" to note.title.trim().take(160),
                "body" to note.body.trim().take(template.maxBodyChars),
                "templateType" to template.name,
                "checklistItems" to serializeChecklist(cleanChecklist),
                "colorKey" to NoteColorPreset.fromRaw(note.colorKey).name,
                "customColorHex" to note.customColorHex.trim().take(12),
                "fontStyle" to NoteFontStyle.fromRaw(note.fontStyle).name,
                "paperTexture" to NotePaperTexture.fromRaw(note.paperTexture).name,
                "borderStyle" to NoteBorderStyle.fromRaw(note.borderStyle).name,
                "shadowLevel" to note.shadowLevel.coerceIn(0, 4),
                "textSizeSp" to note.textSizeSp.coerceIn(11f, 34f),
                "textOffsetX" to note.textOffsetX.coerceIn(-260f, 260f),
                "textOffsetY" to note.textOffsetY.coerceIn(-260f, 260f),
                "stickers" to note.stickers.filter { it.isNotBlank() }.take(12),
                "emoji" to note.emoji.take(16),
                "noteDateLabel" to note.noteDateLabel.trim().take(40),
                "imageData" to note.imageData?.take(220_000),
                "isDraft" to note.isDraft,
                "isPinned" to note.isPinned,
                "isArchived" to note.isArchived,
                "isDeleted" to note.isDeleted,
                "privacy" to NotePrivacy.fromRaw(note.privacy).name,
                "trackerType" to NoteTrackerType.fromRaw(note.trackerType).name,
                "mood" to NoteMood.fromRaw(note.mood).name,
                "ideaStatus" to NoteIdeaStatus.fromRaw(note.ideaStatus).name,
                "goalTargetDateMs" to note.goalTargetDateMs.coerceAtLeast(0L),
                "goalProgress" to note.goalProgress.coerceIn(0, 100),
                "readingQuote" to note.readingQuote.trim().take(600),
                "readingReflection" to note.readingReflection.trim().take(1200),
                "collectionId" to note.collectionId.ifBlank { "my_thoughts" }.take(64),
                "collectionName" to note.collectionName.ifBlank { "My Thoughts" }.take(60),
                "calendarDateMs" to note.calendarDateMs.coerceAtLeast(0L),
                "reminderAtMs" to note.reminderAtMs.coerceAtLeast(0L),
                "reminderTitle" to note.reminderTitle.trim().take(120),
                "reminderCompleted" to note.reminderCompleted,
                "allowRecipientCopy" to note.allowRecipientCopy,
                "trackViews" to note.trackViews,
                "publishedPostId" to note.publishedPostId.take(128),
                "publishedStoryId" to note.publishedStoryId.take(128),
                "lastSharedAtMs" to note.lastSharedAtMs.coerceAtLeast(0L),
                "archivedAtMs" to note.archivedAtMs.coerceAtLeast(0L),
                "deletedAtMs" to note.deletedAtMs.coerceAtLeast(0L),
                "updatedAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew || note.createdAtMs <= 0L) {
                payload["createdAtMs"] = nowMs
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            // Use merge so edits never fail if a document was created offline or slightly earlier
            notesCol(uid).document(noteId).set(payload.filterValues { it != null }, SetOptions.merge()).await()
            logActivity(
                uid, noteId, displayName,
                if (isNew) "CREATED" else "EDITED",
                if (note.isDraft) "Saved as draft" else if (isNew) "Created note" else "Updated note"
            )
            Result.success(noteId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, "users/$uid/private_notes/$noteId")
            Result.failure(e)
        }
    }

    suspend fun togglePin(note: PrivateNote): Result<Unit> = updateNoteFlags(
        note = note,
        updates = mapOf("isPinned" to !note.isPinned),
        action = if (!note.isPinned) "PINNED" else "UNPINNED",
        detail = if (!note.isPinned) "Pinned to wall" else "Unpinned"
    )

    suspend fun moveNoteToFolder(note: PrivateNote, folderId: String, folderName: String): Result<Unit> = updateNoteFlags(
        note = note,
        updates = mapOf("collectionId" to folderId.take(64), "collectionName" to folderName.take(60)),
        action = "MOVED",
        detail = "Moved to folder $folderName"
    )

    suspend fun toggleChecklistItem(note: PrivateNote, itemId: String): Result<Unit> {
        val next = note.checklistItems.map { if (it.id == itemId) it.copy(checked = !it.checked) else it }
        return updateNoteFlags(
            note = note,
            updates = mapOf("checklistItems" to serializeChecklist(next)),
            action = "CHECKLIST",
            detail = "Updated checklist item"
        )
    }

    suspend fun archiveNote(note: PrivateNote): Result<Unit> = updateNoteFlags(
        note = note,
        updates = mapOf("isArchived" to true, "isDeleted" to false, "isPinned" to false, "archivedAtMs" to System.currentTimeMillis()),
        action = "ARCHIVED",
        detail = "Moved to archive"
    )

    suspend fun restoreNote(note: PrivateNote): Result<Unit> = updateNoteFlags(
        note = note,
        updates = mapOf("isArchived" to false, "isDeleted" to false, "archivedAtMs" to 0L, "deletedAtMs" to 0L),
        action = "RESTORED",
        detail = "Restored to notebook"
    )

    suspend fun softDeleteNote(note: PrivateNote): Result<Unit> = updateNoteFlags(
        note = note,
        updates = mapOf("isDeleted" to true, "isPinned" to false, "deletedAtMs" to System.currentTimeMillis()),
        action = "DELETED",
        detail = "Moved to Trash"
    )

    suspend fun markReminderCompleted(note: PrivateNote, completed: Boolean): Result<Unit> = updateNoteFlags(
        note = note,
        updates = mapOf("reminderCompleted" to completed),
        action = "REMINDER",
        detail = if (completed) "Reminder marked done" else "Reminder reopened"
    )

    suspend fun markPublishedPost(note: PrivateNote, postId: String): Result<Unit> = updateNoteFlags(
        note = note,
        updates = mapOf("publishedPostId" to postId, "privacy" to NotePrivacy.PUBLIC.name),
        action = "POSTED_FEED",
        detail = "Posted note to News Feed"
    )

    suspend fun markPublishedStory(note: PrivateNote): Result<Unit> = updateNoteFlags(
        note = note,
        updates = mapOf("publishedStoryId" to "story_${System.currentTimeMillis()}", "privacy" to NotePrivacy.PUBLIC.name),
        action = "POSTED_STORY",
        detail = "Shared note to Story"
    )

    private suspend fun updateNoteFlags(
        note: PrivateNote,
        updates: Map<String, Any?>,
        action: String,
        detail: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (note.id.isBlank()) return Result.failure(IllegalArgumentException("Note ID is missing. Please refresh and try again."))
        return try {
            val payload = updates.toMutableMap()
            payload["ownerId"] = uid
            payload["updatedAtMs"] = System.currentTimeMillis()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            notesCol(uid).document(note.id).set(payload, SetOptions.merge()).await()
            logActivity(uid, note.id, displayTitleOrSnippet(note.title, note.body, "Note"), action, detail)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/private_notes/${note.id}")
            Result.failure(e)
        }
    }

    suspend fun permanentlyDeleteNote(note: PrivateNote): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (note.id.isBlank()) return Result.failure(IllegalArgumentException("Note ID is missing."))
        return try {
            notesCol(uid).document(note.id).delete().await()
            logActivity(uid, note.id, displayTitleOrSnippet(note.title, note.body, "Note"), "DELETED", "Permanently deleted")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/private_notes/${note.id}")
            Result.failure(e)
        }
    }

    suspend fun purgeExpiredTrashNotes(notes: List<PrivateNote>): Int {
        val uid = auth.currentUser?.uid ?: return 0
        val now = System.currentTimeMillis()
        val expired = notes.filter { it.isDeleted && it.id.isNotBlank() && isTrashExpired(it.deletedAtMs, now) }
        var removed = 0
        expired.forEach { note ->
            runCatching {
                notesCol(uid).document(note.id).delete().await()
                removed += 1
            }
        }
        return removed
    }

    suspend fun createCollection(name: String, emoji: String, colorKey: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = name.trim().take(48)
        if (clean.length < 2) return Result.failure(IllegalArgumentException("Folder name must be at least 2 characters."))
        val colId = "col_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return try {
            collectionsCol(uid).document(colId).set(
                mapOf(
                    "ownerId" to uid,
                    "name" to clean,
                    "emoji" to emoji.ifBlank { "📁" }.take(8),
                    "colorKey" to NoteColorPreset.fromRaw(colorKey).name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(colId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/note_collections/$colId")
            Result.failure(e)
        }
    }

    suspend fun renameCollection(
        colId: String,
        newName: String,
        newEmoji: String,
        newColorKey: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = newName.trim().take(48)
        if (colId.isBlank()) return Result.failure(IllegalArgumentException("Folder ID is missing."))
        if (clean.length < 2) return Result.failure(IllegalArgumentException("Folder name must be at least 2 characters."))
        return try {
            collectionsCol(uid).document(colId).set(
                mapOf(
                    "ownerId" to uid,
                    "name" to clean,
                    "emoji" to newEmoji.ifBlank { "📁" }.take(8),
                    "colorKey" to NoteColorPreset.fromRaw(newColorKey).name
                ),
                SetOptions.merge()
            ).await()
            // Keep collectionName synced on all notes inside this folder
            runCatching {
                val snap = notesCol(uid).whereEqualTo("collectionId", colId).get().await()
                val now = System.currentTimeMillis()
                snap.documents.forEach { doc ->
                    doc.reference.set(
                        mapOf(
                            "ownerId" to uid,
                            "collectionName" to clean,
                            "updatedAtMs" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/note_collections/$colId")
            Result.failure(e)
        }
    }

    suspend fun deleteCollection(colId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (colId.isBlank()) return Result.failure(IllegalArgumentException("Folder ID is missing."))
        return try {
            // Reassign notes in this folder back to My Thoughts so none become orphaned
            runCatching {
                val snap = notesCol(uid).whereEqualTo("collectionId", colId).get().await()
                val now = System.currentTimeMillis()
                snap.documents.forEach { doc ->
                    doc.reference.set(
                        mapOf(
                            "ownerId" to uid,
                            "collectionId" to "my_thoughts",
                            "collectionName" to "My Thoughts",
                            "updatedAtMs" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    ).await()
                }
            }
            collectionsCol(uid).document(colId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/note_collections/$colId")
            Result.failure(e)
        }
    }

    suspend fun shareNoteWithFriends(
        note: PrivateNote,
        owner: UserProfile,
        recipients: List<UserProfile>,
        editorIds: List<String>,
        allowCopy: Boolean,
        trackViews: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUsers = recipients.filter { it.userId.isNotBlank() && it.userId != uid }.distinctBy { it.userId }.take(50)
        if (targetUsers.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one friend to share with."))
        }
        val shareId = "sn_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val nowMs = System.currentTimeMillis()
        val label = displayTitleOrSnippet(note.title, note.body, "Note")
        return try {
            val recipientIds = targetUsers.map { it.userId }
            val allowedEditors = editorIds.filter { it in recipientIds }.distinct()
            val recipientNames = targetUsers.associate { it.userId to it.displayName.ifBlank { it.username.ifBlank { "Friend" } }.take(60) }
            val privacyMode = if (targetUsers.size == 1) NotePrivacy.SHARE_FRIEND.name else NotePrivacy.SELECTED_FRIENDS.name
            val payload = hashMapOf<String, Any?>(
                "originalNoteId" to note.id,
                "ownerId" to uid,
                "ownerName" to owner.displayName.ifBlank { "ANGELRYN Poet" }.take(80),
                "ownerUsername" to owner.username.ifBlank { "poet" }.take(40),
                "ownerAvatarKey" to owner.avatarKey.ifBlank { "quill_navy" }.take(60),
                "ownerAvatarData" to owner.avatarData?.take(180_000),
                "recipientIds" to recipientIds,
                "recipientNames" to recipientNames,
                "editorIds" to allowedEditors,
                "lastEditedById" to uid,
                "lastEditedByName" to owner.displayName.ifBlank { "Owner" }.take(80),
                "title" to note.title.trim().take(160),
                "body" to note.body.trim().take(50_000),
                "templateType" to NoteTemplateType.fromRaw(note.templateType).name,
                "checklistItems" to serializeChecklist(note.checklistItems),
                "colorKey" to NoteColorPreset.fromRaw(note.colorKey).name,
                "customColorHex" to note.customColorHex.trim().take(12),
                "fontStyle" to NoteFontStyle.fromRaw(note.fontStyle).name,
                "paperTexture" to NotePaperTexture.fromRaw(note.paperTexture).name,
                "borderStyle" to NoteBorderStyle.fromRaw(note.borderStyle).name,
                "shadowLevel" to note.shadowLevel.coerceIn(0, 4),
                "textSizeSp" to note.textSizeSp.coerceIn(11f, 34f),
                "textOffsetX" to note.textOffsetX.coerceIn(-260f, 260f),
                "textOffsetY" to note.textOffsetY.coerceIn(-260f, 260f),
                "stickers" to note.stickers.take(12),
                "emoji" to note.emoji.take(16),
                "noteDateLabel" to note.noteDateLabel.take(40),
                "imageData" to note.imageData?.take(220_000),
                "mood" to NoteMood.fromRaw(note.mood).name,
                "trackerType" to NoteTrackerType.fromRaw(note.trackerType).name,
                "allowRecipientCopy" to allowCopy,
                "trackViews" to trackViews,
                "revoked" to false,
                "reactions" to emptyMap<String, String>(),
                "viewedBy" to emptyMap<String, Long>(),
                "viewerNames" to emptyMap<String, String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            sharedCol().document(shareId).set(payload.filterValues { it != null }).await()
            if (note.id.isNotBlank()) {
                notesCol(uid).document(note.id).set(
                    mapOf(
                        "ownerId" to uid,
                        "privacy" to privacyMode,
                        "lastSharedAtMs" to nowMs,
                        "allowRecipientCopy" to allowCopy,
                        "trackViews" to trackViews,
                        "updatedAtMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
            logActivity(uid, note.id, label, "SHARED", "Shared with ${targetUsers.size} friend(s) (${allowedEditors.size} can edit)")
            targetUsers.forEach { friend ->
                val perm = if (friend.userId in allowedEditors) " (you can edit)" else " (view-only)"
                sendNoteNotification(
                    recipientId = friend.userId,
                    actor = owner,
                    type = NotificationType.NOTE_SHARE,
                    message = "shared a private note$perm: \"${label.take(60)}\"",
                    targetId = shareId
                )
            }
            Result.success(shareId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shared_notes/$shareId")
            Result.failure(e)
        }
    }

    suspend fun toggleRecipientEditPermission(share: SharedNote, recipientUid: String, canEdit: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (share.ownerId != uid) return Result.failure(SecurityException("Only the owner can change edit permissions."))
        val nextEditors = share.editorIds.toMutableList()
        if (canEdit && recipientUid !in nextEditors && recipientUid in share.recipientIds) {
            nextEditors.add(recipientUid)
        } else if (!canEdit) {
            nextEditors.remove(recipientUid)
        }
        return try {
            sharedCol().document(share.id).update(
                mapOf("editorIds" to nextEditors, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_notes/${share.id}")
            Result.failure(e)
        }
    }

    suspend fun updateSharedNoteContent(
        share: SharedNote,
        editor: UserProfile,
        title: String,
        body: String,
        checklistItems: List<NoteChecklistItem>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!share.canUserEditContent(uid)) {
            return Result.failure(SecurityException("You have view-only access to this note."))
        }
        return try {
            sharedCol().document(share.id).update(
                mapOf(
                    "title" to title.trim().take(160),
                    "body" to body.trim().take(50_000),
                    "checklistItems" to serializeChecklist(checklistItems),
                    "lastEditedById" to uid,
                    "lastEditedByName" to editor.displayName.ifBlank { editor.username.ifBlank { "Collaborator" } }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_notes/${share.id}")
            Result.failure(e)
        }
    }

    suspend fun syncOwnerUpdateToShare(share: SharedNote, updatedNote: PrivateNote): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (share.ownerId != uid) return Result.failure(SecurityException("Only the owner can sync this shared note."))
        return try {
            sharedCol().document(share.id).update(
                mapOf(
                    "title" to updatedNote.title.trim().take(160),
                    "body" to updatedNote.body.trim().take(50_000),
                    "checklistItems" to serializeChecklist(updatedNote.checklistItems),
                    "colorKey" to NoteColorPreset.fromRaw(updatedNote.colorKey).name,
                    "customColorHex" to updatedNote.customColorHex.trim().take(12),
                    "fontStyle" to NoteFontStyle.fromRaw(updatedNote.fontStyle).name,
                    "paperTexture" to NotePaperTexture.fromRaw(updatedNote.paperTexture).name,
                    "borderStyle" to NoteBorderStyle.fromRaw(updatedNote.borderStyle).name,
                    "stickers" to updatedNote.stickers.take(12),
                    "emoji" to updatedNote.emoji.take(16),
                    "mood" to NoteMood.fromRaw(updatedNote.mood).name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_notes/${share.id}")
            Result.failure(e)
        }
    }

    suspend fun revokeShareAccess(share: SharedNote): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (share.ownerId != uid) return Result.failure(SecurityException("Only the owner can revoke access."))
        return try {
            sharedCol().document(share.id).update(
                mapOf("revoked" to true, "editorIds" to emptyList<String>(), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logActivity(uid, share.originalNoteId, displayTitleOrSnippet(share.title, share.body, "Shared Note"), "REVOKED", "Revoked access")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_notes/${share.id}")
            Result.failure(e)
        }
    }

    suspend fun removeRecipient(share: SharedNote, recipientUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (share.ownerId != uid) return Result.failure(SecurityException("Only the owner can remove recipients."))
        val remaining = share.recipientIds.filterNot { it == recipientUid }
        val updatedNames = share.recipientNames.filterKeys { it != recipientUid }
        val nextEditors = share.editorIds.filterNot { it == recipientUid }
        return try {
            sharedCol().document(share.id).update(
                mapOf(
                    "recipientIds" to remaining,
                    "recipientNames" to updatedNames,
                    "editorIds" to nextEditors,
                    "revoked" to remaining.isEmpty(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_notes/${share.id}")
            Result.failure(e)
        }
    }

    suspend fun recordSharedNoteView(share: SharedNote, viewer: UserProfile, context: Context): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == share.ownerId || !share.trackViews || share.revoked) return Result.success(Unit)
        if (uid !in share.recipientIds) return Result.success(Unit)
        val alreadyViewed = share.viewedBy.containsKey(uid)
        val nowMs = System.currentTimeMillis()
        val nextViewed = share.viewedBy.toMutableMap().apply { put(uid, nowMs) }
        val nextNames = share.viewerNames.toMutableMap().apply {
            put(uid, viewer.displayName.ifBlank { viewer.username.ifBlank { "Friend" } }.take(60))
        }
        return try {
            sharedCol().document(share.id).update(
                mapOf("viewedBy" to nextViewed, "viewerNames" to nextNames, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (!alreadyViewed) {
                sendNoteNotification(
                    recipientId = share.ownerId,
                    actor = viewer,
                    type = NotificationType.NOTE_SHARE,
                    message = "opened your shared note \"${displayTitleOrSnippet(share.title, share.body, "Note").take(50)}\"",
                    targetId = share.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun reactToSharedNote(share: SharedNote, reactor: UserProfile, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (share.revoked) return Result.failure(IllegalStateException("This shared note is no longer available."))
        val nextReactions = share.reactions.toMutableMap()
        val removed = nextReactions[uid] == emoji
        if (removed) nextReactions.remove(uid) else nextReactions[uid] = emoji.take(12)
        return try {
            sharedCol().document(share.id).update(
                mapOf("reactions" to nextReactions, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (!removed && share.ownerId != uid) {
                sendNoteNotification(
                    recipientId = share.ownerId,
                    actor = reactor,
                    type = NotificationType.NOTE_SHARE,
                    message = "reacted $emoji to your shared note \"${displayTitleOrSnippet(share.title, share.body, "Note").take(50)}\"",
                    targetId = share.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shared_notes/${share.id}")
            Result.failure(e)
        }
    }

    suspend fun sendSharedNoteReply(share: SharedNote, sender: UserProfile, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = text.trim().take(500)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Write a reply first."))
        if (share.revoked) return Result.failure(IllegalStateException("Access to this shared note has been revoked."))
        val replyId = "snr_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        return try {
            sharedCol().document(share.id).collection("replies").document(replyId).set(
                mapOf(
                    "shareId" to share.id,
                    "senderId" to uid,
                    "senderName" to sender.displayName.ifBlank { "Poet" }.take(80),
                    "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (share.ownerId != uid) {
                sendNoteNotification(
                    recipientId = share.ownerId,
                    actor = sender,
                    type = NotificationType.NOTE_SHARE,
                    message = "replied to your shared note: \"${clean.take(60)}\"",
                    targetId = share.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shared_notes/${share.id}/replies/$replyId")
            Result.failure(e)
        }
    }

    suspend fun saveCopyOfSharedNote(share: SharedNote): Result<String> {
        if (!share.allowRecipientCopy) {
            return Result.failure(SecurityException("The owner disabled saving copies of this note."))
        }
        val copy = PrivateNote(
            title = share.title.trim(),
            body = "${share.body}\n\n— Shared by ${share.ownerName} (@${share.ownerUsername})",
            templateType = share.templateType,
            checklistItems = share.checklistItems,
            colorKey = share.colorKey,
            customColorHex = share.customColorHex,
            fontStyle = share.fontStyle,
            paperTexture = share.paperTexture,
            borderStyle = share.borderStyle,
            shadowLevel = share.shadowLevel,
            textSizeSp = share.textSizeSp,
            stickers = share.stickers,
            emoji = share.emoji,
            noteDateLabel = share.noteDateLabel,
            imageData = share.imageData,
            mood = share.mood,
            trackerType = share.trackerType,
            privacy = NotePrivacy.ONLY_ME.name,
            collectionId = "my_thoughts",
            collectionName = "My Thoughts"
        )
        return saveNote(copy, isNew = true)
    }

    // ==================== GOOGLE FORM-STYLE NOTE FORMS ====================

    suspend fun saveForm(form: NoteForm, owner: UserProfile, isNew: Boolean): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = form.title.trim().take(160)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Give your form a title."))
        val cleanQuestions = form.questions.filter { it.prompt.isNotBlank() }.take(30)
        if (cleanQuestions.isEmpty()) return Result.failure(IllegalArgumentException("Add at least 1 question."))
        val formId = form.id.ifBlank { "nf_${UUID.randomUUID().toString().replace("-", "").take(14)}" }
        val nowMs = System.currentTimeMillis()
        val serializedQ = cleanQuestions.map { q ->
            val safeMin = q.minValue.coerceIn(0, 999)
            val safeMax = q.maxValue.coerceAtLeast(safeMin + 1).coerceAtMost(1000)
            mapOf(
                "id" to q.id.ifBlank { "q_${UUID.randomUUID().toString().take(6)}" },
                "prompt" to q.prompt.trim().take(240),
                "type" to NoteFormQuestionType.fromRaw(q.type).name,
                "options" to q.options.map { it.trim().take(100) }.filter { it.isNotBlank() }.take(12),
                "required" to q.required,
                "minValue" to safeMin,
                "maxValue" to safeMax
            )
        }
        return try {
            val payload = hashMapOf<String, Any?>(
                "ownerId" to uid,
                "ownerName" to owner.displayName.ifBlank { "ANGELRYN Poet" }.take(80),
                "ownerUsername" to owner.username.ifBlank { "poet" }.take(40),
                "title" to cleanTitle,
                "description" to form.description.trim().take(500),
                "colorKey" to NoteColorPreset.fromRaw(form.colorKey).name,
                "folderName" to form.folderName.ifBlank { "Form Responses" }.take(60),
                "questions" to serializedQ,
                "acceptingResponses" to form.acceptingResponses,
                "updatedAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew || form.createdAtMs <= 0L) {
                payload["responseCount"] = 0L
                payload["createdAtMs"] = nowMs
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            formsCol().document(formId).set(payload, SetOptions.merge()).await()
            logActivity(uid, formId, cleanTitle, if (isNew) "FORM_CREATED" else "FORM_EDITED", "Form with ${cleanQuestions.size} question(s)")
            Result.success(formId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, "note_forms/$formId")
            Result.failure(e)
        }
    }

    suspend fun toggleFormAccepting(formId: String, accepting: Boolean): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            formsCol().document(formId).update(
                mapOf("acceptingResponses" to accepting, "updatedAtMs" to System.currentTimeMillis(), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "note_forms/$formId")
            Result.failure(e)
        }
    }

    suspend fun deleteForm(formId: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            formsCol().document(formId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "note_forms/$formId")
            Result.failure(e)
        }
    }

    suspend fun submitFormResponse(
        form: NoteForm,
        responder: UserProfile,
        answers: Map<String, String>
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!form.acceptingResponses) {
            return Result.failure(IllegalStateException("This form is no longer accepting responses."))
        }
        val missing = form.questions.firstOrNull { it.required && answers[it.id].isNullOrBlank() }
        if (missing != null) {
            return Result.failure(IllegalArgumentException("Please answer: \"${missing.prompt}\""))
        }
        val respId = "nr_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val nowMs = System.currentTimeMillis()
        val sanitizedAnswers = answers.mapValues { (_, v) -> v.trim().take(2000) }
        return try {
            formsCol().document(form.id).collection("responses").document(respId).set(
                mapOf(
                    "formId" to form.id,
                    "respondentId" to uid,
                    "respondentName" to responder.displayName.ifBlank { "Poet" }.take(80),
                    "respondentUsername" to responder.username.ifBlank { "poet" }.take(40),
                    "respondentAvatarKey" to responder.avatarKey.ifBlank { "quill_navy" }.take(60),
                    "answers" to sanitizedAnswers,
                    "checked" to false,
                    "ownerNote" to "",
                    "submittedAtMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                formsCol().document(form.id).update(
                    mapOf("responseCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            if (form.ownerId != uid) {
                sendNoteNotification(
                    recipientId = form.ownerId,
                    actor = responder,
                    type = NotificationType.NOTE_FORM,
                    message = "answered your form \"${form.title.take(60)}\"",
                    targetId = form.id
                )
            }
            Result.success(respId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "note_forms/${form.id}/responses/$respId")
            Result.failure(e)
        }
    }

    suspend fun markFormResponseChecked(formId: String, respId: String, checked: Boolean, ownerNote: String): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            formsCol().document(formId).collection("responses").document(respId).update(
                mapOf("checked" to checked, "ownerNote" to ownerNote.trim().take(300))
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "note_forms/$formId/responses/$respId")
            Result.failure(e)
        }
    }

    private suspend fun logActivity(uid: String, noteId: String, title: String, action: String, detail: String) {
        runCatching {
            val logId = "na_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            activityCol(uid).document(logId).set(
                mapOf(
                    "ownerId" to uid,
                    "noteId" to noteId.take(128),
                    "noteTitle" to title.take(100),
                    "action" to action.take(30),
                    "detail" to detail.take(160),
                    "createdAtMs" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun sendNoteNotification(
        recipientId: String,
        actor: UserProfile,
        type: NotificationType,
        message: String,
        targetId: String
    ) {
        val actorUid = auth.currentUser?.uid ?: actor.userId
        if (recipientId.isBlank() || actorUid.isBlank() || recipientId == actorUid) return
        runCatching {
            val notifId = "nt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("users").document(recipientId)
                .collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "recipientId" to recipientId,
                        "actorId" to actorUid,
                        "actorName" to actor.displayName.ifBlank { "Poet" }.take(80),
                        "actorUsername" to actor.username.take(40),
                        "actorAvatarKey" to actor.avatarKey.ifBlank { "quill_navy" }.take(60),
                        "type" to type.name,
                        "message" to message.take(280),
                        "targetId" to targetId.take(128),
                        "secondaryTargetId" to "",
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    fun checkDueRemindersAndNotify(context: Context, userId: String, notes: List<PrivateNote>) {
        val np = NotePrivacyLockStore.loadNotifPrefs(context, userId)
        if (!np.notifyReminders) return
        val now = System.currentTimeMillis()
        notes.filter {
            !it.isDeleted && !it.isArchived && !it.reminderCompleted &&
                it.reminderAtMs in 1L..now
        }.take(3).forEach { due ->
            val label = due.reminderTitle.ifBlank { displayTitleOrSnippet(due.title, due.body, "Reminder") }
            CelebrationNotifier.notifyOnce(
                context = context,
                dedupKey = "note_rem_${due.id}_${due.reminderAtMs / 60_000L}",
                title = "⏰ $label",
                message = due.body.take(140).ifBlank { "Open Private Notes to review your reminder." },
                notificationId = 9400 + (due.id.hashCode() and 0xFF)
            )
        }
    }
}
