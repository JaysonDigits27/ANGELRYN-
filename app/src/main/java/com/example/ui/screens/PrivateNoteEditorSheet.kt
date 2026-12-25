package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.CUSTOM_NOTE_HEX_SWATCHES
import com.example.data.DEFAULT_NOTE_COLLECTIONS
import com.example.data.NOTE_STICKER_PALETTE
import com.example.data.NoteAiAction
import com.example.data.NoteAiSuggestion
import com.example.data.NoteBorderStyle
import com.example.data.NoteChecklistItem
import com.example.data.NoteCollection
import com.example.data.NoteColorPreset
import com.example.data.NoteFontStyle
import com.example.data.NoteIdeaStatus
import com.example.data.NoteMood
import com.example.data.NotePaperTexture
import com.example.data.NotePrivacy
import com.example.data.NoteTemplateType
import com.example.data.NoteTrackerType
import com.example.data.PrivateNote
import com.example.data.PrivateNotesAiHelper
import com.example.data.formatNoteDateOnly
import com.example.data.formatNoteDateTimeShort
import com.example.data.parseNoteHexColorOrNull
import com.example.data.validatePrivateNoteInput
import com.example.ui.components.AnimatedStickyNoteSurface
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry
import com.example.util.MediaUtils
import com.example.util.NoteImageExporter
import com.example.viewmodel.NoteAiUiState
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

private val QUICK_NOTE_EMOJIS = listOf(
    "", "📝", "✨", "💛", "🌸", "🦋", "🌙", "☀️", "☕", "💌", "🎯", "💡", "📖", "🔥", "🙏", "🎓"
)

