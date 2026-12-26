package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PYRAMID_QUIZ_AI_MAX_QUESTIONS
import com.example.data.PYRAMID_QUIZ_CUSTOM_MAX_QUESTIONS
import com.example.data.PYRAMID_QUIZ_CUSTOM_RECOMMENDED_MIN
import com.example.data.PyramidQuizQuestion
import com.example.data.QuizAnimal
import com.example.data.QuizGenerationFormat
import com.example.data.QuizQuestionType
import com.example.data.QuizSourceType
import com.example.data.UserProfile
import com.example.data.parseBulkCustomQuizLines
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

private fun queryDisplayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment?.substringAfterLast("/") ?: "Selected file"
    } catch (_: Exception) {
        uri.lastPathSegment?.substringAfterLast("/") ?: "Selected file"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PyramidQuizBuilderCard(
    currentUserDisplayName: String,
    candidateFriends: List<UserProfile>,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color,
    borderColor: Color,
    isBusy: Boolean,
    errorMessage: String?,
    aiGeneratedQuestions: List<PyramidQuizQuestion>,
    onGenerateAiQuestions: (
        topic: String,
        count: Int,
        format: QuizGenerationFormat,
        sourceUrlOrNotes: String,
        pickedUri: Uri?,
        context: Context?
    ) -> Unit,
    onClearGeneratedQuestions: () -> Unit,
    onLaunchQuizRoom: (
        hostNickname: String,
        hostAnimal: QuizAnimal,
        title: String,
        topic: String,
        sourceType: QuizSourceType,
        inviteAllFriends: Boolean,
        invitedFriends: List<UserProfile>,
        eliminateOnWrong: Boolean,
        secondsPerQuestion: Int,
        questions: List<PyramidQuizQuestion>
    ) -> Unit,
    onCancelCreate: () -> Unit,
    onClearError: () -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("Pyramid Kahoot Race") }
    var topic by remember { mutableStateOf("General Knowledge") }
    var hostNickname by remember { mutableStateOf(currentUserDisplayName.ifBlank { "Host" }.take(20)) }
    var hostAnimal by remember { mutableStateOf(QuizAnimal.FOX) }
    var inviteAllFriends by remember { mutableStateOf(true) }
    val selectedFriendIds = remember { mutableStateListOf<String>() }
    var eliminateOnWrong by remember { mutableStateOf(true) }
    var secondsPerQuestion by remember { mutableIntStateOf(20) }

    var sourceMode by remember { mutableStateOf(QuizSourceType.AI_TOPIC) }
    var aiCount by remember { mutableIntStateOf(15) }
    var aiFormat by remember { mutableStateOf(QuizGenerationFormat.MIXED) }
    var sourceUrlOrNotes by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedFileName by remember { mutableStateOf("") }

    // Custom Admin Question Bank (supports 100+ up to 250)
    val customQuestions = remember { mutableStateListOf<PyramidQuizQuestion>() }
    var customType by remember { mutableStateOf(QuizQuestionType.MULTIPLE_CHOICE) }
    var customPrompt by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var customCorrectIdx by remember { mutableIntStateOf(0) }
    var customIdAnswer by remember { mutableStateOf("") }
    var bulkImportExpanded by remember { mutableStateOf(false) }
    var bulkImportText by remember { mutableStateOf("") }

    val activeQuestions = when (sourceMode) {
        QuizSourceType.CUSTOM_ADMIN -> customQuestions.toList()
        else -> aiGeneratedQuestions
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedFileName = queryDisplayName(context, uri)
            onClearError()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        focusedBorderColor = accentColor,
        unfocusedBorderColor = borderColor,
        focusedLabelColor = accentColor,
        unfocusedLabelColor = subTextColor
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Create 2D Quiz Race",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                TextButton(
                    onClick = onCancelCreate,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = subTextColor)
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RosePoetry.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Quiz Title") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("quiz_builder_title_input")
            )

            // Your 2D Character & Nickname
            Text("Your 2D Animal Character & Nickname", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = textColor)
            OutlinedTextField(
                value = hostNickname,
                onValueChange = { if (it.length <= 24) hostNickname = it },
                label = { Text("Nickname") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            AnimalCharacterPickerRow(
                selectedAnimal = hostAnimal,
                onSelectAnimal = { hostAnimal = it },
                accentColor = accentColor,
                textColor = textColor
            )

            // Audience Invite Mode: All Friends or Custom Friends
            Text("Invite Pyramid Friends", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = textColor)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = inviteAllFriends,
                    onClick = { inviteAllFriends = true },
                    label = { Text("All Friends (${candidateFriends.size})") }
                )
                FilterChip(
                    selected = !inviteAllFriends,
                    onClick = { inviteAllFriends = false },
                    label = { Text("Custom (${selectedFriendIds.size})") }
                )
            }
            if (!inviteAllFriends && candidateFriends.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    candidateFriends.forEach { f ->
                        val checked = f.userId in selectedFriendIds
                        FilterChip(
                            selected = checked,
                            onClick = {
                                if (checked) selectedFriendIds.remove(f.userId) else selectedFriendIds.add(f.userId)
                            },
                            label = { Text(f.displayName.substringBefore(" ")) }
                        )
                    }
                }
            }

            // Elimination Rule & Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Eliminate on wrong answer",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor
                    )
                    Text(
                        text = "Wrong answer knocks player out of race while keeping their score & leaderboard visible.",
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor
                    )
                }
                Switch(checked = eliminateOnWrong, onCheckedChange = { eliminateOnWrong = it })
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Text("Timer:", style = MaterialTheme.typography.labelSmall, color = subTextColor)
                listOf(15, 20, 30, 45).forEach { sec ->
                    FilterChip(
                        selected = secondsPerQuestion == sec,
                        onClick = { secondsPerQuestion = sec },
                        label = { Text("${sec}s") }
                    )
                }
            }

            HorizontalDivider(color = borderColor.copy(alpha = 0.35f))

            // Quiz Question Source Selector
            Text("Quiz Questions Source", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuizSourceType.entries.forEach { mode ->
                    FilterChip(
                        selected = sourceMode == mode,
                        onClick = { sourceMode = mode },
                        label = { Text(mode.label) }
                    )
                }
            }

            when (sourceMode) {
                QuizSourceType.AI_TOPIC, QuizSourceType.AI_FILE -> {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { if (it.length <= 80) topic = it },
                        label = { Text("Quiz Topic (e.g., General Knowledge, Biology, History)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (sourceMode == QuizSourceType.AI_TOPIC) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("General Knowledge", "Science", "Philippine History", "Literature", "Math").forEach { preset ->
                                FilterChip(
                                    selected = topic.equals(preset, ignoreCase = true),
                                    onClick = { topic = preset },
                                    label = { Text(preset) }
                                )
                            }
                        }
                    } else {
                        // Pick local file OR paste link / notes
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    openDocLauncher.launch(arrayOf("text/*", "application/pdf", "image/*"))
                                },
                                border = BorderStroke(1.dp, accentColor),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.AttachFile, contentDescription = "Pick file", tint = accentColor, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = pickedFileName.ifBlank { "Pick File (PDF/TXT/Img)" },
                                    color = accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (pickedUri != null) {
                                TextButton(
                                    onClick = {
                                        pickedUri = null
                                        pickedFileName = ""
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Clear", color = RosePoetry)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = sourceUrlOrNotes,
                            onValueChange = { if (it.length <= 20_000) sourceUrlOrNotes = it },
                            label = { Text("Paste File URL (https://...) or Study Notes") },
                            minLines = 2,
                            maxLines = 4,
                            leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = subTextColor) },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Answer Format", style = MaterialTheme.typography.labelSmall, color = subTextColor)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuizGenerationFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = aiFormat == fmt,
                                onClick = { aiFormat = fmt },
                                label = { Text(fmt.label) }
                            )
                        }
                    }

                    Text("AI Question Count (Max $PYRAMID_QUIZ_AI_MAX_QUESTIONS)", style = MaterialTheme.typography.labelSmall, color = subTextColor)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5, 10, 20, 30, 40, PYRAMID_QUIZ_AI_MAX_QUESTIONS).forEach { count ->
                            FilterChip(
                                selected = aiCount == count,
                                onClick = { aiCount = count },
                                label = { Text(if (count == PYRAMID_QUIZ_AI_MAX_QUESTIONS) "50 Max" else "$count") }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onGenerateAiQuestions(
                                topic,
                                aiCount,
                                aiFormat,
                                if (sourceMode == QuizSourceType.AI_FILE) sourceUrlOrNotes else "",
                                if (sourceMode == QuizSourceType.AI_FILE) pickedUri else null,
                                if (sourceMode == QuizSourceType.AI_FILE) context else null
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("quiz_ai_generate_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DeepNavy)
                            Spacer(Modifier.width(8.dp))
                            Text("AI is building ${aiCount}Q Quiz...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (sourceMode == QuizSourceType.AI_FILE) "Convert File/Link to ${aiCount}Q Quiz"
                                else "Generate ${aiCount}Q Quiz with AI"
                            )
                        }
                    }
                }

                QuizSourceType.CUSTOM_ADMIN -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (customQuestions.size >= PYRAMID_QUIZ_CUSTOM_RECOMMENDED_MIN) {
                            EmeraldSuccess.copy(alpha = 0.18f)
                        } else {
                            LiteraryGold.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (customQuestions.size >= PYRAMID_QUIZ_CUSTOM_RECOMMENDED_MIN) EmeraldSuccess else LiteraryGold.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Admin Custom Bank: ${customQuestions.size} / $PYRAMID_QUIZ_CUSTOM_RECOMMENDED_MIN+ target (Supports up to $PYRAMID_QUIZ_CUSTOM_MAX_QUESTIONS questions)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuizQuestionType.entries.forEach { qt ->
                            FilterChip(
                                selected = customType == qt,
                                onClick = { customType = qt },
                                label = { Text(qt.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { if (it.length <= 260) customPrompt = it },
                        label = { Text("Question Prompt") },
                        maxLines = 3,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("quiz_custom_prompt_input")
                    )

                    if (customType == QuizQuestionType.MULTIPLE_CHOICE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = optA,
                                onValueChange = { if (it.length <= 120) optA = it },
                                label = { Text("Option A") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = optB,
                                onValueChange = { if (it.length <= 120) optB = it },
                                label = { Text("Option B") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = optC,
                                onValueChange = { if (it.length <= 120) optC = it },
                                label = { Text("Option C") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = optD,
                                onValueChange = { if (it.length <= 120) optD = it },
                                label = { Text("Option D") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Correct:", style = MaterialTheme.typography.labelSmall, color = subTextColor)
                            listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                                FilterChip(
                                    selected = customCorrectIdx == idx,
                                    onClick = { customCorrectIdx = idx },
                                    label = { Text(letter) }
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = customIdAnswer,
                            onValueChange = { if (it.length <= 140) customIdAnswer = it },
                            label = { Text("Exact Answer (separate synonyms with | )") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("quiz_custom_id_answer_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val p = customPrompt.trim()
                                if (p.isBlank() || customQuestions.size >= PYRAMID_QUIZ_CUSTOM_MAX_QUESTIONS) return@Button
                                val added = if (customType == QuizQuestionType.MULTIPLE_CHOICE) {
                                    val opts = listOf(optA, optB, optC, optD).mapIndexed { i, v ->
                                        v.trim().ifBlank { "Option ${'A' + i}" }
                                    }
                                    PyramidQuizQuestion(
                                        id = "cq_${customQuestions.size + 1}",
                                        prompt = p,
                                        type = QuizQuestionType.MULTIPLE_CHOICE.name,
                                        options = opts,
                                        correctIndex = customCorrectIdx
                                    )
                                } else {
                                    val ans = customIdAnswer.trim()
                                    if (ans.isBlank()) return@Button
                                    PyramidQuizQuestion(
                                        id = "cq_${customQuestions.size + 1}",
                                        prompt = p,
                                        type = QuizQuestionType.IDENTIFICATION.name,
                                        acceptedAnswer = ans
                                    )
                                }
                                customQuestions.add(added)
                                customPrompt = ""
                                optA = ""; optB = ""; optC = ""; optD = ""; customIdAnswer = ""
                            },
                            enabled = customPrompt.isNotBlank() &&
                                (customType == QuizQuestionType.MULTIPLE_CHOICE || customIdAnswer.isNotBlank()),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Question")
                        }
                        OutlinedButton(
                            onClick = { bulkImportExpanded = !bulkImportExpanded },
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (bulkImportExpanded) "Hide Bulk" else "Bulk 100+", color = textColor)
                        }
                    }

                    if (bulkImportExpanded) {
                        OutlinedTextField(
                            value = bulkImportText,
                            onValueChange = { bulkImportText = it },
                            label = { Text("Paste lines: Q | A | B | C | D | B  or  ID: Q | Ans") },
                            minLines = 4,
                            maxLines = 8,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val imported = parseBulkCustomQuizLines(bulkImportText)
                                imported.forEach { q ->
                                    if (customQuestions.size < PYRAMID_QUIZ_CUSTOM_MAX_QUESTIONS) {
                                        customQuestions.add(q.copy(id = "cq_${customQuestions.size + 1}"))
                                    }
                                }
                                if (imported.isNotEmpty()) {
                                    bulkImportText = ""
                                    bulkImportExpanded = false
                                }
                            },
                            enabled = bulkImportText.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Import Questions to Bank")
                        }
                    }
                }
            }

            // Draft Question Bank Summary
            if (activeQuestions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ready: ${activeQuestions.size} question${if (activeQuestions.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccess
                    )
                    TextButton(
                        onClick = {
                            if (sourceMode == QuizSourceType.CUSTOM_ADMIN) customQuestions.clear()
                            else onClearGeneratedQuestions()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Clear List", color = RosePoetry)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    activeQuestions.take(30).forEachIndexed { idx, q ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureWhite.copy(alpha = 0.06f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${q.prompt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (q.typeEnum() == QuizQuestionType.IDENTIFICATION) {
                                            "ID • Ans: ${q.acceptedAnswer}"
                                        } else {
                                            "A/B/C/D • Ans: ${'A' + q.correctIndex}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = accentColor
                                    )
                                }
                                if (sourceMode == QuizSourceType.CUSTOM_ADMIN) {
                                    IconButton(onClick = { customQuestions.removeAt(idx) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove question", tint = RosePoetry, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (activeQuestions.size > 30) {
                        Text(
                            text = "...and ${activeQuestions.size - 30} more questions in bank",
                            style = MaterialTheme.typography.labelSmall,
                            color = subTextColor
                        )
                    }
                }
            }

            val chosenFriends = remember(inviteAllFriends, candidateFriends, selectedFriendIds.toList()) {
                if (inviteAllFriends) candidateFriends
                else candidateFriends.filter { it.userId in selectedFriendIds }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Launching creates a unique Room ID & Invite Link right inside your Lobby so you can copy or share to Group Messenger & News Feed before friends join. All scores auto-save to Private Notes!",
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Button(
                onClick = {
                    onLaunchQuizRoom(
                        hostNickname,
                        hostAnimal,
                        title,
                        topic,
                        sourceMode,
                        inviteAllFriends,
                        chosenFriends,
                        eliminateOnWrong,
                        secondsPerQuestion,
                        activeQuestions
                    )
                },
                enabled = activeQuestions.isNotEmpty() && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = DeepNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("quiz_launch_room_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Launch 2D Quiz Room (${activeQuestions.size}Q)",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
