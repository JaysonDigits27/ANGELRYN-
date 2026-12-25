package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.auth.verifyCurrentUserWithGoogle
import com.example.data.Conversation
import com.example.data.NoteColorPreset
import com.example.data.NoteForm
import com.example.data.NoteFormQuestion
import com.example.data.NoteFormQuestionType
import com.example.data.NoteFormResponse
import com.example.data.NoteLockMode
import com.example.data.NotePrivacyLockStore
import com.example.data.formatNoteDateTimeShort
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry
import android.app.DatePickerDialog
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import com.example.data.DEFAULT_FORM_TEMPLATES
import com.example.data.calculateAgeFromDateMs
import com.example.data.formatNoteDateOnly
import com.example.data.isAgePrompt
import com.example.data.isBirthdayPrompt
import java.util.Calendar
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Interactive 3x3 pattern lock grid supporting both smooth dragging and
 * accessible single-tap selection. Emits comma-separated dot indices (e.g. "0,1,4,7").
 */
@Composable
fun PatternLockGrid(
    selectedDots: List<Int>,
    onChangeDots: (List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val activeColor = LavenderAccent
    val idleDot = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    fun dotCenter(index: Int, width: Float, height: Float): Offset {
        val col = index % 3
        val row = index / 3
        val xStep = width / 3f
        val yStep = height / 3f
        return Offset(xStep * col + xStep / 2f, yStep * row + yStep / 2f)
    }

    fun hitTestDot(pos: Offset): Int? {
        if (boxSize.width == 0 || boxSize.height == 0) return null
        val w = boxSize.width.toFloat()
        val h = boxSize.height.toFloat()
        val threshold = minOf(w, h) / 6.5f
        for (i in 0..8) {
            val c = dotCenter(i, w, h)
            if (hypot(pos.x - c.x, pos.y - c.y) <= threshold) return i
        }
        return null
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(216.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .onSizeChanged { boxSize = it }
                .pointerInput(selectedDots) {
                    detectDragGestures(
                        onDragStart = { start ->
                            hitTestDot(start)?.let { d -> onChangeDots(listOf(d)) }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            hitTestDot(change.position)?.let { d ->
                                if (d !in selectedDots) onChangeDots(selectedDots + d)
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (selectedDots.size >= 2) {
                    for (i in 0 until selectedDots.lastIndex) {
                        drawLine(
                            color = activeColor,
                            start = dotCenter(selectedDots[i], size.width, size.height),
                            end = dotCenter(selectedDots[i + 1], size.width, size.height),
                            strokeWidth = 10f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                for (i in 0..8) {
                    val center = dotCenter(i, size.width, size.height)
                    val chosen = i in selectedDots
                    if (chosen) {
                        drawCircle(color = activeColor.copy(alpha = 0.25f), radius = 30f, center = center)
                        drawCircle(color = activeColor, radius = 14f, center = center)
                    } else {
                        drawCircle(color = idleDot, radius = 12f, center = center)
                    }
                }
            }
            // Accessible tap targets overlaid on each dot
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0..2) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable {
                                        if (idx !in selectedDots) onChangeDots(selectedDots + idx)
                                    }
                            )
                        }
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (selectedDots.isEmpty()) "Draw or tap 4+ dots" else "${selectedDots.size} dots selected",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (selectedDots.isNotEmpty()) {
                TextButton(
                    onClick = { onChangeDots(emptyList()) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Clear") }
            }
        }
    }
}

@Composable
fun PrivateNotesLockGate(
    lockMode: NoteLockMode,
    onBack: () -> Unit,
    onUnlockAttempt: (candidate: String, onResult: (NotePrivacyLockStore.PinVerifyOutcome) -> Unit) -> Unit,
    onResetViaGoogleVerified: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var secretInput by remember(lockMode) { mutableStateOf("") }
    var patternDots by remember(lockMode) { mutableStateOf<List<Int>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isVerifyingGoogle by remember { mutableStateOf(false) }

    fun submit(candidate: String) {
        onUnlockAttempt(candidate) { outcome ->
            when (outcome) {
                NotePrivacyLockStore.PinVerifyOutcome.Success -> errorMsg = null
                is NotePrivacyLockStore.PinVerifyOutcome.Wrong -> {
                    secretInput = ""
                    patternDots = emptyList()
                    errorMsg = "Wrong ${lockMode.label.lowercase()}. ${outcome.remainingAttempts} attempt(s) left."
                }
                is NotePrivacyLockStore.PinVerifyOutcome.LockedOut -> {
                    secretInput = ""
                    patternDots = emptyList()
                    errorMsg = "Too many tries. Wait ${outcome.remainingSeconds}s or reset with Google."
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(LiteraryGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = LiteraryGold, modifier = Modifier.size(34.dp))
            }
            Text("Private Notes Locked", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "Enter your ${lockMode.label} to open your private notebook, folders, and forms.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            when (lockMode) {
                NoteLockMode.PATTERN -> {
                    PatternLockGrid(selectedDots = patternDots, onChangeDots = { patternDots = it; errorMsg = null })
                    Button(
                        enabled = patternDots.size >= 4,
                        onClick = { submit(patternDots.joinToString(",")) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("unlock_private_notes_button")
                    ) { Text("Unlock with Pattern") }
                }
                NoteLockMode.PASSWORD -> {
                    OutlinedTextField(
                        value = secretInput,
                        onValueChange = { secretInput = it.take(64); errorMsg = null },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = secretInput.length >= 6,
                        onClick = { submit(secretInput) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("unlock_private_notes_button")
                    ) { Text("Unlock") }
                }
                else -> {
                    OutlinedTextField(
                        value = secretInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { secretInput = it; errorMsg = null } },
                        label = { Text("Enter 4–6 digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = secretInput.length >= 4,
                        onClick = { submit(secretInput) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("unlock_private_notes_button")
                    ) { Text("Unlock") }
                }
            }

            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            OutlinedButton(
                enabled = !isVerifyingGoogle,
                onClick = {
                    isVerifyingGoogle = true
                    errorMsg = null
                    verifyCurrentUserWithGoogle(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onVerified = {
                            isVerifyingGoogle = false
                            onResetViaGoogleVerified()
                        },
                        onError = { msg ->
                            isVerifyingGoogle = false
                            errorMsg = msg
                        },
                        onCancelled = { isVerifyingGoogle = false }
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("reset_lock_google_button")
            ) {
                if (isVerifyingGoogle) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Verifying with Google...")
                } else {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Forgot Lock? Verify with Google")
                }
            }
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Back to Profile")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteLockSettingsDialog(
    currentMode: NoteLockMode,
    onDismiss: () -> Unit,
    onSetLock: (NoteLockMode, String, (Result<Unit>) -> Unit) -> Unit,
    onRemoveLock: () -> Unit
) {
    var mode by remember { mutableStateOf(if (currentMode == NoteLockMode.NONE) NoteLockMode.PIN else currentMode) }
    var secret by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var dots by remember { mutableStateOf<List<Int>>(emptyList()) }
    var confirmDots by remember { mutableStateOf<List<Int>>(emptyList()) }
    var confirmingPattern by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = LiteraryGold) },
        title = { Text(if (currentMode == NoteLockMode.NONE) "Lock Private Notes" else "Change Notes Lock") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Choose PIN, Password, or Pattern. Stored locally with PBKDF2 hashing. If forgotten, reset anytime by verifying your Google account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(NoteLockMode.PIN, NoteLockMode.PASSWORD, NoteLockMode.PATTERN).forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = {
                                mode = m
                                secret = ""; confirm = ""
                                dots = emptyList(); confirmDots = emptyList()
                                confirmingPattern = false; error = null
                            },
                            label = { Text(m.label) }
                        )
                    }
                }
                when (mode) {
                    NoteLockMode.PIN -> {
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) secret = it },
                            label = { Text("New 4–6 digit PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirm,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirm = it },
                            label = { Text("Confirm PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    NoteLockMode.PASSWORD -> {
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = it.take(64) },
                            label = { Text("New password (min 6 chars)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirm,
                            onValueChange = { confirm = it.take(64) },
                            label = { Text("Confirm password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    NoteLockMode.PATTERN -> {
                        Text(
                            if (confirmingPattern) "Draw the pattern again to confirm:" else "Draw your unlock pattern (4+ dots):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        PatternLockGrid(
                            selectedDots = if (confirmingPattern) confirmDots else dots,
                            onChangeDots = {
                                if (confirmingPattern) confirmDots = it else dots = it
                                error = null
                            }
                        )
                    }
                    NoteLockMode.NONE -> Unit
                }
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                if (currentMode != NoteLockMode.NONE) {
                    TextButton(onClick = { onRemoveLock(); onDismiss() }) {
                        Text("Turn Off Lock", color = RosePoetry)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (mode == NoteLockMode.PATTERN) {
                    if (!confirmingPattern) {
                        if (dots.size < 4) { error = "Connect at least 4 dots."; return@Button }
                        confirmingPattern = true
                        return@Button
                    }
                    if (dots != confirmDots) {
                        error = "Patterns do not match. Try again."
                        confirmDots = emptyList()
                        return@Button
                    }
                    onSetLock(mode, dots.joinToString(",")) { res ->
                        res.onSuccess { onDismiss() }.onFailure { error = it.localizedMessage }
                    }
                } else {
                    if (secret != confirm) { error = "Entries do not match."; return@Button }
                    onSetLock(mode, secret) { res ->
                        res.onSuccess { onDismiss() }.onFailure { error = it.localizedMessage }
                    }
                }
            }) {
                Text(if (mode == NoteLockMode.PATTERN && !confirmingPattern) "Next" else "Save Lock")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteFormBuilderDialog(
    initialForm: NoteForm?,
    onDismiss: () -> Unit,
    onAskPrincessJoyDraft: (topic: String, onQuestions: (List<NoteFormQuestion>) -> Unit) -> Unit,
    onSave: (NoteForm, isNew: Boolean) -> Unit
) {
    val isNew = initialForm == null || initialForm.id.isBlank()
    var title by remember { mutableStateOf(initialForm?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialForm?.description.orEmpty()) }
    var folderName by remember { mutableStateOf(initialForm?.folderName?.ifBlank { "Form Responses" } ?: "Form Responses") }
    var colorKey by remember { mutableStateOf(initialForm?.colorKey ?: NoteColorPreset.LAVENDER.name) }
    val questions = remember {
        mutableStateListOf<NoteFormQuestion>().apply {
            if (!initialForm?.questions.isNullOrEmpty()) addAll(initialForm!!.questions)
            else add(NoteFormQuestion(id = "q_${UUID.randomUUID().toString().take(6)}", prompt = "Your name / answer?", type = NoteFormQuestionType.SHORT_ANSWER.name))
        }
    }
    var newOptionDrafts by remember { mutableStateOf(mapOf<String, String>()) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isNew) "Create Note Form" else "Edit Note Form", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isNew) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Quick Templates (No typing needed for Age/Birthday!)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = LavenderAccent)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DEFAULT_FORM_TEMPLATES.forEach { tpl ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(NoteColorPreset.fromRaw(tpl.colorKey).bgHex),
                                        border = BorderStroke(1.dp, Color(NoteColorPreset.fromRaw(tpl.colorKey).accentHex).copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                title = tpl.title
                                                description = tpl.description
                                                folderName = tpl.folderName
                                                colorKey = tpl.colorKey
                                                questions.clear()
                                                questions.addAll(tpl.questions.map { it.copy(id = "q_${UUID.randomUUID().toString().take(6)}") })
                                                error = null
                                            }
                                            .testTag("form_template_${tpl.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(tpl.emoji, fontSize = 16.sp)
                                            Text(
                                                tpl.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(NoteColorPreset.fromRaw(tpl.colorKey).inkHex)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(160); error = null },
                        label = { Text("Form Title") },
                        placeholder = { Text("e.g., Member Profile Form") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("form_builder_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(500) },
                        label = { Text("Description (optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it.take(60) },
                        label = { Text("Responses Folder Name") },
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, tint = LiteraryGold) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NoteColorPreset.entries.filter { it != NoteColorPreset.CUSTOM }.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.bgHex))
                                    .border(if (colorKey == preset.name) 3.dp else 1.dp, if (colorKey == preset.name) LavenderAccent else Color.Gray.copy(alpha = 0.4f), CircleShape)
                                    .clickable { colorKey = preset.name },
                                contentAlignment = Alignment.Center
                            ) {
                                if (colorKey == preset.name) Icon(Icons.Default.Check, contentDescription = preset.label, tint = Color(preset.inkHex), modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onAskPrincessJoyDraft(title.ifBlank { description.ifBlank { "group feedback survey" } }) { generated ->
                                questions.clear()
                                questions.addAll(generated)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RosePoetry, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ask Princess Joy AI to Draft Questions")
                    }

                    Text("Questions (${questions.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    questions.forEachIndexed { idx, q ->
                        val qType = NoteFormQuestionType.fromRaw(q.type)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Q${idx + 1} • ${qType.emoji} ${qType.label}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = LavenderAccent)
                                    if (questions.size > 1) {
                                        IconButton(onClick = { questions.removeAt(idx) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete question", tint = RosePoetry)
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = q.prompt,
                                    onValueChange = { questions[idx] = q.copy(prompt = it.take(240)) },
                                    label = { Text("Question") },
                                    singleLine = false,
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NoteFormQuestionType.entries.forEach { t ->
                                        FilterChip(
                                            selected = q.type == t.name,
                                            onClick = {
                                                val defaultMin = if (t == NoteFormQuestionType.NUMBER_PICKER && isAgePrompt(q.prompt)) 10 else if (t == NoteFormQuestionType.NUMBER_PICKER) 1 else q.minValue
                                                val defaultMax = if (t == NoteFormQuestionType.NUMBER_PICKER && isAgePrompt(q.prompt)) 90 else if (t == NoteFormQuestionType.NUMBER_PICKER) 100 else q.maxValue
                                                questions[idx] = q.copy(type = t.name, minValue = defaultMin, maxValue = defaultMax)
                                            },
                                            label = { Text("${t.emoji} ${t.label}", fontSize = 11.sp) }
                                        )
                                    }
                                }
                                if (qType == NoteFormQuestionType.NUMBER_PICKER) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = q.minValue.toString(),
                                            onValueChange = { raw ->
                                                val parsed = raw.filter(Char::isDigit).toIntOrNull() ?: 0
                                                questions[idx] = q.copy(minValue = parsed.coerceIn(0, 999))
                                            },
                                            label = { Text("Min") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = q.maxValue.toString(),
                                            onValueChange = { raw ->
                                                val parsed = raw.filter(Char::isDigit).toIntOrNull() ?: 100
                                                questions[idx] = q.copy(maxValue = parsed.coerceIn(1, 1000))
                                            },
                                            label = { Text("Max") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(
                                            selected = q.minValue == 10 && q.maxValue == 90,
                                            onClick = { questions[idx] = q.copy(minValue = 10, maxValue = 90) },
                                            label = { Text("Age (10–90)", fontSize = 11.sp) }
                                        )
                                        FilterChip(
                                            selected = q.minValue == 1 && q.maxValue == 10,
                                            onClick = { questions[idx] = q.copy(minValue = 1, maxValue = 10) },
                                            label = { Text("Rating (1–10)", fontSize = 11.sp) }
                                        )
                                    }
                                }
                                if (qType == NoteFormQuestionType.DATE_PICKER) {
                                    Text(
                                        "Members tap a calendar picker (great for Birthdays & Dates). Age is auto-calculated if it's a birthday!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (qType == NoteFormQuestionType.YES_NO) {
                                    Text(
                                        "Members pick large Yes or No buttons — no typing needed.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (qType == NoteFormQuestionType.MULTIPLE_CHOICE || qType == NoteFormQuestionType.CHECKBOX || qType == NoteFormQuestionType.DROPDOWN) {
                                    val optDraft = newOptionDrafts[q.id].orEmpty()
                                    q.options.forEach { opt ->
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text("• $opt", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { questions[idx] = q.copy(options = q.options - opt) }) {
                                                Icon(Icons.Default.Close, contentDescription = "Remove option", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = optDraft,
                                            onValueChange = { newOptionDrafts = newOptionDrafts + (q.id to it.take(80)) },
                                            placeholder = { Text("Add choice...") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = {
                                            val clean = optDraft.trim()
                                            if (clean.isNotEmpty() && clean !in q.options) {
                                                questions[idx] = q.copy(options = q.options + clean)
                                                newOptionDrafts = newOptionDrafts + (q.id to "")
                                            }
                                        }) { Icon(Icons.Default.Add, contentDescription = "Add option") }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Required", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = q.required, onCheckedChange = { questions[idx] = q.copy(required = it) })
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            questions.add(NoteFormQuestion(id = "q_${UUID.randomUUID().toString().take(6)}", prompt = "", type = NoteFormQuestionType.SHORT_ANSWER.name))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Question")
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
                Surface(tonalElevation = 3.dp) {
                    Button(
                        onClick = {
                            val cleanQ = questions.filter { it.prompt.isNotBlank() }
                            when {
                                title.isBlank() -> error = "Enter a form title."
                                cleanQ.isEmpty() -> error = "Add at least one question."
                                else -> onSave(
                                    (initialForm ?: NoteForm()).copy(
                                        title = title.trim(),
                                        description = description.trim(),
                                        folderName = folderName.ifBlank { "Form Responses" }.trim(),
                                        colorKey = colorKey,
                                        questions = cleanQ
                                    ),
                                    isNew
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp).testTag("save_note_form_button")
                    ) {
                        Text(if (isNew) "Create Form" else "Save Form")
                    }
                }
            }
        }
    }
}

@Composable
fun NoteFormAnswerDialog(
    form: NoteForm,
    onDismiss: () -> Unit,
    onSubmit: (Map<String, String>) -> Unit
) {
    val context = LocalContext.current
    val answers = remember(form.id) { mutableStateMapOf<String, String>() }
    val dateMillisMap = remember(form.id) { mutableStateMapOf<String, Long>() }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(form.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("By ${form.ownerName.ifBlank { "@${form.ownerUsername}" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (form.description.isNotBlank()) {
                        Text(form.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!form.acceptingResponses) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                            Text("This form is currently paused and not accepting new responses.", modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    form.questions.forEachIndexed { idx, q ->
                        val qType = NoteFormQuestionType.fromRaw(q.type)
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${idx + 1}. ${q.prompt}${if (q.required) " *" else ""}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                when (qType) {
                                    NoteFormQuestionType.SHORT_ANSWER -> OutlinedTextField(
                                        value = answers[q.id].orEmpty(),
                                        onValueChange = { answers[q.id] = it.take(400); error = null },
                                        placeholder = { Text("Your answer") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    NoteFormQuestionType.PARAGRAPH -> OutlinedTextField(
                                        value = answers[q.id].orEmpty(),
                                        onValueChange = { answers[q.id] = it.take(2000); error = null },
                                        placeholder = { Text("Write your response...") },
                                        minLines = 3,
                                        maxLines = 6,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    NoteFormQuestionType.NUMBER_PICKER -> {
                                        val minV = q.minValue.coerceIn(0, 999)
                                        val maxV = q.maxValue.coerceAtLeast(minV + 1).coerceAtMost(1000)
                                        val currentVal = answers[q.id]?.toIntOrNull()?.coerceIn(minV, maxV)
                                        val displayVal = currentVal ?: ((minV + maxV) / 2).coerceIn(minV, maxV)
                                        val isAge = isAgePrompt(q.prompt)

                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val next = (displayVal - 1).coerceAtLeast(minV)
                                                        answers[q.id] = next.toString()
                                                        error = null
                                                    },
                                                    modifier = Modifier.size(48.dp),
                                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = if (currentVal != null) LavenderAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(1.dp, if (currentVal != null) LavenderAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        Text(
                                                            text = currentVal?.toString() ?: "Tap to pick",
                                                            style = MaterialTheme.typography.headlineSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (currentVal != null) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        if (isAge && currentVal != null) {
                                                            Text("years old", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val next = (displayVal + 1).coerceAtMost(maxV)
                                                        answers[q.id] = next.toString()
                                                        error = null
                                                    },
                                                    modifier = Modifier.size(48.dp),
                                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Increase")
                                                }
                                            }
                                            Slider(
                                                value = displayVal.toFloat(),
                                                onValueChange = {
                                                    answers[q.id] = it.roundToInt().coerceIn(minV, maxV).toString()
                                                    error = null
                                                },
                                                valueRange = minV.toFloat()..maxV.toFloat(),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            val quickChoices = if (isAge) {
                                                listOf(15, 18, 20, 22, 25, 30, 35, 40).filter { it in minV..maxV }
                                            } else if (maxV - minV <= 12) {
                                                (minV..maxV).toList()
                                            } else {
                                                listOf(minV, minV + (maxV - minV) / 4, (minV + maxV) / 2, minV + 3 * (maxV - minV) / 4, maxV).distinct()
                                            }
                                            if (quickChoices.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    quickChoices.forEach { preset ->
                                                        FilterChip(
                                                            selected = currentVal == preset,
                                                            onClick = { answers[q.id] = preset.toString(); error = null },
                                                            label = { Text(preset.toString()) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    NoteFormQuestionType.DATE_PICKER -> {
                                        val isBday = isBirthdayPrompt(q.prompt)
                                        val pickedMs = dateMillisMap[q.id] ?: 0L
                                        val ageFromBday = if (isBday && pickedMs > 0L) calculateAgeFromDateMs(pickedMs) else null
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val cal = Calendar.getInstance()
                                                    if (pickedMs > 0L) {
                                                        cal.timeInMillis = pickedMs
                                                    } else if (isBday) {
                                                        cal.add(Calendar.YEAR, -20)
                                                    }
                                                    val dialog = DatePickerDialog(
                                                        context,
                                                        { _, y, m, d ->
                                                            val chosen = Calendar.getInstance().apply {
                                                                set(y, m, d, 0, 0, 0)
                                                                set(Calendar.MILLISECOND, 0)
                                                            }.timeInMillis
                                                            dateMillisMap[q.id] = chosen
                                                            val dateText = formatNoteDateOnly(chosen)
                                                            val age = if (isBday) calculateAgeFromDateMs(chosen) else null
                                                            answers[q.id] = if (age != null) "$dateText ($age yrs old)" else dateText
                                                            error = null
                                                        },
                                                        cal.get(Calendar.YEAR),
                                                        cal.get(Calendar.MONTH),
                                                        cal.get(Calendar.DAY_OF_MONTH)
                                                    )
                                                    if (isBday) dialog.datePicker.maxDate = System.currentTimeMillis()
                                                    dialog.show()
                                                },
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp), tint = LavenderAccent)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    if (pickedMs > 0L) formatNoteDateOnly(pickedMs)
                                                    else if (isBday) "Select your Birthday"
                                                    else "Pick a Date"
                                                )
                                            }
                                            if (ageFromBday != null) {
                                                Surface(shape = RoundedCornerShape(10.dp), color = EmeraldSuccess.copy(alpha = 0.14f)) {
                                                    Text(
                                                        "🎂 Calculated Age: $ageFromBday years old",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = EmeraldSuccess,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    NoteFormQuestionType.DROPDOWN -> {
                                        var expanded by remember(q.id) { mutableStateOf(false) }
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { expanded = true },
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                            ) {
                                                Text(
                                                    answers[q.id].orEmpty().ifBlank { "Choose an option..." },
                                                    modifier = Modifier.weight(1f),
                                                    textAlign = TextAlign.Start
                                                )
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Open dropdown")
                                            }
                                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                                q.options.forEach { opt ->
                                                    DropdownMenuItem(
                                                        text = { Text(opt) },
                                                        onClick = {
                                                            answers[q.id] = opt
                                                            expanded = false
                                                            error = null
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    NoteFormQuestionType.YES_NO -> {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            listOf("Yes", "No").forEach { option ->
                                                val chosen = answers[q.id] == option
                                                val tint = if (option == "Yes") EmeraldSuccess else RosePoetry
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (chosen) tint else MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(1.5.dp, if (chosen) tint else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .clickable { answers[q.id] = option; error = null }
                                                ) {
                                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                                        Text(
                                                            if (option == "Yes") "👍 Yes" else "👎 No",
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (chosen) Color.White else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    NoteFormQuestionType.MULTIPLE_CHOICE -> {
                                        q.options.forEach { opt ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth().clickable { answers[q.id] = opt; error = null }
                                            ) {
                                                RadioButton(selected = answers[q.id] == opt, onClick = { answers[q.id] = opt; error = null })
                                                Text(opt, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                    NoteFormQuestionType.CHECKBOX -> {
                                        val picked = answers[q.id].orEmpty().split(" | ").filter { it.isNotBlank() }.toMutableSet()
                                        q.options.forEach { opt ->
                                            val isChecked = opt in picked
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth().clickable {
                                                    if (isChecked) picked.remove(opt) else picked.add(opt)
                                                    answers[q.id] = picked.joinToString(" | ")
                                                    error = null
                                                }
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = {
                                                        if (it) picked.add(opt) else picked.remove(opt)
                                                        answers[q.id] = picked.joinToString(" | ")
                                                        error = null
                                                    }
                                                )
                                                Text(opt, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
                Surface(tonalElevation = 3.dp) {
                    Button(
                        enabled = form.acceptingResponses,
                        onClick = {
                            val missing = form.questions.firstOrNull { it.required && answers[it.id].isNullOrBlank() }
                            if (missing != null) error = "Please answer: \"${missing.prompt}\""
                            else onSubmit(answers.toMap())
                        },
                        modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp).testTag("submit_note_form_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Submit Answer")
                    }
                }
            }
        }
    }
}

@Composable
fun NoteFormResponsesFolderDialog(
    form: NoteForm,
    responses: List<NoteFormResponse>,
    onDismiss: () -> Unit,
    onToggleAccepting: (Boolean) -> Unit,
    onShareToGroup: () -> Unit,
    onMarkChecked: (respId: String, checked: Boolean, ownerNote: String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = LiteraryGold)
                        Column {
                            Text(form.folderName.ifBlank { "Form Responses" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${form.title} • ${responses.size} response(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onShareToGroup, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share to Group")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (form.acceptingResponses) "Open" else "Paused", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(6.dp))
                        Switch(checked = form.acceptingResponses, onCheckedChange = onToggleAccepting)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
                if (responses.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "No answers yet inside this folder. Tap \"Share to Group\" so members can open and answer your form!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(responses, key = { it.id }) { resp ->
                            var ownerNote by remember(resp.id, resp.ownerNote) { mutableStateOf(resp.ownerNote) }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = if (resp.checked) BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f)) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(resp.respondentName.ifBlank { "Member" }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            Text(formatNoteDateTimeShort(resp.submittedAtMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        FilterChip(
                                            selected = resp.checked,
                                            onClick = { onMarkChecked(resp.id, !resp.checked, ownerNote) },
                                            leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(if (resp.checked) "Checked" else "Mark Checked") }
                                        )
                                    }
                                    form.questions.forEach { q ->
                                        val ans = resp.answers[q.id].orEmpty().ifBlank { "—" }
                                        Column(modifier = Modifier.padding(top = 2.dp)) {
                                            Text(q.prompt, style = MaterialTheme.typography.labelSmall, color = LavenderAccent, fontWeight = FontWeight.SemiBold)
                                            Text(ans, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = ownerNote,
                                        onValueChange = { ownerNote = it.take(300) },
                                        placeholder = { Text("Add private check note/score...") },
                                        singleLine = true,
                                        trailingIcon = {
                                            IconButton(onClick = { onMarkChecked(resp.id, resp.checked, ownerNote) }) {
                                                Icon(Icons.Default.Check, contentDescription = "Save note", tint = EmeraldSuccess)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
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
fun ShareFormToGroupDialog(
    form: NoteForm,
    groupConversations: List<Conversation>,
    onDismiss: () -> Unit,
    onSendToGroup: (Conversation) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Form to Group Chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Members who tap \"${form.title}\" in Group Messenger will jump straight to Private Notes to answer it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (groupConversations.isEmpty()) {
                    Text(
                        "You don't have any group chats yet. Create a Group Chat in Messenger first!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(groupConversations, key = { it.id }) { convo ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSendToGroup(convo) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = LavenderAccent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(convo.groupName.ifBlank { "Group Chat" }, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${convo.participantIds.size} member(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = LavenderAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {}
    )
}
