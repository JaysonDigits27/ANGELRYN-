package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.Book
import com.example.data.CollaborativePoem
import com.example.data.Conversation
import com.example.data.GroupDailyQuestion
import com.example.data.GroupEvent
import com.example.data.GroupReadingItem
import com.example.data.PoemPermissionRequest
import com.example.data.Post
import com.example.data.formatMmSs
import com.example.data.isGroupStaff
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry
import com.example.util.VoiceNoteRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GroupCreativeHubDialog(
    conversation: Conversation,
    currentUserId: String,
    collabPoems: List<CollaborativePoem>,
    dailyQuestions: List<GroupDailyQuestion>,
    readingRoomItems: List<GroupReadingItem>,
    groupEvents: List<GroupEvent>,
    poemRequests: List<PoemPermissionRequest>,
    shareablePosts: List<Post>,
    shareableBooks: List<Book>,
    onStartCollabPoem: (title: String, theme: String, openingStanza: String) -> Unit,
    onAddStanza: (CollaborativePoem, String) -> Unit,
    onPostDailyQuestion: (String) -> Unit,
    onAnswerDailyQuestion: (GroupDailyQuestion, String) -> Unit,
    onShareToReadingRoom: (itemType: String, refId: String, title: String, authorName: String, excerpt: String) -> Unit,
    onCreateGroupEvent: (title: String, desc: String, eventType: String, scheduledAtLabel: String) -> Unit,
    onToggleEventRsvp: (GroupEvent) -> Unit,
    onRespondPoemRequest: (PoemPermissionRequest, Boolean) -> Unit,
    onOpenPoemDraftFromMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isStaff = conversation.isGroupStaff(currentUserId)
    var tab by remember { mutableStateOf("PoetryTogether") }

    var newPoemTitle by remember { mutableStateOf("") }
    var newPoemTheme by remember { mutableStateOf("Filipino Poetry") }
    var newPoemStanza by remember { mutableStateOf("") }
    var stanzaDrafts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    var qotdPrompt by remember { mutableStateOf("") }
    var qotdReplies by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    var readingPickerVisible by remember { mutableStateOf(false) }
    var inspectingReadingItem by remember { mutableStateOf<GroupReadingItem?>(null) }

    var evTitle by remember { mutableStateOf("") }
    var evDesc by remember { mutableStateOf("") }
    var evType by remember { mutableStateOf("Poetry Session") }
    var evWhen by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, null, tint = LiteraryGold)
                Text("Literary Group Studio", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "PoetryTogether" to "Poetry Together",
                        "QOTD" to "Daily QOTD",
                        "ReadingRoom" to "Reading Room",
                        "Events" to "Events",
                        "PoemRequests" to "Msg→Poem (${poemRequests.count { it.status == "PENDING" && it.authorId == currentUserId }})"
                    ).forEach { (k, l) ->
                        FilterChip(selected = tab == k, onClick = { tab = k }, label = { Text(l) })
                    }
                }

                LazyColumn(
                    modifier = Modifier.heightIn(min = 160.dp, max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (tab) {
                        "PoetryTogether" -> {
                            item {
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Start Collaborative Poem", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        OutlinedTextField(value = newPoemTitle, onValueChange = { newPoemTitle = it }, label = { Text("Poem Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = newPoemTheme, onValueChange = { newPoemTheme = it }, label = { Text("Theme / Genre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = newPoemStanza, onValueChange = { newPoemStanza = it }, label = { Text("Opening Stanza") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                                        Button(
                                            onClick = {
                                                onStartCollabPoem(newPoemTitle.trim(), newPoemTheme.trim(), newPoemStanza.trim())
                                                newPoemTitle = ""
                                                newPoemStanza = ""
                                            },
                                            enabled = newPoemTitle.isNotBlank() && newPoemStanza.isNotBlank()
                                        ) { Text("Launch Collaborative Poem") }
                                    }
                                }
                            }
                            items(collabPoems, key = { "cp_${it.id}" }) { poem ->
                                val draftStanza = stanzaDrafts[poem.id] ?: ""
                                Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.4f))) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(poem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Theme: ${poem.theme} • ${poem.stanzas.size} stanza(s)", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                                        poem.stanzas.forEachIndexed { idx, s ->
                                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                                Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                                                    Text(s.lines, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                                                    Text("— Stanza ${idx + 1} by ${s.authorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                        if (!poem.completed) {
                                            OutlinedTextField(
                                                value = draftStanza,
                                                onValueChange = { stanzaDrafts = stanzaDrafts + (poem.id to it) },
                                                label = { Text("Add next stanza...") },
                                                maxLines = 3,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Button(
                                                onClick = {
                                                    onAddStanza(poem, draftStanza.trim())
                                                    stanzaDrafts = stanzaDrafts - poem.id
                                                },
                                                enabled = draftStanza.trim().isNotEmpty()
                                            ) { Text("Append My Stanza") }
                                        }
                                    }
                                }
                            }
                        }

                        "QOTD" -> {
                            if (isStaff) {
                                item {
                                    Card(shape = RoundedCornerShape(14.dp)) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Post Question of the Day", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            OutlinedTextField(value = qotdPrompt, onValueChange = { qotdPrompt = it }, label = { Text("Daily Prompt Question") }, modifier = Modifier.fillMaxWidth())
                                            Button(
                                                onClick = {
                                                    onPostDailyQuestion(qotdPrompt.trim())
                                                    qotdPrompt = ""
                                                },
                                                enabled = qotdPrompt.isNotBlank()
                                            ) { Text("Post QOTD") }
                                        }
                                    }
                                }
                            }
                            if (dailyQuestions.isEmpty()) {
                                item { Text("No Question of the Day posted yet. Group admins & moderators can launch today's prompt.", style = MaterialTheme.typography.bodySmall) }
                            }
                            items(dailyQuestions, key = { "qotd_${it.id}" }) { qotd ->
                                val replyText = qotdReplies[qotd.id] ?: ""
                                Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.4f))) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.QuestionAnswer, null, tint = LavenderAccent, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Question by ${qotd.authorName}", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                                        }
                                        Text(qotd.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        qotd.responses.forEach { resp ->
                                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                                Text("${resp.userName}: ${resp.responseText}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(8.dp))
                                            }
                                        }
                                        OutlinedTextField(
                                            value = replyText,
                                            onValueChange = { qotdReplies = qotdReplies + (qotd.id to it) },
                                            label = { Text("Share your response...") },
                                            maxLines = 2,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                onAnswerDailyQuestion(qotd, replyText.trim())
                                                qotdReplies = qotdReplies - qotd.id
                                            },
                                            enabled = replyText.trim().isNotEmpty()
                                        ) { Text("Respond") }
                                    }
                                }
                            }
                        }

                        "ReadingRoom" -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Read Poems & Books Together", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Button(onClick = { readingPickerVisible = !readingPickerVisible }) {
                                        Text(if (readingPickerVisible) "Hide Picker" else "Share Piece")
                                    }
                                }
                            }
                            if (readingPickerVisible) {
                                item {
                                    Text("Select a Poem or Book to open in Reading Room:", style = MaterialTheme.typography.labelMedium)
                                }
                                items(shareablePosts.take(6), key = { "rr_pick_p_${it.id}" }) { p ->
                                    OutlinedButton(
                                        onClick = {
                                            onShareToReadingRoom("POEM", p.id, p.title.ifBlank { p.postType }, p.authorName, p.body)
                                            readingPickerVisible = false
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.AutoStories, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Poem: ${p.title.ifBlank { p.body.take(28) }}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                items(shareableBooks.take(6), key = { "rr_pick_b_${it.id}" }) { b ->
                                    OutlinedButton(
                                        onClick = {
                                            onShareToReadingRoom("BOOK", b.id, b.title, b.authorName, b.synopsis)
                                            readingPickerVisible = false
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Book, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Book: ${b.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (readingRoomItems.isEmpty()) {
                                item { Text("Nothing shared to the Reading Room yet.", style = MaterialTheme.typography.bodySmall) }
                            }
                            items(readingRoomItems, key = { "rr_${it.id}" }) { item ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { inspectingReadingItem = item }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${item.itemType} • Shared by ${item.sharedByName}", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("by ${item.authorName}", style = MaterialTheme.typography.bodySmall)
                                        Text(item.excerpt, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                                    }
                                }
                            }
                        }

                        "Events" -> {
                            if (isStaff) {
                                item {
                                    Card(shape = RoundedCornerShape(14.dp)) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Schedule Group Event", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            OutlinedTextField(value = evTitle, onValueChange = { evTitle = it }, label = { Text("Event Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                listOf("Poetry Session", "Writing Activity", "Discussion").forEach { kind ->
                                                    FilterChip(selected = evType == kind, onClick = { evType = kind }, label = { Text(kind) })
                                                }
                                            }
                                            OutlinedTextField(value = evWhen, onValueChange = { evWhen = it }, label = { Text("Date & Time (e.g., Sat 8:00 PM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                            OutlinedTextField(value = evDesc, onValueChange = { evDesc = it }, label = { Text("Details") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                                            Button(
                                                onClick = {
                                                    onCreateGroupEvent(evTitle.trim(), evDesc.trim(), evType, evWhen.trim())
                                                    evTitle = ""
                                                    evDesc = ""
                                                    evWhen = ""
                                                },
                                                enabled = evTitle.isNotBlank() && evWhen.isNotBlank()
                                            ) { Text("Schedule Event") }
                                        }
                                    }
                                }
                            }
                            if (groupEvents.isEmpty()) {
                                item { Text("No upcoming events scheduled yet.", style = MaterialTheme.typography.bodySmall) }
                            }
                            items(groupEvents, key = { "ev_${it.id}" }) { ev ->
                                val going = currentUserId in ev.attendeeIds
                                Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, if (going) EmeraldSuccess else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Event, null, tint = LavenderAccent, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("${ev.eventType} • ${ev.scheduledAtLabel}", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                                        }
                                        Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (ev.description.isNotBlank()) Text(ev.description, style = MaterialTheme.typography.bodySmall)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${ev.attendeeIds.size} going", style = MaterialTheme.typography.labelMedium)
                                            Button(onClick = { onToggleEventRsvp(ev) }) {
                                                if (going) {
                                                    Icon(Icons.Default.Check, null, Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                }
                                                Text(if (going) "Going" else "RSVP")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            if (poemRequests.isEmpty()) {
                                item {
                                    Text(
                                        text = "Tap any message in this chat and choose \"Message → Poem\" to request the original author's permission to adapt it into a poem draft!",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            items(poemRequests, key = { "pr_${it.id}" }) { req ->
                                Card(shape = RoundedCornerShape(14.dp)) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${req.requesterName} wants to adapt ${req.authorName}'s message • ${req.status}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LavenderAccent
                                        )
                                        Text("“${req.messageText}”", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                                        if (req.status == "PENDING" && req.authorId == currentUserId) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = { onRespondPoemRequest(req, true) }) { Text("Grant Permission") }
                                                OutlinedButton(onClick = { onRespondPoemRequest(req, false) }) { Text("Decline") }
                                            }
                                        } else if (req.status == "APPROVED" && (req.requesterId == currentUserId || req.authorId == currentUserId)) {
                                            Button(onClick = {
                                                onOpenPoemDraftFromMessage(req.messageText)
                                                onDismiss()
                                            }) {
                                                Text("Open in Poem Composer")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    inspectingReadingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { inspectingReadingItem = null },
            title = { Text(item.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${item.itemType} by ${item.authorName} (shared by ${item.sharedByName})", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                    HorizontalDivider()
                    Text(item.excerpt, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { inspectingReadingItem = null }) { Text("Close") } }
        )
    }
}

@Composable
fun VoicePoetryRecorderDialog(
    onDismiss: () -> Unit,
    onSendVoicePoetry: (title: String, audioBase64: String, durationSec: Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember(context) { VoiceNoteRecorder(context) }

    var title by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedTicks by remember { mutableLongStateOf(0L) }
    var encodedAudio by remember { mutableStateOf<String?>(null) }
    var durationSec by remember { mutableLongStateOf(0L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val startRec: () -> Unit = {
        encodedAudio = null
        errorMsg = null
        recorder.startRecording()
            .onSuccess {
                elapsedTicks = 0L
                isRecording = true
            }
            .onFailure { err ->
                isRecording = false
                errorMsg = err.localizedMessage ?: "Microphone unavailable."
            }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRec() else errorMsg = "Microphone permission required to record Voice Poetry."
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(500L)
            elapsedTicks += 1L
            if (elapsedTicks >= 88L) {
                isRecording = false
                val res = recorder.stopAndEncodeAsync()
                if (res != null) {
                    encodedAudio = res.first
                    durationSec = res.second
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { recorder.release() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.GraphicEq, null, tint = LavenderAccent)
                Text("Record Voice Poetry")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Recite a spoken-word poem or stanza directly into the group circle.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Spoken-Word Piece Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("voice_poetry_title_input")
                )
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (isRecording) {
                    Surface(shape = RoundedCornerShape(12.dp), color = RosePoetry.copy(alpha = 0.16f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reciting • ${(elapsedTicks / 2L).formatMmSs()} / 00:45", color = RosePoetry, fontWeight = FontWeight.Bold)
                            Button(onClick = {
                                isRecording = false
                                scope.launch {
                                    val res = recorder.stopAndEncodeAsync()
                                    if (res != null) {
                                        encodedAudio = res.first
                                        durationSec = res.second
                                    } else {
                                        errorMsg = "Recording was empty."
                                    }
                                }
                            }) {
                                Icon(Icons.Default.Stop, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop")
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) startRec() else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Mic, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (encodedAudio == null) "Start Recording" else "Re-record")
                        }
                    }
                    encodedAudio?.let {
                        Text("Voice Poetry captured (${durationSec.formatMmSs()}) • Ready to send!", color = EmeraldSuccess, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    encodedAudio?.let { b64 ->
                        onSendVoicePoetry(title.trim().ifBlank { "Spoken Verse" }, b64, durationSec)
                    }
                },
                enabled = encodedAudio != null && !isRecording
            ) {
                Text("Send Voice Poetry")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
