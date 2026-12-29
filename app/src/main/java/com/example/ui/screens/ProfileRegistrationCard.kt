package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.SecurityCrypto
import com.example.data.monthFullName
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RosePoetry
import com.example.util.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

data class ProfileRegistrationPayload(
    val fullName: String,
    val username: String,
    val birthMonth: Int,
    val birthDay: Int,
    val birthYear: Int,
    val birthdayVisible: Boolean,
    val bio: String,
    val avatarData: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileRegistrationContent(
    initialName: String,
    suggestedUsername: String,
    isLoading: Boolean,
    errorMessage: String?,
    onCheckUsernameAvailable: suspend (String) -> Result<Boolean>,
    onSubmit: (ProfileRegistrationPayload) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf(initialName) }
    var username by remember { mutableStateOf(suggestedUsername) }
    var bio by remember { mutableStateOf("") }
    var avatarData by remember { mutableStateOf<String?>(null) }

    var birthYear by remember { mutableStateOf(0) }
    var birthMonth by remember { mutableStateOf(0) }
    var birthDay by remember { mutableStateOf(0) }
    var birthdayVisible by remember { mutableStateOf(false) } // Private by default
    var showDatePicker by remember { mutableStateOf(false) }

    var usernameStatus by remember { mutableStateOf<String?>(null) } // null, "checking", "available", or error text
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    MediaUtils.uriToCompressedBase64(context, uri, maxDim = 380, quality = 72)
                }
                if (!encoded.isNullOrBlank()) {
                    avatarData = encoded
                } else {
                    localError = "Could not load selected photo. Please try another image."
                }
            }
        }
    }

    LaunchedEffect(username) {
        val clean = SecurityCrypto.normalizeUsername(username)
        val validation = SecurityCrypto.validateUsername(clean)
        if (clean.isBlank()) {
            usernameStatus = null
            return@LaunchedEffect
        }
        if (validation != null) {
            usernameStatus = validation
            return@LaunchedEffect
        }
        usernameStatus = "checking"
        delay(450L)
        val res = onCheckUsernameAvailable(clean)
        usernameStatus = res.fold(
            onSuccess = { avail -> if (avail) "available" else "Username @$clean is already taken." },
            onFailure = { err -> com.example.data.friendlyAppErrorMessage(err, "Unable to verify username right now.") }
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Complete Your Profile",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Add your writer details to join ANGELRYN. Your birthday stays private by default.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // Optional profile photo
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WriterAvatar(
                displayName = fullName.ifBlank { "Poet" },
                avatarKey = "quill_navy",
                avatarData = avatarData,
                sizeDp = 64
            )
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("register_pick_photo_button")
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (avatarData == null) "Add Photo (Optional)" else "Change Photo")
            }
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = {
                fullName = it.take(80)
                localError = null
            },
            label = { Text("Full Name *") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_fullname_input")
        )

        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it.replace(" ", "_").take(30)
                localError = null
            },
            label = { Text("Username *") },
            prefix = { Text("@") },
            singleLine = true,
            supportingText = {
                when (usernameStatus) {
                    "checking" -> Text("Checking availability...")
                    "available" -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Username is available", color = EmeraldSuccess)
                    }
                    null -> Text("Letters, numbers, and underscores only")
                    else -> Text(usernameStatus.orEmpty(), color = RosePoetry)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_username_input")
        )

        // Birthday Date Picker Row
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isLoading) { showDatePicker = true }
                .testTag("register_birthday_picker_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Cake, contentDescription = null, tint = RosePoetry, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Birthday *",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (birthMonth in 1..12 && birthDay in 1..31 && birthYear in 1900..2100) {
                            "${monthFullName(birthMonth)} $birthDay, $birthYear (Year kept private)"
                        } else {
                            "Tap to select your birthday"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Birthday privacy control (private by default)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (birthdayVisible) "Share birthday with friends/followers" else "Birthday is Private",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Birth year is always hidden by default",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = birthdayVisible,
                onCheckedChange = { birthdayVisible = it },
                modifier = Modifier.testTag("register_birthday_visibility_switch")
            )
        }

        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it.take(300) },
            label = { Text("Short Bio (Optional)") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_bio_input")
        )

        (localError ?: errorMessage)?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }

        Button(
            onClick = {
                val cleanHandle = SecurityCrypto.normalizeUsername(username)
                when {
                    fullName.trim().isEmpty() -> localError = "Please enter your full name."
                    SecurityCrypto.validateUsername(cleanHandle) != null ->
                        localError = SecurityCrypto.validateUsername(cleanHandle)
                    usernameStatus != null && usernameStatus != "available" && usernameStatus != "checking" ->
                        localError = usernameStatus
                    birthMonth !in 1..12 || birthDay !in 1..31 || birthYear !in 1900..2100 ->
                        localError = "Please pick your birthday."
                    else -> {
                        localError = null
                        onSubmit(
                            ProfileRegistrationPayload(
                                fullName = fullName.trim(),
                                username = cleanHandle,
                                birthMonth = birthMonth,
                                birthDay = birthDay,
                                birthYear = birthYear,
                                birthdayVisible = birthdayVisible,
                                bio = bio.trim(),
                                avatarData = avatarData
                            )
                        )
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("register_complete_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Complete Registration & Enter ANGELRYN")
            }
        }

        TextButton(onClick = onBack, enabled = !isLoading) {
            Text("Back to security setup")
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = state.selectedDateMillis
                        if (millis != null) {
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                            cal.timeInMillis = millis
                            birthYear = cal.get(Calendar.YEAR)
                            birthMonth = cal.get(Calendar.MONTH) + 1
                            birthDay = cal.get(Calendar.DAY_OF_MONTH)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
