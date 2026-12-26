package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NoteActivityLog
import com.example.data.NoteAiAction
import com.example.data.NoteAiSuggestion
import com.example.data.NoteChecklistItem
import com.example.data.NoteCollection
import com.example.data.NoteColorPreset
import com.example.data.NoteForm
import com.example.data.NoteFormQuestion
import com.example.data.NoteFormQuestionType
import com.example.data.NoteFormResponse
import com.example.data.NoteLockMode
import com.example.data.NoteMood
import com.example.data.NotePrivacy
import com.example.data.NoteTemplateType
import com.example.data.isAgePrompt
import com.example.data.isBirthdayPrompt
import com.example.data.NoteNotificationPrefs
import com.example.data.NotePrivacyLockStore
import com.example.data.PrivateNote
import com.example.data.PrivateNotesAiHelper
import com.example.data.PrivateNotesRepository
import com.example.data.SharedNote
import com.example.data.SharedNoteReply
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface NoteAiUiState {
    data object Idle : NoteAiUiState
    data object Loading : NoteAiUiState
    data class Ready(val suggestion: NoteAiSuggestion) : NoteAiUiState
    data class Error(val message: String) : NoteAiUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class PrivateNotesViewModel(
    private val repo: PrivateNotesRepository,
    private val aiHelper: PrivateNotesAiHelper,
    val currentUserId: String
) : ViewModel() {

    private val _selectedShareId = MutableStateFlow<String?>(null)
    private val _selectedFormId = MutableStateFlow<String?>(null)
    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _aiState = MutableStateFlow<NoteAiUiState>(NoteAiUiState.Idle)
    val aiState: StateFlow<NoteAiUiState> = _aiState.asStateFlow()

    private val _lockMode = MutableStateFlow(NoteLockMode.NONE)
    val lockMode: StateFlow<NoteLockMode> = _lockMode.asStateFlow()

    private val _hasPinLock = MutableStateFlow(false)
    val hasPinLock: StateFlow<Boolean> = _hasPinLock.asStateFlow()

    private val _isUnlocked = MutableStateFlow(true)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _notifPrefs = MutableStateFlow(NoteNotificationPrefs())
    val notifPrefs: StateFlow<NoteNotificationPrefs> = _notifPrefs.asStateFlow()

    val myNotesState: StateFlow<UiState<List<PrivateNote>>> =
        repo.observeMyNotes()
            .map<List<PrivateNote>, UiState<List<PrivateNote>>> { UiState.Success(it) }
            .catch { e ->
                if (e is CancellationException && e !is FirebaseFirestoreException) throw e
                emit(UiState.Error(e.localizedMessage ?: "Failed to load Private Notes"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customCollections: StateFlow<List<NoteCollection>> =
        repo.observeMyCollections()
            .catch { e ->
                if (e is CancellationException && e !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sharedByMe: StateFlow<List<SharedNote>> =
        repo.observeNotesSharedByMe()
            .catch { e ->
                if (e is CancellationException && e !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sharedWithMe: StateFlow<List<SharedNote>> =
        repo.observeNotesSharedWithMe()
            .catch { e ->
                if (e is CancellationException && e !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myForms: StateFlow<List<NoteForm>> =
        repo.observeMyForms()
            .catch { e ->
                if (e is CancellationException && e !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeFormResponses: StateFlow<List<NoteFormResponse>> =
        combine(_selectedFormId, myForms) { id, forms ->
            id?.takeIf { formId -> forms.any { it.id == formId && it.ownerId == currentUserId } }
        }
            .distinctUntilChanged()
            .flatMapLatest { id ->
                if (id.isNullOrBlank()) flowOf(emptyList()) else repo.observeFormResponses(id)
            }.catch { e ->
                if (e is CancellationException && e !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activityLogs: StateFlow<List<NoteActivityLog>> =
        repo.observeNoteActivity()
            .catch { e ->
                if (e is CancellationException && e !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedShareReplies: StateFlow<List<SharedNoteReply>> =
        combine(_selectedShareId, sharedByMe, sharedWithMe) { id, byMe, withMe ->
            id?.takeIf { sid -> byMe.any { it.id == sid } || withMe.any { it.id == sid } }
        }
            .distinctUntilChanged()
            .flatMapLatest { id ->
                if (id.isNullOrBlank()) flowOf(emptyList()) else repo.observeSharedNoteReplies(id)
            }.catch { e ->
                if (e is CancellationException && e !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun loadLocalPrivacyState(context: Context) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            val (mode, prefs) = withContext(Dispatchers.IO) {
                NotePrivacyLockStore.getLockMode(appCtx, currentUserId) to
                    NotePrivacyLockStore.loadNotifPrefs(appCtx, currentUserId)
            }
            val locked = mode != NoteLockMode.NONE
            _lockMode.value = mode
            _hasPinLock.value = locked
            _isUnlocked.value = !locked
            _notifPrefs.value = prefs
        }
    }

    fun lockNowIfConfigured() {
        if (_hasPinLock.value) _isUnlocked.value = false
    }

    fun unlockWithPin(context: Context, candidate: String, onResult: (NotePrivacyLockStore.PinVerifyOutcome) -> Unit) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                NotePrivacyLockStore.verifyPin(appCtx, currentUserId, candidate)
            }
            if (res is NotePrivacyLockStore.PinVerifyOutcome.Success) {
                _isUnlocked.value = true
            }
            onResult(res)
        }
    }

    fun setLock(context: Context, mode: NoteLockMode, secret: String, onResult: (Result<Unit>) -> Unit) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                NotePrivacyLockStore.setLock(appCtx, currentUserId, mode, secret)
            }
            if (res.isSuccess) {
                _lockMode.value = mode
                _hasPinLock.value = mode != NoteLockMode.NONE
                _isUnlocked.value = true
                _bannerMessage.value = if (mode == NoteLockMode.NONE) "Lock removed." else "Private Notes ${mode.label} enabled."
            }
            onResult(res)
        }
    }

    fun setPinLock(context: Context, pin: String, onResult: (Result<Unit>) -> Unit) =
        setLock(context, NoteLockMode.PIN, pin, onResult)

    fun removePinLock(context: Context) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                NotePrivacyLockStore.removePinLock(appCtx, currentUserId)
            }
            _lockMode.value = NoteLockMode.NONE
            _hasPinLock.value = false
            _isUnlocked.value = true
            _bannerMessage.value = "Private Notes lock removed."
        }
    }

    fun resetLockAfterGoogleVerify(context: Context) {
        val appCtx = context.applicationContext
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                NotePrivacyLockStore.resetLockAfterGoogleVerify(appCtx, currentUserId)
            }
            _lockMode.value = NoteLockMode.NONE
            _hasPinLock.value = false
            _isUnlocked.value = true
            _bannerMessage.value = "Google verified! Lock has been reset."
        }
    }

    fun saveNotifPrefs(context: Context, np: NoteNotificationPrefs) {
        val appCtx = context.applicationContext
        _notifPrefs.value = np
        viewModelScope.launch(Dispatchers.IO) {
            NotePrivacyLockStore.saveNotifPrefs(appCtx, currentUserId, np)
        }
        _bannerMessage.value = "Note notification preferences updated."
    }

    fun checkDueReminders(context: Context, notes: List<PrivateNote>) {
        val appCtx = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            repo.checkDueRemindersAndNotify(appCtx, currentUserId, notes)
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun selectSharedNoteForReplies(shareId: String?) {
        _selectedShareId.value = shareId
    }

    fun selectFormForResponses(formId: String?) {
        _selectedFormId.value = formId
    }

    fun clearAiState() {
        _aiState.value = NoteAiUiState.Idle
    }

    fun runAiAssist(
        action: NoteAiAction,
        title: String,
        body: String,
        mood: NoteMood,
        userPrompt: String = "",
        notesIndex: List<PrivateNote> = emptyList()
    ) {
        _aiState.value = NoteAiUiState.Loading
        viewModelScope.launch {
            aiHelper.generateSuggestion(action, title, body, mood, userPrompt, notesIndex)
                .onSuccess { _aiState.value = NoteAiUiState.Ready(it) }
                .onFailure { _aiState.value = NoteAiUiState.Error(it.localizedMessage ?: "Princess Joy AI could not help right now.") }
        }
    }

    fun saveNote(note: PrivateNote, isNew: Boolean, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            repo.saveNote(note, isNew)
                .onSuccess { id ->
                    _bannerMessage.value = if (note.isDraft) "Draft saved." else if (isNew) "Note saved!" else "Note updated."
                    onSaved(id)
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not save note." }
        }
    }

    fun togglePin(note: PrivateNote) {
        viewModelScope.launch {
            repo.togglePin(note)
                .onSuccess { _bannerMessage.value = if (!note.isPinned) "Pinned to wall." else "Unpinned." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update pin." }
        }
    }

    fun moveNoteToFolder(note: PrivateNote, folderId: String, folderName: String) {
        viewModelScope.launch {
            repo.moveNoteToFolder(note, folderId, folderName)
                .onSuccess { _bannerMessage.value = "Moved to $folderName." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to move note." }
        }
    }

    fun addNotesToFolder(notes: List<PrivateNote>, folderId: String, folderName: String, onDone: () -> Unit = {}) {
        if (notes.isEmpty()) return
        viewModelScope.launch {
            var moved = 0
            notes.forEach { n ->
                if (repo.moveNoteToFolder(n, folderId, folderName).isSuccess) moved += 1
            }
            _bannerMessage.value = if (moved > 0) "Added $moved note(s) to $folderName." else "Could not move selected notes."
            onDone()
        }
    }

    fun toggleChecklistItem(note: PrivateNote, itemId: String) {
        viewModelScope.launch {
            repo.toggleChecklistItem(note, itemId)
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update checklist." }
        }
    }

    fun archiveNote(note: PrivateNote) {
        viewModelScope.launch {
            repo.archiveNote(note)
                .onSuccess { _bannerMessage.value = "Moved to Archive." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to archive note." }
        }
    }

    fun restoreNote(note: PrivateNote) {
        viewModelScope.launch {
            repo.restoreNote(note)
                .onSuccess { _bannerMessage.value = "Recovered back to your notes!" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to recover note." }
        }
    }

    fun softDeleteNote(note: PrivateNote) {
        viewModelScope.launch {
            repo.softDeleteNote(note)
                .onSuccess { _bannerMessage.value = "Moved to Trash. You have 30 days to recover it." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to move note to Trash." }
        }
    }

    fun permanentlyDeleteNote(note: PrivateNote) {
        viewModelScope.launch {
            repo.permanentlyDeleteNote(note)
                .onSuccess { _bannerMessage.value = "Removed permanently." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to remove note." }
        }
    }

    fun purgeExpiredTrash(notes: List<PrivateNote>) {
        viewModelScope.launch {
            val purged = repo.purgeExpiredTrashNotes(notes)
            if (purged > 0) {
                _bannerMessage.value = "Cleared $purged expired item(s) older than 30 days from Trash."
            }
        }
    }

    fun markReminderCompleted(note: PrivateNote, completed: Boolean) {
        viewModelScope.launch {
            repo.markReminderCompleted(note, completed)
                .onSuccess { _bannerMessage.value = if (completed) "Marked done!" else "Reopened." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update reminder." }
        }
    }

    fun markPublishedPost(note: PrivateNote, postId: String) {
        viewModelScope.launch { repo.markPublishedPost(note, postId) }
    }

    fun markPublishedStory(note: PrivateNote) {
        viewModelScope.launch { repo.markPublishedStory(note) }
    }

    fun createCollection(name: String, emoji: String, colorKey: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            repo.createCollection(name, emoji, colorKey)
                .onSuccess { id ->
                    _bannerMessage.value = "Folder \"$name\" created."
                    onCreated(id)
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not create folder." }
        }
    }

    fun renameCollection(colId: String, newName: String, newEmoji: String, newColorKey: String) {
        viewModelScope.launch {
            repo.renameCollection(colId, newName, newEmoji, newColorKey)
                .onSuccess { _bannerMessage.value = "Folder renamed to \"$newName\"." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not rename folder." }
        }
    }

    fun deleteCollection(colId: String) {
        viewModelScope.launch {
            repo.deleteCollection(colId)
                .onSuccess { _bannerMessage.value = "Folder removed. Notes moved safely to My Thoughts." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not remove folder." }
        }
    }

    fun shareNote(
        note: PrivateNote,
        owner: UserProfile,
        recipients: List<UserProfile>,
        editorIds: List<String>,
        allowCopy: Boolean,
        trackViews: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.shareNoteWithFriends(note, owner, recipients, editorIds, allowCopy, trackViews)
                .onSuccess {
                    _bannerMessage.value = "Shared with ${recipients.size} friend(s) (${editorIds.size} can edit)."
                    onDone()
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not share note." }
        }
    }

    fun toggleRecipientEditPermission(share: SharedNote, recipientUid: String, canEdit: Boolean) {
        viewModelScope.launch {
            repo.toggleRecipientEditPermission(share, recipientUid, canEdit)
                .onSuccess {
                    _bannerMessage.value = if (canEdit) "Friend can now edit together with you." else "Friend set to view-only."
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not update permission." }
        }
    }

    fun updateSharedNoteContent(
        share: SharedNote,
        editor: UserProfile,
        title: String,
        body: String,
        checklistItems: List<NoteChecklistItem>,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.updateSharedNoteContent(share, editor, title, body, checklistItems)
                .onSuccess {
                    _bannerMessage.value = "Shared note updated for everyone!"
                    onDone()
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not update shared note." }
        }
    }

    fun syncShareUpdate(share: SharedNote, updated: PrivateNote) {
        viewModelScope.launch {
            repo.syncOwnerUpdateToShare(share, updated)
                .onSuccess { _bannerMessage.value = "Latest edits synced for recipients." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not sync update." }
        }
    }

    fun revokeShare(share: SharedNote) {
        viewModelScope.launch {
            repo.revokeShareAccess(share)
                .onSuccess { _bannerMessage.value = "Shared access revoked." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not revoke access." }
        }
    }

    fun removeRecipient(share: SharedNote, recipientUid: String) {
        viewModelScope.launch {
            repo.removeRecipient(share, recipientUid)
                .onSuccess { _bannerMessage.value = "Recipient removed." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not remove recipient." }
        }
    }

    fun recordView(context: Context, share: SharedNote, viewer: UserProfile) {
        val appCtx = context.applicationContext
        viewModelScope.launch { repo.recordSharedNoteView(share, viewer, appCtx) }
    }

    fun reactToShare(share: SharedNote, reactor: UserProfile, emoji: String) {
        viewModelScope.launch {
            repo.reactToSharedNote(share, reactor, emoji)
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not react." }
        }
    }

    fun replyToShare(share: SharedNote, sender: UserProfile, text: String, onSent: () -> Unit = {}) {
        viewModelScope.launch {
            repo.sendSharedNoteReply(share, sender, text)
                .onSuccess { onSent() }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not send reply." }
        }
    }

    fun saveReadOnlyCopy(share: SharedNote) {
        viewModelScope.launch {
            repo.saveCopyOfSharedNote(share)
                .onSuccess { _bannerMessage.value = "Saved a private copy to My Thoughts!" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Copy is disabled by the owner." }
        }
    }

    // ==================== NOTE FORMS ====================

    fun saveForm(form: NoteForm, owner: UserProfile, isNew: Boolean, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            repo.saveForm(form, owner, isNew)
                .onSuccess { id ->
                    _bannerMessage.value = if (isNew) "Note Form created!" else "Note Form updated!"
                    onSaved(id)
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not save form." }
        }
    }

    fun toggleFormAccepting(formId: String, accepting: Boolean) {
        viewModelScope.launch {
            repo.toggleFormAccepting(formId, accepting)
                .onSuccess { _bannerMessage.value = if (accepting) "Form is now open for answers." else "Form paused." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not update form." }
        }
    }

    fun deleteForm(formId: String) {
        viewModelScope.launch {
            repo.deleteForm(formId)
                .onSuccess { _bannerMessage.value = "Form deleted." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not delete form." }
        }
    }

    fun fetchFormById(formId: String, onResult: (Result<NoteForm>) -> Unit) {
        viewModelScope.launch { onResult(repo.fetchFormById(formId)) }
    }

    fun submitFormResponse(form: NoteForm, responder: UserProfile, answers: Map<String, String>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.submitFormResponse(form, responder, answers)
                .onSuccess {
                    _bannerMessage.value = "Your response was submitted!"
                    onDone()
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not submit answer." }
        }
    }

    fun markFormResponseChecked(formId: String, respId: String, checked: Boolean, ownerNote: String) {
        viewModelScope.launch {
            repo.markFormResponseChecked(formId, respId, checked, ownerNote)
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not update response." }
        }
    }

    fun generateFormQuestions(
        topic: String,
        notesIndex: List<PrivateNote>,
        onResult: (Result<List<NoteFormQuestion>>) -> Unit
    ) {
        _bannerMessage.value = "Princess Joy AI is drafting questions..."
        viewModelScope.launch {
            val res = aiHelper.generateSuggestion(NoteAiAction.DRAFT_FORM, topic, "", NoteMood.NONE, topic, notesIndex)
            val mapped = res.map { sug ->
                sug.outputText.lines()
                    .map { it.trim().replaceFirst(Regex("^\\d+[.)]\\s*"), "") }
                    .filter { it.isNotBlank() }
                    .take(6)
                    .map { prompt ->
                        val type = when {
                            isBirthdayPrompt(prompt) -> NoteFormQuestionType.DATE_PICKER
                            isAgePrompt(prompt) -> NoteFormQuestionType.NUMBER_PICKER
                            prompt.lowercase().contains("yes or no") || prompt.lowercase().startsWith("are you") || prompt.lowercase().startsWith("do you") -> NoteFormQuestionType.YES_NO
                            else -> NoteFormQuestionType.SHORT_ANSWER
                        }
                        NoteFormQuestion(
                            id = "q_${java.util.UUID.randomUUID().toString().take(6)}",
                            prompt = prompt,
                            type = type.name,
                            minValue = if (isAgePrompt(prompt)) 10 else 1,
                            maxValue = if (isAgePrompt(prompt)) 90 else 100
                        )
                    }
            }
            onResult(mapped)
        }
    }

    fun saveQuizResultNote(
        room: com.example.data.PyramidQuizRoom,
        rankedPlayers: List<com.example.data.PyramidQuizPlayer>,
        showBannerOnSaved: Boolean = false
    ) {
        if (room.id.isBlank()) return
        val noteId = "note_quiz_${room.id}"
        val existing = (myNotesState.value as? UiState.Success)?.data.orEmpty().firstOrNull { it.id == noteId }
        val (noteTitle, noteBody) = com.example.data.buildQuizPrivateNoteTitleAndBody(room, rankedPlayers)
        if (existing != null && existing.title == noteTitle && existing.body == noteBody && !existing.isDeleted) {
            if (showBannerOnSaved) {
                _bannerMessage.value = "Quiz results already saved in your Private Notes!"
            }
            return
        }
        val note = (existing ?: PrivateNote(
            id = noteId,
            ownerId = currentUserId,
            templateType = NoteTemplateType.LINED_PAPER.name,
            colorKey = NoteColorPreset.LAVENDER.name,
            emoji = "🏆",
            collectionId = "my_thoughts",
            collectionName = "Quiz Results",
            privacy = NotePrivacy.SELECTED_FRIENDS.name,
            isPinned = true
        )).copy(
            id = noteId,
            ownerId = currentUserId,
            title = noteTitle,
            body = noteBody,
            isDeleted = false,
            isDraft = false
        )
        viewModelScope.launch {
            repo.saveNote(note, isNew = existing == null)
                .onSuccess {
                    if (showBannerOnSaved) {
                        _bannerMessage.value = "Quiz results saved to Private Notes!"
                    }
                }
                .onFailure {
                    if (showBannerOnSaved) {
                        _bannerMessage.value = it.localizedMessage ?: "Could not save quiz results to Private Notes."
                    }
                }
        }
    }
}
