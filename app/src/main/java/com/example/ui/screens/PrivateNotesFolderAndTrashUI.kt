package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.NoteColorPreset
import com.example.data.NotePrivacy
import com.example.data.NoteTemplateType
import com.example.data.PrivateNote
import com.example.data.TRASH_RETENTION_DAYS
import com.example.data.displayTitleOrSnippet
import com.example.data.formatNoteDateOnly
import com.example.data.formatNoteDateTimeShort
import com.example.data.trashDaysRemaining
import com.example.ui.components.AnimatedStickyNoteSurface
import com.example.ui.components.PrivateNoteGridCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry

data class FolderBrowserItem(
    val id: String,
    val name: String,
    val emoji: String,
    val colorKey: String,
    val isCustom: Boolean,
    val noteCount: Int
)

@Composable
fun PrivateNotesSummaryStrip(
    notesCount: Int,
    foldersCount: Int,
    formsCount: Int,
    trashCount: Int,
    onTapNotes: () -> Unit,
    onTapForms: () -> Unit,
    onTapTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryMetricPill(
            emoji = "📝",
            value = notesCount.toString(),
            label = "Notes",
            accent = LavenderAccent,
            onClick = onTapNotes,
            modifier = Modifier.weight(1f).testTag("summary_notes_pill")
        )
        SummaryMetricPill(
            emoji = "📂",
            value = foldersCount.toString(),
            label = "Folders",
            accent = LiteraryGold,
            onClick = onTapNotes,
            modifier = Modifier.weight(1f).testTag("summary_folders_pill")
        )
        SummaryMetricPill(
            emoji = "📋",
            value = formsCount.toString(),
            label = "Forms",
            accent = EmeraldSuccess,
            onClick = onTapForms,
            modifier = Modifier.weight(1f).testTag("summary_forms_pill")
        )
        SummaryMetricPill(
            emoji = "🗑️",
            value = trashCount.toString(),
            label = "Trash",
            accent = RosePoetry,
            onClick = onTapTrash,
            modifier = Modifier.weight(1f).testTag("summary_trash_pill")
        )
    }
}

@Composable
private fun SummaryMetricPill(
    emoji: String,
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$emoji $value",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FolderShelfSection(
    folders: List<FolderBrowserItem>,
    onOpenFolder: (FolderBrowserItem) -> Unit,
    onNewFolder: () -> Unit,
    onRenameFolder: (FolderBrowserItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(18.dp))
                Text("Folders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "(${folders.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onNewFolder,
                modifier = Modifier.heightIn(min = 48.dp).testTag("new_folder_button")
            ) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Folder")
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            folders.forEach { folder ->
                val preset = NoteColorPreset.fromRaw(folder.colorKey)
                val bg = Color(preset.bgHex)
                val ink = Color(preset.inkHex)
                val accent = Color(preset.accentHex)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .width(156.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenFolder(folder) }
                        .testTag("folder_card_${folder.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("📂 ${folder.emoji}", fontSize = 18.sp)
                            if (folder.isCustom) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(ink.copy(alpha = 0.08f))
                                        .clickable { onRenameFolder(folder) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Rename ${folder.name}",
                                        tint = ink,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (folder.noteCount == 1) "1 note inside" else "${folder.noteCount} notes inside",
                            style = MaterialTheme.typography.labelSmall,
                            color = ink.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullFolderDetailView(
    folder: FolderBrowserItem,
    folderNotes: List<PrivateNote>,
    onBack: () -> Unit,
    onCreateNoteInFolder: () -> Unit,
    onAddExistingNotes: () -> Unit,
    onRenameFolder: () -> Unit,
    onDeleteFolder: () -> Unit,
    onOpenNote: (PrivateNote) -> Unit
) {
    BackHandler(onBack = onBack)

    val preset = NoteColorPreset.fromRaw(folder.colorKey)
    val bg = Color(preset.bgHex)
    val ink = Color(preset.inkHex)
    val accent = Color(preset.accentHex)

    Column(modifier = Modifier.fillMaxSize()) {
        // Folder Banner Header
        Surface(
            color = bg,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("folder_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to folders", tint = ink)
                    }
                    Text("📂", fontSize = 26.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${folder.emoji} ${folder.name}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${folderNotes.size} note(s) in this folder",
                            style = MaterialTheme.typography.labelSmall,
                            color = ink.copy(alpha = 0.72f)
                        )
                    }
                    if (folder.isCustom) {
                        IconButton(onClick = onRenameFolder, modifier = Modifier.testTag("folder_rename_button")) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename folder", tint = ink)
                        }
                        IconButton(onClick = onDeleteFolder, modifier = Modifier.testTag("folder_delete_button")) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove folder", tint = RosePoetry)
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onCreateNoteInFolder,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("folder_new_note_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Note Here")
                    }
                    OutlinedButton(
                        onClick = onAddExistingNotes,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ink),
                        border = BorderStroke(1.dp, ink.copy(alpha = 0.35f)),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("folder_add_existing_button")
                    ) {
                        Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Existing Notes")
                    }
                }
            }
        }

        if (folderNotes.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = accent, modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(10.dp))
                Text("This folder is empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Create a fresh note right inside \"${folder.name}\" or tap \"Add Existing Notes\" to organize your saved notes here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onCreateNoteInFolder, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("New Note")
                    }
                    OutlinedButton(onClick = onAddExistingNotes, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Add Notes")
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 92.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(2) }) {
                    Text(
                        text = "Notes inside ${folder.name}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                itemsIndexed(folderNotes, key = { _, n -> "fld_${n.id}" }) { idx, note ->
                    PrivateNoteGridCard(note = note, index = idx, onClick = { onOpenNote(note) })
                }
            }
        }
    }
}

