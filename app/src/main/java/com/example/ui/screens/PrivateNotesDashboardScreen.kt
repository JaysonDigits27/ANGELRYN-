package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Conversation
import com.example.data.DEFAULT_NOTE_COLLECTIONS
import com.example.data.NoteAiAction
import com.example.data.NoteCollection
import com.example.data.NoteColorPreset
import com.example.data.NoteForm
import com.example.data.NoteFormQuestion
import com.example.data.NoteFormQuestionType
import com.example.data.NoteMood
import com.example.data.NotePrivacy
import com.example.data.NoteTemplateType
import com.example.data.PrivateNote
import com.example.data.PrivateNotesAiHelper
import com.example.data.SharedNote
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.displayTitleOrSnippet
import com.example.data.formatNoteDateOnly
import com.example.data.formatNoteDateTimeShort
import com.example.data.isSameCalendarDay
import com.example.ui.components.AnimatedStickyNoteSurface
import com.example.ui.components.PrivateNoteGridCard
import com.example.ui.components.SharedNoteGridCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry
import com.example.util.NoteImageExporter
import com.example.viewmodel.NoteAiUiState
import com.example.viewmodel.PrivateNotesViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

private val DASHBOARD_TABS = listOf(
    "Wall & Folders",
    "Shared",
    "Forms",
    "Calendar",
    "Archive & Trash"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateNotesDashboardScreen(
    notesVm: PrivateNotesViewModel,
    currentUser: UserProfile,
    friends: List<UserProfile>,
    groupConversations: List<Conversation> = emptyList(),
    initialFormId: String? = null,
    onConsumeInitialFormId: () -> Unit = {},
    onSendFormToGroup: (Conversation, NoteForm) -> Unit = { _, _ -> },
    onPublishNoteToFeed: (
        note: PrivateNote,
        colorKey: String,
        fontStyle: String,
        audience: String,
        caption: String,
        hashtags: List<String>,
        onPostCreated: (String) -> Unit
    ) -> Unit,
    onPublishNoteToStory: (
        note: PrivateNote,
        colorKey: String,
        audience: String,
        musicTitle: String,
        musicArtist: String,
        musicVideoId: String
    ) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val notesState by notesVm.myNotesState.collectAsStateWithLifecycle()
    val customCollections by notesVm.customCollections.collectAsStateWithLifecycle()
    val sharedByMe by notesVm.sharedByMe.collectAsStateWithLifecycle()
    val sharedWithMe by notesVm.sharedWithMe.collectAsStateWithLifecycle()
    val myForms by notesVm.myForms.collectAsStateWithLifecycle()
    val activeFormResponses by notesVm.activeFormResponses.collectAsStateWithLifecycle()
    val selectedShareReplies by notesVm.selectedShareReplies.collectAsStateWithLifecycle()
    val aiState by notesVm.aiState.collectAsStateWithLifecycle()
    val lockMode by notesVm.lockMode.collectAsStateWithLifecycle()
    val hasPinLock by notesVm.hasPinLock.collectAsStateWithLifecycle()
    val isUnlocked by notesVm.isUnlocked.collectAsStateWithLifecycle()
    val notifPrefs by notesVm.notifPrefs.collectAsStateWithLifecycle()
    val bannerMessage by notesVm.bannerMessage.collectAsStateWithLifecycle()

    LaunchedEffect(notesVm.currentUserId) {
        notesVm.loadLocalPrivacyState(context)
    }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            notesVm.clearBanner()
        }
    }

    val allNotes = (notesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(allNotes.size) {
        if (allNotes.isNotEmpty()) notesVm.checkDueReminders(context, allNotes)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var aiMatchedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedFolderId by remember { mutableStateOf("ALL") }
    var sharedSubTab by remember { mutableIntStateOf(0) }
    var selectedCalendarMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var showEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<PrivateNote?>(null) }
    var detailNote by remember { mutableStateOf<PrivateNote?>(null) }
    var moveFolderTarget by remember { mutableStateOf<PrivateNote?>(null) }
    var shareTarget by remember { mutableStateOf<PrivateNote?>(null) }
    var feedTarget by remember { mutableStateOf<PrivateNote?>(null) }
    var storyTarget by remember { mutableStateOf<PrivateNote?>(null) }
    var readerShare by remember { mutableStateOf<SharedNote?>(null) }
    var permanentDeleteTarget by remember { mutableStateOf<PrivateNote?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showLockSettingsDialog by remember { mutableStateOf(false) }
    var showNotifSettingsDialog by remember { mutableStateOf(false) }

    var showFormBuilder by remember { mutableStateOf(false) }
    var editingForm by remember { mutableStateOf<NoteForm?>(null) }
    var answeringForm by remember { mutableStateOf<NoteForm?>(null) }
    var responsesFolderForm by remember { mutableStateOf<NoteForm?>(null) }
    var shareGroupForm by remember { mutableStateOf<NoteForm?>(null) }

    // Jump straight into a Note Form when tapped from Group Messenger
    LaunchedEffect(initialFormId, isUnlocked) {
        if (!initialFormId.isNullOrBlank() && isUnlocked) {
            selectedTab = 2
            notesVm.fetchFormById(initialFormId) { res ->
                res.onSuccess { answeringForm = it }
                    .onFailure { notesVm.showBanner(it.localizedMessage ?: "Form not found.") }
                onConsumeInitialFormId()
            }
        }
    }

    // Apply Princess Joy smart file search matches automatically when ready
    LaunchedEffect(aiState) {
        val ready = aiState as? NoteAiUiState.Ready
        if (ready?.suggestion?.action == NoteAiAction.SMART_FIND) {
            aiMatchedIds = ready.suggestion.matchedNoteIds.toSet()
            notesVm.showBanner(ready.suggestion.outputText.take(140))
        }
    }

    val liveReaderShare = readerShare?.let { open ->
        sharedByMe.firstOrNull { it.id == open.id }
            ?: sharedWithMe.firstOrNull { it.id == open.id }
            ?: open
    }
    val liveDetailNote = detailNote?.let { open -> allNotes.firstOrNull { it.id == open.id } }

    if (showEditor) {
        PrivateNoteEditorScreen(
            initialNote = editingNote,
            ownerId = notesVm.currentUserId,
            customCollections = customCollections,
            aiState = aiState,
            onRunAi = { action, title, body, mood, prompt ->
                notesVm.runAiAssist(action, title, body, mood, prompt, allNotes)
            },
            onDismissAi = notesVm::clearAiState,
            onExportFeedback = notesVm::showBanner,
            onSave = { note, isNew ->
                notesVm.saveNote(note, isNew) {
                    showEditor = false
                    editingNote = null
                    notesVm.clearAiState()
                }
            },
            onBack = { showEditor = false; editingNote = null }
        )
        return
    }

    BackHandler { onBack() }

    if (hasPinLock && !isUnlocked) {
        PrivateNotesLockGate(
            lockMode = lockMode,
            onBack = onBack,
            onUnlockAttempt = { candidate, onResult -> notesVm.unlockWithPin(context, candidate, onResult) },
            onResetViaGoogleVerified = { notesVm.resetLockAfterGoogleVerify(context) }
        )
        return
    }

    val activeNotes = remember(allNotes, searchQuery, selectedFolderId, aiMatchedIds) {
        val q = searchQuery.trim().lowercase()
        allNotes.filter { note ->
            !note.isArchived && !note.isDeleted &&
                (selectedFolderId == "ALL" || note.collectionId == selectedFolderId) &&
                when {
                    aiMatchedIds.isNotEmpty() -> note.id in aiMatchedIds
                    q.isEmpty() -> true
                    else -> note.title.lowercase().contains(q) ||
                        note.body.lowercase().contains(q) ||
                        note.collectionName.lowercase().contains(q) ||
                        note.checklistItems.any { it.text.lowercase().contains(q) }
                }
        }.sortedWith(
            compareByDescending<PrivateNote> { it.isPinned }
                .thenByDescending { it.updatedAtMs.takeIf { ts -> ts > 0L } ?: it.createdAtMs }
        )
    }

    val archivedNotes = remember(allNotes) { allNotes.filter { it.isArchived && !it.isDeleted } }
    val trashedNotes = remember(allNotes) { allNotes.filter { it.isDeleted } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (searchOpen) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                if (it.isBlank()) aiMatchedIds = emptySet()
                            },
                            placeholder = { Text("Search files or ask Princess Joy...") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    enabled = searchQuery.isNotBlank(),
                                    onClick = {
                                        notesVm.runAiAssist(
                                            NoteAiAction.SMART_FIND, "", "", NoteMood.NONE, searchQuery, allNotes
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = "Princess Joy Find File", tint = RosePoetry)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("private_notes_search_input")
                        )
                    } else {
                        Column {
                            Text("Private Notes", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${activeNotes.size} notes • ${myForms.size} forms • ${PrivateNotesAiHelper.AI_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("private_notes_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) { searchQuery = ""; aiMatchedIds = emptySet(); notesVm.clearAiState() }
                    }) {
                        Icon(if (searchOpen) Icons.Default.Close else Icons.Default.Search, contentDescription = "Search")
                    }
                    if (hasPinLock) {
                        IconButton(onClick = { notesVm.lockNowIfConfigured() }) {
                            Icon(Icons.Default.LockOpen, contentDescription = "Lock now", tint = LiteraryGold)
                        }
                    }
                    IconButton(onClick = { showLockSettingsDialog = true }) {
                        Icon(Icons.Default.Lock, contentDescription = "Lock settings")
                    }
                    IconButton(onClick = { showNotifSettingsDialog = true }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0 || selectedTab == 2) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 2) {
                            editingForm = null
                            showFormBuilder = true
                        } else {
                            editingNote = null
                            showEditor = true
                        }
                    },
                    containerColor = LavenderAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("private_notes_fab_new")
                ) {
                    Icon(Icons.Default.Add, contentDescription = if (selectedTab == 2) "Create form" else "Create note")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                DASHBOARD_TABS.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("private_notes_tab_$idx")
                    )
                }
            }

            if (aiMatchedIds.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "👑 Princess Joy matched ${aiMatchedIds.size} file(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = RosePoetry
                    )
                    TextButton(onClick = { aiMatchedIds = emptySet(); notesVm.clearAiState() }) { Text("Show All") }
                }
            }

            when (selectedTab) {
                0 -> WallAndFoldersTab(
                    notesState = notesState,
                    activeNotes = activeNotes,
                    customCollections = customCollections,
                    selectedFolderId = selectedFolderId,
                    onSelectFolder = { selectedFolderId = it },
                    onAddFolder = { showNewFolderDialog = true },
                    onDeleteCustomFolder = notesVm::deleteCollection,
                    onNoteClick = { detailNote = it },
                    onCreateFirst = { editingNote = null; showEditor = true }
                )
                1 -> Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = sharedSubTab == 0, onClick = { sharedSubTab = 0 }, label = { Text("Shared With Me (${sharedWithMe.size})") })
                        FilterChip(selected = sharedSubTab == 1, onClick = { sharedSubTab = 1 }, label = { Text("Shared By Me (${sharedByMe.size})") })
                    }
                    val list = if (sharedSubTab == 0) sharedWithMe else sharedByMe
                    if (list.isEmpty()) {
                        EmptyNotebookPlaceholder(
                            title = if (sharedSubTab == 0) "No notes shared with you yet" else "You haven't shared any notes",
                            subtitle = "Share notes with View-only or Can-Edit permissions. Friends see your live changes."
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(list, key = { _, s -> s.id }) { idx, share ->
                                SharedNoteGridCard(
                                    share = share,
                                    isOwnerView = sharedSubTab == 1,
                                    index = idx,
                                    onClick = {
                                        readerShare = share
                                        notesVm.selectSharedNoteForReplies(share.id)
                                        if (sharedSubTab == 0) notesVm.recordView(context, share, currentUser)
                                    }
                                )
                            }
                        }
                    }
                }
                2 -> FormsTabContent(
                    forms = myForms,
                    onCreateForm = { editingForm = null; showFormBuilder = true },
                    onOpenResponses = { form ->
                        responsesFolderForm = form
                        notesVm.selectFormForResponses(form.id)
                    },
                    onShareToGroup = { shareGroupForm = it },
                    onAnswerForm = { answeringForm = it },
                    onEditForm = { editingForm = it; showFormBuilder = true },
                    onDeleteForm = { notesVm.deleteForm(it.id) }
                )
                3 -> CalendarNotesTab(
                    notes = allNotes.filter { !it.isDeleted },
                    selectedDayMs = selectedCalendarMs,
                    onPickDate = {
                        val cal = Calendar.getInstance().apply { timeInMillis = selectedCalendarMs }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val out = Calendar.getInstance()
                                out.set(y, m, d, 0, 0, 0)
                                selectedCalendarMs = out.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    onOpenNote = { detailNote = it },
                    onToggleChecklistItem = notesVm::toggleChecklistItem
                )
                4 -> ArchiveTrashTabContent(
                    archived = archivedNotes,
                    trashed = trashedNotes,
                    onRestore = notesVm::restoreNote,
                    onSoftDelete = notesVm::softDeleteNote,
                    onRequestPermanentDelete = { permanentDeleteTarget = it },
                    onOpenNote = { detailNote = it }
                )
            }
        }
    }

    // Full Note View Dialog (shows full content, creation date+time, checkable list items, Move-to-Folder)
    liveDetailNote?.let { note ->
        PrivateNoteFullReaderDialog(
            note = note,
            onDismiss = { detailNote = null },
            onToggleChecklistItem = { itemId -> notesVm.toggleChecklistItem(note, itemId) },
            onEdit = { detailNote = null; editingNote = note; showEditor = true },
            onMoveToFolder = { moveFolderTarget = note },
            onTogglePin = { notesVm.togglePin(note) },
            onShare = { detailNote = null; shareTarget = note },
            onPostToFeed = { detailNote = null; feedTarget = note },
            onAddToStory = { detailNote = null; storyTarget = note },
            onExportImage = {
                scope.launch {
                    NoteImageExporter.exportToGallery(context, note)
                        .onSuccess { notesVm.showBanner("Saved PNG to $it!") }
                        .onFailure { notesVm.showBanner(it.localizedMessage ?: "Export failed.") }
                }
            },
            onArchiveToggle = {
                if (note.isArchived) notesVm.restoreNote(note) else notesVm.archiveNote(note)
                detailNote = null
            },
            onDelete = {
                if (note.isDeleted) permanentDeleteTarget = note else notesVm.softDeleteNote(note)
                detailNote = null
            }
        )
    }

    moveFolderTarget?.let { note ->
        MoveToFolderDialog(
            note = note,
            customCollections = customCollections,
            onDismiss = { moveFolderTarget = null },
            onMove = { folderId, folderName ->
                notesVm.moveNoteToFolder(note, folderId, folderName)
                moveFolderTarget = null
            }
        )
    }

    shareTarget?.let { note ->
        SharePrivateNoteDialog(
            note = note,
            friends = friends,
            onDismiss = { shareTarget = null },
            onConfirmShare = { recipients, editorIds, allowCopy, trackViews ->
                notesVm.shareNote(note, currentUser, recipients, editorIds, allowCopy, trackViews) {
                    shareTarget = null
                }
            }
        )
    }

    feedTarget?.let { note ->
        PostStickyNoteToFeedDialog(
            note = note,
            onDismiss = { feedTarget = null },
            onPublishToFeed = { colorKey, fontStyle, audience, caption, hashtags ->
                onPublishNoteToFeed(note, colorKey, fontStyle, audience, caption, hashtags) { postId ->
                    notesVm.markPublishedPost(note, postId)
                }
                feedTarget = null
            }
        )
    }

    storyTarget?.let { note ->
        AddStickyNoteToStoryDialog(
            note = note,
            onDismiss = { storyTarget = null },
            onPublishToStory = { colorKey, audience, musicTitle, musicArtist, musicVideoId ->
                onPublishNoteToStory(note, colorKey, audience, musicTitle, musicArtist, musicVideoId)
                notesVm.markPublishedStory(note)
                storyTarget = null
            }
        )
    }

    liveReaderShare?.let { share ->
        SharedNoteReaderDialog(
            share = share,
            currentUserId = notesVm.currentUserId,
            replies = selectedShareReplies,
            onDismiss = { readerShare = null; notesVm.selectSharedNoteForReplies(null) },
            onReact = { emoji -> notesVm.reactToShare(share, currentUser, emoji) },
            onSendReply = { text -> notesVm.replyToShare(share, currentUser, text) },
            onSaveCopy = { notesVm.saveReadOnlyCopy(share) },
            onRevokeAccess = { notesVm.revokeShare(share); readerShare = null; notesVm.selectSharedNoteForReplies(null) },
            onRemoveRecipient = { uid -> notesVm.removeRecipient(share, uid) },
            onToggleRecipientEdit = { uid, canEdit -> notesVm.toggleRecipientEditPermission(share, uid, canEdit) },
            onSaveCollabEdit = { title, body, checklist ->
                notesVm.updateSharedNoteContent(share, currentUser, title, body, checklist)
            },
            onSyncLatestFromOriginal = if (share.ownerId == notesVm.currentUserId) {
                {
                    val orig = allNotes.firstOrNull { it.id == share.originalNoteId }
                    if (orig != null) notesVm.syncShareUpdate(share, orig)
                    else notesVm.showBanner("Original note not found.")
                }
            } else null
        )
    }

    if (showFormBuilder) {
        NoteFormBuilderDialog(
            initialForm = editingForm,
            onDismiss = { showFormBuilder = false; editingForm = null },
            onAskPrincessJoyDraft = { topic, onQuestions ->
                notesVm.runAiAssist(NoteAiAction.DRAFT_FORM, topic, "", NoteMood.NONE, topic, allNotes)
                notesVm.showBanner("Princess Joy AI is drafting questions...")
                scope.launch {
                    val helper = PrivateNotesAiHelper()
                    helper.generateSuggestion(NoteAiAction.DRAFT_FORM, topic, "", NoteMood.NONE, topic, allNotes)
                        .onSuccess { sug ->
                            val parsed = sug.outputText.lines()
                                .map { it.trim().replaceFirst(Regex("^\\d+[.)]\\s*"), "") }
                                .filter { it.isNotBlank() }
                                .take(6)
                                .map { prompt ->
                                    NoteFormQuestion(
                                        id = "q_${UUID.randomUUID().toString().take(6)}",
                                        prompt = prompt,
                                        type = NoteFormQuestionType.SHORT_ANSWER.name
                                    )
                                }
                            if (parsed.isNotEmpty()) onQuestions(parsed)
                        }
                        .onFailure { notesVm.showBanner(it.localizedMessage ?: "Princess Joy AI unavailable right now.") }
                }
            },
            onSave = { form, isNew ->
                notesVm.saveForm(form, currentUser, isNew) {
                    showFormBuilder = false
                    editingForm = null
                }
            }
        )
    }

    answeringForm?.let { form ->
        NoteFormAnswerDialog(
            form = form,
            onDismiss = { answeringForm = null },
            onSubmit = { answers ->
                notesVm.submitFormResponse(form, currentUser, answers) { answeringForm = null }
            }
        )
    }

    responsesFolderForm?.let { form ->
        val liveForm = myForms.firstOrNull { it.id == form.id } ?: form
        NoteFormResponsesFolderDialog(
            form = liveForm,
            responses = activeFormResponses,
            onDismiss = { responsesFolderForm = null; notesVm.selectFormForResponses(null) },
            onToggleAccepting = { notesVm.toggleFormAccepting(liveForm.id, it) },
            onShareToGroup = { shareGroupForm = liveForm },
            onMarkChecked = { respId, checked, ownerNote ->
                notesVm.markFormResponseChecked(liveForm.id, respId, checked, ownerNote)
            }
        )
    }

    shareGroupForm?.let { form ->
        ShareFormToGroupDialog(
            form = form,
            groupConversations = groupConversations,
            onDismiss = { shareGroupForm = null },
            onSendToGroup = { convo ->
                onSendFormToGroup(convo, form)
                notesVm.showBanner("Sent \"${form.title}\" to ${convo.groupName.ifBlank { "group chat" }}!")
                shareGroupForm = null
            }
        )
    }

    permanentDeleteTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { permanentDeleteTarget = null },
            title = { Text("Delete Permanently?") },
            text = { Text("Remove \"${displayTitleOrSnippet(note.title, note.body)}\" forever?") },
            confirmButton = {
                Button(
                    onClick = { notesVm.permanentlyDeleteNote(note); permanentDeleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Forever") }
            },
            dismissButton = { TextButton(onClick = { permanentDeleteTarget = null }) { Text("Cancel") } }
        )
    }

    if (showNewFolderDialog) {
        CreateNoteFolderDialog(
            onDismiss = { showNewFolderDialog = false },
            onCreate = { name, emoji, colorKey ->
                notesVm.createCollection(name, emoji, colorKey)
                showNewFolderDialog = false
            }
        )
    }

    if (showLockSettingsDialog) {
        NoteLockSettingsDialog(
            currentMode = lockMode,
            onDismiss = { showLockSettingsDialog = false },
            onSetLock = { mode, secret, cb -> notesVm.setLock(context, mode, secret, cb) },
            onRemoveLock = { notesVm.removePinLock(context) }
        )
    }

    if (showNotifSettingsDialog) {
        NoteNotifSettingsDialog(
            prefs = notifPrefs,
            onDismiss = { showNotifSettingsDialog = false },
            onSave = { notesVm.saveNotifPrefs(context, it) }
        )
    }
}