private data class EditorUiFlags(
    val designStudioOpen: Boolean = false,
    val aiPanelOpen: Boolean = false,
    val aiPrompt: String = "",
    val newChecklistText: String = "",
    val errorMessage: String? = null,
    val isCompressingPhoto: Boolean = false,
    val isExporting: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrivateNoteEditorScreen(
    initialNote: PrivateNote?,
    ownerId: String,
    customCollections: List<NoteCollection>,
    aiState: NoteAiUiState,
    defaultCollectionId: String? = null,
    defaultCollectionName: String? = null,
    onRunAi: (NoteAiAction, title: String, body: String, mood: NoteMood, prompt: String) -> Unit,
    onDismissAi: () -> Unit,
    onExportFeedback: (String) -> Unit,
    onSave: (note: PrivateNote, isNew: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        onDismissAi()
        onBack()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNew = initialNote == null || initialNote.id.isBlank()
    val noteKey = if (initialNote != null && initialNote.id.isNotBlank()) initialNote.id else "new_note"

    // Single immutable draft state object (avoids excessive remember delegates)
    var draft by remember(noteKey) {
        val now = System.currentTimeMillis()
        val seed = if (initialNote != null && initialNote.id.isNotBlank()) {
            initialNote.copy(
                noteDateLabel = initialNote.noteDateLabel.ifBlank { formatNoteDateOnly(now) },
                customColorHex = initialNote.customColorHex.ifBlank { "#FFF3A1" }
            )
        } else {
            PrivateNote(
                id = UUID.randomUUID().toString().replace("-", "").take(20),
                ownerId = ownerId,
                templateType = NoteTemplateType.STICKY_NOTE.name,
                customColorHex = "#FFF3A1",
                collectionId = defaultCollectionId?.takeIf { it.isNotBlank() } ?: "my_thoughts",
                collectionName = defaultCollectionName?.takeIf { it.isNotBlank() } ?: "My Thoughts",
                noteDateLabel = formatNoteDateOnly(now),
                calendarDateMs = now,
                createdAtMs = now,
                updatedAtMs = now
            )
        }
        mutableStateOf(seed)
    }
    var flags by remember(noteKey) { mutableStateOf(EditorUiFlags()) }
    val activeTemplate = NoteTemplateType.fromRaw(draft.templateType)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            flags = flags.copy(isCompressingPhoto = true)
            scope.launch {
                val compressed = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 640, quality = 68)
                if (compressed != null && compressed.length <= 180_000) {
                    draft = draft.copy(imageData = compressed)
                    flags = flags.copy(isCompressingPhoto = false, errorMessage = null)
                } else {
                    flags = flags.copy(isCompressingPhoto = false, errorMessage = "Could not attach photo. Try a smaller image.")
                }
            }
        }
    }

    fun finalizedNote(asDraft: Boolean): PrivateNote {
        val now = System.currentTimeMillis()
        return draft.copy(
            ownerId = ownerId,
            title = draft.title.trim(),
            body = draft.body.trim(),
            customColorHex = draft.customColorHex.trim(),
            shadowLevel = draft.shadowLevel.coerceIn(0, 4),
            textSizeSp = draft.textSizeSp.coerceIn(11f, 26f),
            noteDateLabel = draft.noteDateLabel.trim(),
            isDraft = asDraft,
            goalProgress = draft.goalProgress.coerceIn(0, 100),
            readingQuote = draft.readingQuote.trim(),
            readingReflection = draft.readingReflection.trim(),
            reminderTitle = draft.reminderTitle.trim(),
            createdAtMs = if (draft.createdAtMs > 0L) draft.createdAtMs else now,
            updatedAtMs = now
        )
    }

    fun pickDate(initialMs: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance()
        if (initialMs > 0L) cal.timeInMillis = initialMs
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val out = Calendar.getInstance()
                out.set(year, month, day, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), 0)
                out.set(Calendar.MILLISECOND, 0)
                onPicked(out.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun pickReminderDateTime() {
        val cal = Calendar.getInstance()
        if (draft.reminderAtMs > 0L) cal.timeInMillis = draft.reminderAtMs
        else cal.add(Calendar.HOUR_OF_DAY, 1)
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val chosen = Calendar.getInstance()
                        chosen.set(year, month, day, hour, minute, 0)
                        chosen.set(Calendar.MILLISECOND, 0)
                        draft = draft.copy(reminderAtMs = chosen.timeInMillis, reminderCompleted = false)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isNew) "New Note" else "Edit Note",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeTemplate.emoji} ${activeTemplate.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onDismissAi(); onBack() },
                        modifier = Modifier.testTag("note_editor_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close editor")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { draft = draft.copy(isPinned = !draft.isPinned) },
                        modifier = Modifier.testTag("note_editor_pin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = if (draft.isPinned) "Unpin note" else "Pin note",
                            tint = if (draft.isPinned) LiteraryGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { flags = flags.copy(designStudioOpen = !flags.designStudioOpen) },
                        modifier = Modifier.testTag("note_editor_studio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Toggle Design Studio",
                            tint = if (flags.designStudioOpen) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { flags = flags.copy(aiPanelOpen = !flags.aiPanelOpen) },
                        modifier = Modifier.testTag("note_editor_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = PrivateNotesAiHelper.AI_NAME,
                            tint = if (flags.aiPanelOpen) RosePoetry else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val err = validatePrivateNoteInput(draft.title, draft.body, draft.templateType, draft.checklistItems.isNotEmpty())
                            if (err != null) flags = flags.copy(errorMessage = err)
                            else onSave(finalizedNote(asDraft = true), isNew)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("note_editor_draft_button")
                    ) { Text("Draft", maxLines = 1) }
                    Button(
                        onClick = {
                            val err = validatePrivateNoteInput(draft.title, draft.body, draft.templateType, draft.checklistItems.isNotEmpty())
                            if (err != null) flags = flags.copy(errorMessage = err)
                            else onSave(finalizedNote(asDraft = false), isNew)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("note_editor_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isNew) "Save Note" else "Save Changes", maxLines = 1)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NoteTemplateSelectorStrip(
                selectedTemplate = activeTemplate,
                onSelect = { tpl ->
                    val nextTexture = when (tpl) {
                        NoteTemplateType.LINED_PAPER, NoteTemplateType.BOOK -> NotePaperTexture.LINED.name
                        NoteTemplateType.STUDY_PLAN -> NotePaperTexture.GRID.name
                        NoteTemplateType.NOTECARD -> NotePaperTexture.DOTS.name
                        else -> draft.paperTexture
                    }
                    draft = draft.copy(templateType = tpl.name, paperTexture = nextTexture)
                    flags = flags.copy(errorMessage = null)
                    if (tpl == NoteTemplateType.AI_DRAWN) {
                        flags = flags.copy(aiPanelOpen = true)
                    }
                }
            )

            AnimatedStickyNoteSurface(
                title = draft.title,
                body = draft.body.ifBlank {
                    if (draft.checklistItems.isNotEmpty()) {
                        draft.checklistItems.joinToString("\n") { "${if (it.checked) "☑" else "☐"} ${it.text}" }
                    } else "Write your note..."
                },
                colorKey = draft.colorKey,
                customColorHex = draft.customColorHex,
                fontStyleKey = draft.fontStyle,
                paperTextureKey = draft.paperTexture,
                borderStyleKey = draft.borderStyle,
                shadowLevel = draft.shadowLevel,
                textSizeSp = draft.textSizeSp,
                textOffsetX = draft.textOffsetX,
                textOffsetY = draft.textOffsetY,
                stickers = draft.stickers,
                emoji = draft.emoji,
                dateLabel = draft.noteDateLabel,
                imageData = draft.imageData,
                moodKey = draft.mood,
                isPinned = draft.isPinned,
                subtitleBadge = "${activeTemplate.emoji} ${activeTemplate.label}",
                privacyLabel = NotePrivacy.fromRaw(draft.privacy).label,
                maxBodyLines = if (activeTemplate == NoteTemplateType.STICKY_NOTE) 6 else 10,
                enableDragText = flags.designStudioOpen,
                onTextOffsetDragged = { dx, dy ->
                    draft = draft.copy(
                        textOffsetX = (draft.textOffsetX + dx).coerceIn(-120f, 120f),
                        textOffsetY = (draft.textOffsetY + dy).coerceIn(-90f, 90f)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            flags.errorMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (flags.aiPanelOpen) {
                PrincessJoyAiCard(
                    aiState = aiState,
                    customPrompt = flags.aiPrompt,
                    onPromptChange = { flags = flags.copy(aiPrompt = it) },
                    onRunAi = { action ->
                        onRunAi(action, draft.title, draft.body, NoteMood.fromRaw(draft.mood), flags.aiPrompt)
                    },
                    onApply = { suggestion ->
                        draft = applyPrincessJoySuggestion(draft, suggestion)
                        flags = flags.copy(errorMessage = null)
                        onDismissAi()
                    },
                    onDismiss = onDismissAi
                )
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { draft = draft.copy(title = it.take(160)); flags = flags.copy(errorMessage = null) },
                label = { Text("Title (optional)") },
                placeholder = { Text("Leave blank to show your first line on the wall") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_editor_title_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = draft.body,
                    onValueChange = {
                        draft = draft.copy(body = it.take(activeTemplate.maxBodyChars))
                        flags = flags.copy(errorMessage = null)
                    },
                    label = { Text("Content") },
                    placeholder = { Text("Write your note, poem, chapter, or plan...") },
                    minLines = if (activeTemplate == NoteTemplateType.BOOK) 8 else if (activeTemplate == NoteTemplateType.STICKY_NOTE) 3 else 5,
                    maxLines = if (activeTemplate == NoteTemplateType.BOOK) 20 else 12,
                    supportingText = {
                        val countText = "${draft.body.length} / ${activeTemplate.maxBodyChars}"
                        Text(
                            text = if (activeTemplate == NoteTemplateType.STICKY_NOTE && draft.body.length >= 200) {
                                "$countText — Sticky Note is compact! Switch to Paper or Book for longer writing."
                            } else countText,
                            color = if (activeTemplate == NoteTemplateType.STICKY_NOTE && draft.body.length >= 220) RosePoetry else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_editor_body_input")
                )
            }

            NoteChecklistEditorCard(
                items = draft.checklistItems,
                newItemText = flags.newChecklistText,
                onNewItemTextChange = { flags = flags.copy(newChecklistText = it.take(200)) },
                onAddItem = {
                    val text = flags.newChecklistText.trim()
                    if (text.isNotEmpty() && draft.checklistItems.size < 50) {
                        draft = draft.copy(
                            checklistItems = draft.checklistItems + NoteChecklistItem(
                                id = UUID.randomUUID().toString().take(8),
                                text = text,
                                checked = false
                            )
                        )
                        flags = flags.copy(newChecklistText = "", errorMessage = null)
                    }
                },
                onToggleItem = { id ->
                    draft = draft.copy(
                        checklistItems = draft.checklistItems.map { if (it.id == id) it.copy(checked = !it.checked) else it }
                    )
                },
                onRemoveItem = { id ->
                    draft = draft.copy(checklistItems = draft.checklistItems.filterNot { it.id == id })
                }
            )

            Text("Emoji, Calendar Date & Photo", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QUICK_NOTE_EMOJIS.forEach { e ->
                    val selected = draft.emoji == e
                    Surface(
                        shape = CircleShape,
                        color = if (selected) LavenderAccent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.5.dp, LavenderAccent) else null,
                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable { draft = draft.copy(emoji = e) }
                    ) { Box(contentAlignment = Alignment.Center) { Text(if (e.isEmpty()) "∅" else e, fontSize = 18.sp) } }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        pickDate(draft.calendarDateMs.takeIf { it > 0L } ?: System.currentTimeMillis()) { ms ->
                            draft = draft.copy(calendarDateMs = ms, noteDateLabel = formatNoteDateOnly(ms))
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(draft.noteDateLabel.ifBlank { "Calendar Date" }, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !flags.isCompressingPhoto,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("note_editor_photo_button")
                ) {
                    if (flags.isCompressingPhoto) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (draft.imageData == null) "Add Photo" else "Change", maxLines = 1)
                }
                if (draft.imageData != null) {
                    IconButton(onClick = { draft = draft.copy(imageData = null) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = RosePoetry)
                    }
                }
            }

            NoteColorSelectorSection(
                colorKey = draft.colorKey,
                customColorHex = draft.customColorHex,
                onSelectPreset = { draft = draft.copy(colorKey = it) },
                onChangeCustomHex = { draft = draft.copy(customColorHex = it) }
            )

            Text("Font Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NoteFontStyle.entries.forEach { f ->
                    FilterChip(
                        selected = draft.fontStyle == f.name,
                        onClick = { draft = draft.copy(fontStyle = f.name) },
                        label = { Text(f.label) }
                    )
                }
            }

            NoteDesignStudioPanel(
                draft = draft,
                open = flags.designStudioOpen,
                isExporting = flags.isExporting,
                onToggleOpen = { flags = flags.copy(designStudioOpen = it) },
                onUpdateDraft = { draft = it },
                onExport = {
                    flags = flags.copy(isExporting = true)
                    scope.launch {
                        val res = NoteImageExporter.exportToGallery(context, finalizedNote(asDraft = false))
                        flags = flags.copy(isExporting = false)
                        res.onSuccess { onExportFeedback("Saved note PNG to $it!") }
                            .onFailure { onExportFeedback(it.localizedMessage ?: "Export failed.") }
                    }
                }
            )

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(18.dp))
                Text("Folder", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DEFAULT_NOTE_COLLECTIONS.forEach { spec ->
                    FilterChip(
                        selected = draft.collectionId == spec.id,
                        onClick = { draft = draft.copy(collectionId = spec.id, collectionName = spec.name) },
                        label = { Text("${spec.emoji} ${spec.name}") }
                    )
                }
                customCollections.forEach { col ->
                    FilterChip(
                        selected = draft.collectionId == col.id,
                        onClick = { draft = draft.copy(collectionId = col.id, collectionName = col.name) },
                        label = { Text("${col.emoji} ${col.name}") }
                    )
                }
            }

            Text("Privacy & Sharing Default", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NotePrivacy.entries.forEach { p ->
                    FilterChip(
                        selected = draft.privacy == p.name,
                        onClick = { draft = draft.copy(privacy = p.name) },
                        leadingIcon = if (p == NotePrivacy.ONLY_ME) {
                            { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else null,
                        label = { Text(p.label) }
                    )
                }
            }
            Text(
                NotePrivacy.fromRaw(draft.privacy).description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            NoteTrackersEditorSection(
                draft = draft,
                onUpdateDraft = { draft = it },
                onPickGoalDate = {
                    pickDate(draft.goalTargetDateMs) { ms -> draft = draft.copy(goalTargetDateMs = ms) }
                },
                onPickReminder = ::pickReminderDateTime
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun applyPrincessJoySuggestion(draft: PrivateNote, suggestion: NoteAiSuggestion): PrivateNote {
    val text = suggestion.outputText.trim()
    val newChecklist = if (suggestion.suggestedChecklist.isNotEmpty()) {
        draft.checklistItems + suggestion.suggestedChecklist.map {
            NoteChecklistItem(id = UUID.randomUUID().toString().take(8), text = it, checked = false)
        }
    } else draft.checklistItems
    return when (suggestion.action) {
        NoteAiAction.SUGGEST_TITLE -> draft.copy(title = text.take(160))
        NoteAiAction.FIX_GRAMMAR,
        NoteAiAction.IMPROVE_WRITING,
        NoteAiAction.MAKE_POETIC -> draft.copy(body = text.take(NoteTemplateType.fromRaw(draft.templateType).maxBodyChars))
        NoteAiAction.SHORT_CAPTION -> draft.copy(
            body = if (draft.body.isBlank()) text else "${draft.body}\n\n$text"
        )
        NoteAiAction.SUGGEST_COLOR -> draft.copy(
            colorKey = suggestion.suggestedColor?.name ?: draft.colorKey
        )
        NoteAiAction.SUGGEST_LAYOUT -> draft.copy(
            colorKey = suggestion.suggestedColor?.name ?: draft.colorKey,
            fontStyle = suggestion.suggestedFont?.name ?: draft.fontStyle,
            paperTexture = suggestion.suggestedTexture?.name ?: draft.paperTexture,
            borderStyle = suggestion.suggestedBorder?.name ?: draft.borderStyle
        )
        NoteAiAction.DRAW_TEMPLATE,
        NoteAiAction.BUILD_STUDY_PLAN -> draft.copy(
            templateType = suggestion.suggestedTemplate?.name ?: draft.templateType,
            body = text.take(50_000),
            colorKey = suggestion.suggestedColor?.name ?: draft.colorKey,
            fontStyle = suggestion.suggestedFont?.name ?: draft.fontStyle,
            paperTexture = suggestion.suggestedTexture?.name ?: draft.paperTexture,
            borderStyle = suggestion.suggestedBorder?.name ?: draft.borderStyle,
            checklistItems = newChecklist
        )
        else -> draft.copy(body = if (draft.body.isBlank()) text else "${draft.body}\n\n$text")
    }
}

@Composable
private fun NoteTemplateSelectorStrip(
    selectedTemplate: NoteTemplateType,
    onSelect: (NoteTemplateType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Template", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NoteTemplateType.entries.forEach { tpl ->
                FilterChip(
                    selected = selectedTemplate == tpl,
                    onClick = { onSelect(tpl) },
                    label = { Text("${tpl.emoji} ${tpl.label}") }
                )
            }
        }
        Text(
            selectedTemplate.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NoteChecklistEditorCard(
    items: List<NoteChecklistItem>,
    newItemText: String,
    onNewItemTextChange: (String) -> Unit,
    onAddItem: () -> Unit,
    onToggleItem: (String) -> Unit,
    onRemoveItem: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("☑️ Checklist / To-Do", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (items.isNotEmpty()) {
                    Text(
                        "${items.count { it.checked }}/${items.size} done",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess
                    )
                }
            }
            items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = item.checked, onCheckedChange = { onToggleItem(item.id) })
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodySmall,
                        textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                        color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onRemoveItem(item.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove item", tint = RosePoetry, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newItemText,
                    onValueChange = onNewItemTextChange,
                    placeholder = { Text("Add checkable item...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(enabled = newItemText.isNotBlank(), onClick = onAddItem) {
                    Icon(Icons.Default.Add, contentDescription = "Add checklist item", tint = LavenderAccent)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteColorSelectorSection(
    colorKey: String,
    customColorHex: String,
    onSelectPreset: (String) -> Unit,
    onChangeCustomHex: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Note Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteColorPreset.entries.forEach { preset ->
                val selected = colorKey == preset.name
                val swatchColor = if (preset == NoteColorPreset.CUSTOM) {
                    Color(parseNoteHexColorOrNull(customColorHex) ?: preset.bgHex)
                } else Color(preset.bgHex)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = swatchColor,
                    border = BorderStroke(
                        if (selected) 2.5.dp else 1.dp,
                        if (selected) LavenderAccent else Color.Black.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable { onSelectPreset(preset.name) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = Color(preset.inkHex), modifier = Modifier.size(14.dp))
                        Text(preset.label, style = MaterialTheme.typography.labelSmall, color = Color(preset.inkHex))
                    }
                }
            }
        }
        if (colorKey == NoteColorPreset.CUSTOM.name) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CUSTOM_NOTE_HEX_SWATCHES.forEach { hex ->
                    val c = Color(parseNoteHexColorOrNull(hex) ?: 0xFFFFF3A1)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (customColorHex.equals(hex, true)) 2.5.dp else 1.dp, if (customColorHex.equals(hex, true)) LavenderAccent else Color.Gray, CircleShape)
                            .clickable { onChangeCustomHex(hex) }
                    )
                }
            }
            OutlinedTextField(
                value = customColorHex,
                onValueChange = { onChangeCustomHex(it.take(9)) },
                label = { Text("Custom Hex Color (e.g., #E9D5FF)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PrincessJoyAiCard(
    aiState: NoteAiUiState,
    customPrompt: String,
    onPromptChange: (String) -> Unit,
    onRunAi: (NoteAiAction) -> Unit,
    onApply: (NoteAiSuggestion) -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "👑 ${PrivateNotesAiHelper.AI_NAME}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = RosePoetry
                )
                Text("4th AI • Notes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "Ask Princess Joy to design a template, build a study plan, polish your writing, or suggest colors. Nothing changes unless you tap Apply.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = customPrompt,
                onValueChange = { onPromptChange(it.take(240)) },
                placeholder = { Text("Describe a template or study plan (e.g. Math exam week)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NoteAiAction.entries.filter { it != NoteAiAction.SMART_FIND && it != NoteAiAction.DRAFT_FORM }.forEach { action ->
                    FilterChip(
                        selected = false,
                        onClick = { onRunAi(action) },
                        label = { Text("${action.emoji} ${action.label}", fontSize = 12.sp) }
                    )
                }
            }
            when (aiState) {
                NoteAiUiState.Idle -> Unit
                NoteAiUiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("${PrivateNotesAiHelper.AI_NAME} is working…", style = MaterialTheme.typography.bodySmall)
                }
                is NoteAiUiState.Error -> Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                is NoteAiUiState.Ready -> {
                    val s = aiState.suggestion
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${s.action.emoji} ${s.action.label}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(s.outputText, style = MaterialTheme.typography.bodySmall)
                            if (s.suggestedChecklist.isNotEmpty()) {
                                Text("Checklist items: ${s.suggestedChecklist.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onApply(s) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Apply") }
                                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Dismiss") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteDesignStudioPanel(
    draft: PrivateNote,
    open: Boolean,
    isExporting: Boolean,
    onToggleOpen: (Boolean) -> Unit,
    onUpdateDraft: (PrivateNote) -> Unit,
    onExport: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Note Design Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Switch(checked = open, onCheckedChange = onToggleOpen)
            }
            if (open) {
                Text("Paper Texture", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NotePaperTexture.entries.forEach { t ->
                        FilterChip(selected = draft.paperTexture == t.name, onClick = { onUpdateDraft(draft.copy(paperTexture = t.name)) }, label = { Text(t.label) })
                    }
                }
                Text("Border & Tape Style", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoteBorderStyle.entries.forEach { b ->
                        FilterChip(selected = draft.borderStyle == b.name, onClick = { onUpdateDraft(draft.copy(borderStyle = b.name)) }, label = { Text(b.label) })
                    }
                }
                Text("Text Size: ${draft.textSizeSp.toInt()} sp", style = MaterialTheme.typography.labelSmall)
                Slider(value = draft.textSizeSp, onValueChange = { onUpdateDraft(draft.copy(textSizeSp = it)) }, valueRange = 12f..24f)
                Text("Shadow Depth: ${draft.shadowLevel}", style = MaterialTheme.typography.labelSmall)
                Slider(value = draft.shadowLevel.toFloat(), onValueChange = { onUpdateDraft(draft.copy(shadowLevel = it.toInt())) }, valueRange = 0f..4f, steps = 3)
                Text("Stickers (max 6)", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NOTE_STICKER_PALETTE.forEach { st ->
                        val active = st in draft.stickers
                        Surface(
                            shape = CircleShape,
                            color = if (active) LavenderAccent.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(48.dp).clip(CircleShape).clickable {
                                val next = draft.stickers.toMutableList()
                                if (active) next.remove(st) else if (next.size < 6) next.add(st)
                                onUpdateDraft(draft.copy(stickers = next))
                            }
                        ) { Box(contentAlignment = Alignment.Center) { Text(st, fontSize = 18.sp) } }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUpdateDraft(draft.copy(textOffsetX = 0f, textOffsetY = 0f)) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp)); Text("Reset Pos")
                    }
                    Button(onClick = onExport, enabled = !isExporting, modifier = Modifier.heightIn(min = 48.dp)) {
                        if (isExporting) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        else Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp)); Text("Export PNG")
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteTrackersEditorSection(
    draft: PrivateNote,
    onUpdateDraft: (PrivateNote) -> Unit,
    onPickGoalDate: () -> Unit,
    onPickReminder: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Mood & Tracker", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NoteMood.entries.forEach { m ->
                FilterChip(selected = draft.mood == m.name, onClick = { onUpdateDraft(draft.copy(mood = m.name)) }, label = { Text("${m.emoji} ${m.label}") })
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NoteTrackerType.entries.forEach { t ->
                FilterChip(selected = draft.trackerType == t.name, onClick = { onUpdateDraft(draft.copy(trackerType = t.name)) }, label = { Text("${t.emoji} ${t.label}") })
            }
        }
        when (NoteTrackerType.fromRaw(draft.trackerType)) {
            NoteTrackerType.IDEA -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NoteIdeaStatus.entries.forEach { st ->
                    FilterChip(selected = draft.ideaStatus == st.name, onClick = { onUpdateDraft(draft.copy(ideaStatus = st.name)) }, label = { Text(st.label) })
                }
            }
            NoteTrackerType.GOAL -> {
                OutlinedButton(onClick = onPickGoalDate, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (draft.goalTargetDateMs > 0L) "Target: ${formatNoteDateOnly(draft.goalTargetDateMs)}" else "Set Target Date")
                }
                Text("Progress: ${draft.goalProgress}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = draft.goalProgress.toFloat(), onValueChange = { onUpdateDraft(draft.copy(goalProgress = it.toInt())) }, valueRange = 0f..100f)
            }
            NoteTrackerType.READING -> {
                OutlinedTextField(value = draft.readingQuote, onValueChange = { onUpdateDraft(draft.copy(readingQuote = it.take(600))) }, label = { Text("Saved Quote") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = draft.readingReflection, onValueChange = { onUpdateDraft(draft.copy(readingReflection = it.take(1200))) }, label = { Text("Reflection") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
            else -> Unit
        }
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Alarm, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                    Text("Reminder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onPickReminder, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (draft.reminderAtMs > 0L) formatNoteDateTimeShort(draft.reminderAtMs) else "Set Reminder Date & Time")
                    }
                    if (draft.reminderAtMs > 0L) {
                        TextButton(onClick = { onUpdateDraft(draft.copy(reminderAtMs = 0L, reminderTitle = "", reminderCompleted = false)) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Clear", color = RosePoetry)
                        }
                    }
                }
                if (draft.reminderAtMs > 0L) {
                    OutlinedTextField(value = draft.reminderTitle, onValueChange = { onUpdateDraft(draft.copy(reminderTitle = it.take(120))) }, label = { Text("Reminder Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = draft.reminderCompleted, onCheckedChange = { onUpdateDraft(draft.copy(reminderCompleted = it)) })
                        Text("Done", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