@Composable
fun RenameNoteFolderDialog(
    folder: FolderBrowserItem,
    onDismiss: () -> Unit,
    onSave: (newName: String, newEmoji: String, newColorKey: String) -> Unit
) {
    var name by remember(folder.id) { mutableStateOf(folder.name) }
    var emoji by remember(folder.id) { mutableStateOf(folder.emoji) }
    var colorKey by remember(folder.id) { mutableStateOf(folder.colorKey) }
    val emojis = listOf("📁", "📂", "💭", "🌟", "📝", "💌", "🎯", "🎨", "🌸", "☕", "📚", "🔥")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(48) },
                    label = { Text("New Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_folder_input")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emojis.forEach { e ->
                        Surface(
                            shape = CircleShape,
                            color = if (emoji == e) LavenderAccent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(48.dp).clip(CircleShape).clickable { emoji = e }
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text(e, fontSize = 18.sp) }
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NoteColorPreset.entries.filter { it != NoteColorPreset.CUSTOM }.forEach { preset ->
                        FilterChip(
                            selected = colorKey == preset.name,
                            onClick = { colorKey = preset.name },
                            label = { Text(preset.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().length >= 2,
                onClick = { onSave(name.trim(), emoji, colorKey) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("rename_folder_confirm")
            ) { Text("Save Name") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@Composable
fun AddExistingNotesToFolderDialog(
    folderName: String,
    candidateNotes: List<PrivateNote>,
    onDismiss: () -> Unit,
    onConfirmAdd: (List<PrivateNote>) -> Unit
) {
    val selectedIds = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Notes to \"$folderName\"") },
        text = {
            if (candidateNotes.isEmpty()) {
                Text(
                    "All of your active notes are already inside this folder (or create a new note first!).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(candidateNotes, key = { it.id }) { note ->
                        val checked = note.id in selectedIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) LavenderAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(note.id) else selectedIds.add(note.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) { if (note.id !in selectedIds) selectedIds.add(note.id) }
                                        else selectedIds.remove(note.id)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        displayTitleOrSnippet(note.title, note.body),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "Currently in: ${note.collectionName.ifBlank { "My Thoughts" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedIds.isNotEmpty(),
                onClick = { onConfirmAdd(candidateNotes.filter { it.id in selectedIds }) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (selectedIds.isEmpty()) "Add Notes" else "Add (${selectedIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@Composable
fun MoveToTrashConfirmDialog(
    note: PrivateNote,
    onDismiss: () -> Unit,
    onConfirmMoveToTrash: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = RosePoetry) },
        title = { Text("Move to Trash?") },
        text = {
            Text(
                "\"${displayTitleOrSnippet(note.title, note.body)}\" will disappear from your Notes immediately and stay safely in Trash for $TRASH_RETENTION_DAYS days.\n\nYou can open Trash anytime before the countdown ends to Recover it.",
                style = MaterialTheme.typography.bodySmall
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmMoveToTrash,
                colors = ButtonDefaults.buttonColors(containerColor = RosePoetry),
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_move_to_trash_button")
            ) {
                Text("Move to Trash")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Keep Note")
            }
        }
    )
}

@Composable
fun TrashNotePreviewDialog(
    note: PrivateNote,
    onDismiss: () -> Unit,
    onRecover: () -> Unit,
    onRequestDeleteForever: () -> Unit
) {
    val daysLeft = trashDaysRemaining(note.deletedAtMs)
    val urgent = daysLeft <= 5
    val badgeColor = if (urgent) MaterialTheme.colorScheme.error else LiteraryGold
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
                            text = "Trash Preview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Removed ${formatNoteDateOnly(note.deletedAtMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = badgeColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = badgeColor)
                            Text(
                                text = if (daysLeft == 0) "Expires today — recover now to keep this note."
                                else "$daysLeft day(s) remaining before permanent cleanup.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeColor
                            )
                        }
                    }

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
                        isPinned = false,
                        isDraft = note.isDraft,
                        privacyLabel = NotePrivacy.fromRaw(note.privacy).label,
                        subtitleBadge = "${template.emoji} ${note.collectionName}",
                        maxBodyLines = Int.MAX_VALUE,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Surface(tonalElevation = 4.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRecover,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trash_recover_button")
                        ) {
                            Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Recover Note")
                        }
                        OutlinedButton(
                            onClick = onRequestDeleteForever,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("trash_delete_forever_button")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Erase")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArchiveTrashSectionV2(
    archived: List<PrivateNote>,
    trashed: List<PrivateNote>,
    onRestore: (PrivateNote) -> Unit,
    onRequestSoftDelete: (PrivateNote) -> Unit,
    onOpenArchivedNote: (PrivateNote) -> Unit,
    onOpenTrashedNote: (PrivateNote) -> Unit,
    onRequestPermanentDelete: (PrivateNote) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(RosePoetry.copy(alpha = 0.16f), LiteraryGold.copy(alpha = 0.14f))
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = RosePoetry)
                        Column {
                            Text(
                                "30-Day Safety Trash",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Removed notes hide from your wall and wait here for $TRASH_RETENTION_DAYS days. Tap any item to preview & recover.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text("📦 Archive (${archived.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
        if (archived.isEmpty()) {
            item {
                Text(
                    "Nothing tucked away in Archive right now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(archived, key = { "arch_${it.id}" }) { note ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().clickable { onOpenArchivedNote(note) }
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(displayTitleOrSnippet(note.title, note.body), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "📁 ${note.collectionName} • ${formatNoteDateTimeShort(note.createdAtMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onRestore(note) }) {
                        Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restore to Notes", tint = EmeraldSuccess)
                    }
                    IconButton(onClick = { onRequestSoftDelete(note) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Move to Trash", tint = RosePoetry)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))
            Text("🗑️ Trash Bin (${trashed.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        if (trashed.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Your Trash Bin is spotless! Any note you remove will appear here with a 30-day recovery timer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
        items(trashed, key = { "trash_${it.id}" }) { note ->
            val daysLeft = trashDaysRemaining(note.deletedAtMs)
            val urgent = daysLeft <= 5
            val countdownTint = if (urgent) MaterialTheme.colorScheme.error else LiteraryGold
            Surface(
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, countdownTint.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTrashedNote(note) }
                    .testTag("trash_item_${note.id}")
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            displayTitleOrSnippet(note.title, note.body),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = countdownTint.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (daysLeft == 0) "Expires today" else "$daysLeft day(s) left",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = countdownTint,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Removed ${formatNoteDateOnly(note.deletedAtMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(onClick = { onRestore(note) }) {
                        Icon(Icons.Default.RestoreFromTrash, contentDescription = "Recover note", tint = EmeraldSuccess)
                    }
                    IconButton(onClick = { onRequestPermanentDelete(note) }) {
                        Icon(Icons.Default.DeleteForever, contentDescription = "Erase permanently", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