@Composable
private fun WallAndFoldersTab(
    notesState: UiState<List<PrivateNote>>,
    activeNotes: List<PrivateNote>,
    customCollections: List<NoteCollection>,
    selectedFolderId: String,
    onSelectFolder: (String) -> Unit,
    onAddFolder: () -> Unit,
    onDeleteCustomFolder: (String) -> Unit,
    onNoteClick: (PrivateNote) -> Unit,
    onCreateFirst: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(selected = selectedFolderId == "ALL", onClick = { onSelectFolder("ALL") }, label = { Text("All Wall") })
            DEFAULT_NOTE_COLLECTIONS.forEach { spec ->
                FilterChip(selected = selectedFolderId == spec.id, onClick = { onSelectFolder(spec.id) }, label = { Text("${spec.emoji} ${spec.name}") })
            }
            customCollections.forEach { col ->
                FilterChip(
                    selected = selectedFolderId == col.id,
                    onClick = { onSelectFolder(col.id) },
                    trailingIcon = if (selectedFolderId == col.id) {
                        {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Delete folder",
                                modifier = Modifier.size(16.dp).clickable { onDeleteCustomFolder(col.id); onSelectFolder("ALL") }
                            )
                        }
                    } else null,
                    label = { Text("📁 ${col.name}") }
                )
            }
            OutlinedButton(onClick = onAddFolder, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp)); Text("Folder")
            }
        }
        when (notesState) {
            UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text(notesState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> if (activeNotes.isEmpty()) {
                EmptyNotebookPlaceholder(
                    title = if (selectedFolderId == "ALL") "Your sticky wall is empty" else "No files in this folder",
                    subtitle = "Tap + to pin a Sticky Note, Book, Notecard, To-Do List, Study Plan, or Princess Joy template.",
                    actionLabel = "Create Note",
                    onAction = onCreateFirst
                )
            } else {
                val pinned = activeNotes.filter { it.isPinned }
                val regular = activeNotes.filter { !it.isPinned }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (pinned.isNotEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.PushPin, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(15.dp))
                                Text("Pinned on Wall", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        itemsIndexed(pinned, key = { _, n -> "pin_${n.id}" }) { idx, note ->
                            PrivateNoteGridCard(note = note, index = idx, onClick = { onNoteClick(note) })
                        }
                    }
                    if (regular.isNotEmpty()) {
                        if (pinned.isNotEmpty()) item(span = { GridItemSpan(2) }) {
                            Text("All Notes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        itemsIndexed(regular, key = { _, n -> n.id }) { idx, note ->
                            PrivateNoteGridCard(note = note, index = idx, onClick = { onNoteClick(note) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormsTabContent(
    forms: List<NoteForm>,
    onCreateForm: () -> Unit,
    onOpenResponses: (NoteForm) -> Unit,
    onShareToGroup: (NoteForm) -> Unit,
    onAnswerForm: (NoteForm) -> Unit,
    onEditForm: (NoteForm) -> Unit,
    onDeleteForm: (NoteForm) -> Unit
) {
    if (forms.isEmpty()) {
        EmptyNotebookPlaceholder(
            title = "No Note Forms yet",
            subtitle = "Create a Google Form-style questionnaire, share it in Group Messenger, and check all submitted answers inside your Form Responses folder.",
            actionLabel = "Create Note Form",
            onAction = onCreateForm
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(forms, key = { it.id }) { form ->
            val bg = Color(NoteColorPreset.fromRaw(form.colorKey).bgHex)
            val ink = Color(NoteColorPreset.fromRaw(form.colorKey).inkHex)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(1.dp, ink.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = ink)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(form.title, fontWeight = FontWeight.Bold, color = ink, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "📁 ${form.folderName} • ${form.responseCount} response(s) • ${if (form.acceptingResponses) "Open" else "Paused"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ink.copy(alpha = 0.72f)
                            )
                        }
                    }
                    if (form.description.isNotBlank()) {
                        Text(form.description, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = { onOpenResponses(form) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Responses Folder")
                        }
                        OutlinedButton(onClick = { onShareToGroup(form) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Share Group")
                        }
                        TextButton(onClick = { onAnswerForm(form) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Preview / Answer", color = ink) }
                        TextButton(onClick = { onEditForm(form) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Edit", color = ink) }
                        TextButton(onClick = { onDeleteForm(form) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete", color = RosePoetry) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarNotesTab(
    notes: List<PrivateNote>,
    selectedDayMs: Long,
    onPickDate: () -> Unit,
    onOpenNote: (PrivateNote) -> Unit,
    onToggleChecklistItem: (PrivateNote, String) -> Unit
) {
    val forDay = remember(notes, selectedDayMs) {
        notes.filter { n ->
            isSameCalendarDay(n.calendarDateMs, selectedDayMs) ||
                isSameCalendarDay(n.reminderAtMs, selectedDayMs) ||
                isSameCalendarDay(n.goalTargetDateMs, selectedDayMs) ||
                isSameCalendarDay(n.createdAtMs, selectedDayMs)
        }
    }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Calendar Schedule", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(formatNoteDateOnly(selectedDayMs), style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
            }
            OutlinedButton(onClick = onPickDate, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp)); Text("Pick Date")
            }
        }
        if (forDay.isEmpty()) {
            EmptyNotebookPlaceholder("Nothing scheduled", "Set a Calendar Date or Reminder inside any note to organize your day.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(forDay, key = { it.id }) { note ->
                    Surface(shape = RoundedCornerShape(14.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().clickable { onOpenNote(note) }) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${NoteTemplateType.fromRaw(note.templateType).emoji} ${displayTitleOrSnippet(note.title, note.body)}",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(formatNoteDateTimeShort(note.createdAtMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            note.checklistItems.take(4).forEach { item ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = item.checked, onCheckedChange = { onToggleChecklistItem(note, item.id) })
                                    Text(item.text, style = MaterialTheme.typography.bodySmall, textDecoration = if (item.checked) TextDecoration.LineThrough else null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveTrashTabContent(
    archived: List<PrivateNote>,
    trashed: List<PrivateNote>,
    onRestore: (PrivateNote) -> Unit,
    onSoftDelete: (PrivateNote) -> Unit,
    onRequestPermanentDelete: (PrivateNote) -> Unit,
    onOpenNote: (PrivateNote) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item { Text("Archived (${archived.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        if (archived.isEmpty()) item { Text("No archived notes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(archived, key = { "arch_${it.id}" }) { note ->
            Surface(shape = RoundedCornerShape(12.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth().clickable { onOpenNote(note) }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(displayTitleOrSnippet(note.title, note.body), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatNoteDateTimeShort(note.createdAtMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onRestore(note) }) { Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restore") }
                    IconButton(onClick = { onSoftDelete(note) }) { Icon(Icons.Default.Delete, contentDescription = "Move to Trash", tint = RosePoetry) }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp)); HorizontalDivider(); Spacer(Modifier.height(8.dp))
            Text("Trash (${trashed.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        if (trashed.isEmpty()) item { Text("Trash is empty.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(trashed, key = { "trash_${it.id}" }) { note ->
            Surface(shape = RoundedCornerShape(12.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(displayTitleOrSnippet(note.title, note.body), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Deleted ${formatNoteDateOnly(note.deletedAtMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onRestore(note) }) { Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restore", tint = EmeraldSuccess) }
                    IconButton(onClick = { onRequestPermanentDelete(note) }) { Icon(Icons.Default.DeleteForever, contentDescription = "Delete forever", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivateNoteFullReaderDialog(
    note: PrivateNote,
    onDismiss: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onEdit: () -> Unit,
    onMoveToFolder: () -> Unit,
    onTogglePin: () -> Unit,
    onShare: () -> Unit,
    onPostToFeed: () -> Unit,
    onAddToStory: () -> Unit,
    onExportImage: () -> Unit,
    onArchiveToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val template = NoteTemplateType.fromRaw(note.templateType)
    val createdLabel = formatNoteDateTimeShort(note.createdAtMs.takeIf { it > 0L } ?: note.updatedAtMs)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitleOrSnippet(note.title, note.body, template.label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${template.emoji} ${template.label} • 📁 ${note.collectionName}" + if (createdLabel.isNotBlank()) " • $createdLabel" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedStickyNoteSurface(
                        title = note.title,
                        body = note.body,
                        colorKey = note.colorKey,
                        customColorHex = note.customColorHex,
                        fontStyleKey = note.fontStyle,
                        paperTextureKey = note.paperTexture,
                        borderStyleKey = note.borderStyle,
                        shadowLevel = note.shadowLevel,
                        textSizeSp = note.textSizeSp,
                        stickers = note.stickers,
                        emoji = note.emoji,
                        dateLabel = createdLabel,
                        imageData = note.imageData,
                        moodKey = note.mood,
                        isPinned = note.isPinned,
                        isDraft = note.isDraft,
                        privacyLabel = NotePrivacy.fromRaw(note.privacy).label,
                        subtitleBadge = "${template.emoji} ${note.collectionName}",
                        maxBodyLines = Int.MAX_VALUE,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (note.checklistItems.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(14.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Checklist (${note.checklistItems.count { it.checked }}/${note.checklistItems.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                note.checklistItems.forEach { item ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().clickable { onToggleChecklistItem(item.id) }
                                    ) {
                                        Checkbox(checked = item.checked, onCheckedChange = { onToggleChecklistItem(item.id) })
                                        Text(
                                            item.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = if (item.checked) TextDecoration.LineThrough else null
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPostToFeed, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("note_detail_post_feed_button")) {
                            Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Post to Feed", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onAddToStory, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("note_detail_add_story_button")) {
                            Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Add to Story", fontSize = 12.sp)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Edit")
                        }
                        OutlinedButton(onClick = onMoveToFolder, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Move Folder")
                        }
                        OutlinedButton(onClick = onTogglePin, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text(if (note.isPinned) "Unpin" else "Pin")
                        }
                        OutlinedButton(onClick = onShare, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Share")
                        }
                        OutlinedButton(onClick = onExportImage, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Export")
                        }
                        OutlinedButton(onClick = onArchiveToggle, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text(if (note.isArchived) "Restore" else "Archive")
                        }
                        TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = RosePoetry, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp)); Text("Delete", color = RosePoetry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveToFolderDialog(
    note: PrivateNote,
    customCollections: List<NoteCollection>,
    onDismiss: () -> Unit,
    onMove: (folderId: String, folderName: String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to Folder") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(DEFAULT_NOTE_COLLECTIONS, key = { it.id }) { spec ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (note.collectionId == spec.id) LavenderAccent.copy(alpha = 0.2f) else Color.Transparent,
                        modifier = Modifier.fillMaxWidth().clickable { onMove(spec.id, spec.name) }
                    ) {
                        Text("${spec.emoji} ${spec.name}", modifier = Modifier.padding(12.dp), fontWeight = if (note.collectionId == spec.id) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                items(customCollections, key = { it.id }) { col ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (note.collectionId == col.id) LavenderAccent.copy(alpha = 0.2f) else Color.Transparent,
                        modifier = Modifier.fillMaxWidth().clickable { onMove(col.id, col.name) }
                    ) {
                        Text("📁 ${col.name}", modifier = Modifier.padding(12.dp), fontWeight = if (note.collectionId == col.id) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {}
    )
}

@Composable
private fun CreateNoteFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, emoji: String, colorKey: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("📁") }
    var colorKey by remember { mutableStateOf(NoteColorPreset.LAVENDER.name) }
    val emojis = listOf("📁", "💭", "🌟", "📝", "💌", "🎯", "🎨", "🌸", "☕", "📚")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(48) }, label = { Text("Folder Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojis.forEach { e ->
                        Surface(
                            shape = CircleShape,
                            color = if (emoji == e) LavenderAccent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(48.dp).clip(CircleShape).clickable { emoji = e }
                        ) { Box(contentAlignment = Alignment.Center) { Text(e, fontSize = 18.sp) } }
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoteColorPreset.entries.filter { it != NoteColorPreset.CUSTOM }.forEach { preset ->
                        FilterChip(selected = colorKey == preset.name, onClick = { colorKey = preset.name }, label = { Text(preset.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = name.trim().length >= 2, onClick = { onCreate(name.trim(), emoji, colorKey) }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EmptyNotebookPlaceholder(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.StickyNote2, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Button(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) { Text(actionLabel) }
        }
    }
}
