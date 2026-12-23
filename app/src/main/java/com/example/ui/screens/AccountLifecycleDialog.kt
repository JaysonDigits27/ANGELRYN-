package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.AccountAuthRepository
import com.example.auth.SecurityMethod
import com.example.auth.VerifySecretResult
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RosePoetry
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AccountLifecycleAction {
    DEACTIVATE,
    DELETE_REQUEST,
    REACTIVATE
}

/**
 * Unified Account Status, Deactivation, Deletion & Reactivation dialog.
 * Protects users against accidental actions with a 2-step confirmation flow:
 * 1. Choose Deactivate / Delete Request (or Reactivate if currently hidden).
 * 2. Verify identity by entering matching Gmail + PIN or Password (plus typing DELETE for deletion).
 */
@Composable
fun DeactivateOrDeleteAccountDialog(
    currentEmail: String,
    activityStatus: String,
    securityMethod: SecurityMethod,
    onDismiss: () -> Unit,
    onOpenSecuritySetup: () -> Unit,
    onDeactivateOrDelete: (isDeleteRequest: Boolean, reason: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onReactivate: (onResult: (Result<Unit>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember {
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    }
    val authRepo = remember(db) { AccountAuthRepository(db) }
    val resolvedEmail = remember(currentEmail) {
        currentEmail.ifBlank { Firebase.auth.currentUser?.email.orEmpty() }.trim()
    }
    val isCurrentlyHidden = activityStatus == "Deactivated" || activityStatus == "Pending Deletion"

    var step by remember { mutableStateOf(1) }
    var selectedAction by remember {
        mutableStateOf(
            if (isCurrentlyHidden) AccountLifecycleAction.REACTIVATE
            else AccountLifecycleAction.DEACTIVATE
        )
    }
    var gmailInput by remember { mutableStateOf("") }
    var usePin by remember(securityMethod) {
        mutableStateOf(securityMethod != SecurityMethod.PASSWORD)
    }
    var secretInput by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hasCredentials = securityMethod != SecurityMethod.NONE
    val gmailMatches = resolvedEmail.isNotBlank() && gmailInput.trim().equals(resolvedEmail, ignoreCase = true)
    val deletePhraseOk = selectedAction != AccountLifecycleAction.DELETE_REQUEST ||
        deleteConfirmText.trim().equals("DELETE", ignoreCase = true)

    val maskedHint = remember(resolvedEmail) {
        val parts = resolvedEmail.split("@")
        if (parts.size == 2 && parts[0].length > 2) {
            "${parts[0].take(2)}***@${parts[1]}"
        } else {
            "your signed-in Gmail"
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        icon = {
            Icon(
                imageVector = when (selectedAction) {
                    AccountLifecycleAction.REACTIVATE -> Icons.Default.CheckCircle
                    AccountLifecycleAction.DELETE_REQUEST -> Icons.Default.DeleteForever
                    AccountLifecycleAction.DEACTIVATE -> Icons.Default.PauseCircleOutline
                },
                contentDescription = null,
                tint = if (selectedAction == AccountLifecycleAction.REACTIVATE) EmeraldSuccess else RosePoetry
            )
        },
        title = {
            Text(
                text = if (step == 1) {
                    "Deactivate or Delete Account"
                } else {
                    when (selectedAction) {
                        AccountLifecycleAction.REACTIVATE -> "Verify to Reactivate"
                        AccountLifecycleAction.DELETE_REQUEST -> "Verify Account Deletion"
                        AccountLifecycleAction.DEACTIVATE -> "Verify Deactivation"
                    }
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Step indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (step == 1) MaterialTheme.colorScheme.primaryContainer else EmeraldSuccess.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (step == 1) "1. Choose Action" else "1. Chosen ✓",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (step == 2) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "2. Verify Identity",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }

                if (step == 1) {
                    if (isCurrentlyHidden) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RosePoetry.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = RosePoetry, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Current status: $activityStatus. Your profile is hidden from public search.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        LifecycleOptionCard(
                            selected = selectedAction == AccountLifecycleAction.REACTIVATE,
                            title = "Reactivate Account",
                            description = "Restore your profile visibility and online presence right away after verifying your Gmail and PIN/password.",
                            accent = EmeraldSuccess,
                            testTag = "lifecycle_option_reactivate",
                            onClick = { selectedAction = AccountLifecycleAction.REACTIVATE }
                        )
                    }

                    LifecycleOptionCard(
                        selected = selectedAction == AccountLifecycleAction.DEACTIVATE,
                        title = "Deactivate Account (Temporary)",
                        description = "Hides your profile and sets you offline. All poems, books, and friends stay safely saved so you can reactivate anytime.",
                        accent = MaterialTheme.colorScheme.secondary,
                        testTag = "lifecycle_option_deactivate",
                        onClick = { selectedAction = AccountLifecycleAction.DEACTIVATE }
                    )

                    LifecycleOptionCard(
                        selected = selectedAction == AccountLifecycleAction.DELETE_REQUEST,
                        title = "Delete Account (Request Removal)",
                        description = "Hides your profile and submits a Founder-verified deletion request. Requires Gmail, PIN/password, and typing DELETE.",
                        accent = RosePoetry,
                        testTag = "lifecycle_option_delete",
                        onClick = { selectedAction = AccountLifecycleAction.DELETE_REQUEST }
                    )

                    if (!hasCredentials) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "PIN or Password required first",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "To protect your account, please set a PIN or password before deactivating, deleting, or reactivating.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenSecuritySetup()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Set Up PIN / Password")
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Confirm that this is really your account by entering your signed-in Gmail ($maskedHint) and verifying your PIN or password.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = gmailInput,
                        onValueChange = {
                            gmailInput = it
                            errorMsg = null
                        },
                        label = { Text("Enter your Gmail address") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        isError = gmailInput.isNotBlank() && !gmailMatches,
                        supportingText = {
                            if (gmailInput.isNotBlank()) {
                                Text(
                                    text = if (gmailMatches) "Gmail matched" else "Must match $maskedHint",
                                    color = if (gmailMatches) EmeraldSuccess else MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("lifecycle_gmail_input")
                    )

                    if (securityMethod == SecurityMethod.BOTH) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = usePin,
                                onClick = {
                                    usePin = true
                                    secretInput = ""
                                    errorMsg = null
                                },
                                label = { Text("Verify with PIN") },
                                modifier = Modifier.testTag("lifecycle_use_pin_chip")
                            )
                            FilterChip(
                                selected = !usePin,
                                onClick = {
                                    usePin = false
                                    secretInput = ""
                                    errorMsg = null
                                },
                                label = { Text("Password") },
                                modifier = Modifier.testTag("lifecycle_use_password_chip")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = secretInput,
                        onValueChange = { next ->
                            if (usePin) {
                                if (next.length <= 6 && next.all { it.isDigit() }) {
                                    secretInput = next
                                    errorMsg = null
                                }
                            } else if (next.length <= 64) {
                                secretInput = next
                                errorMsg = null
                            }
                        },
                        label = { Text(if (usePin) "Enter your 4-6 digit PIN" else "Enter your Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showSecret = !showSecret }) {
                                Icon(
                                    imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showSecret) "Hide secret" else "Show secret"
                                )
                            }
                        },
                        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (usePin) KeyboardType.NumberPassword else KeyboardType.Password
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("lifecycle_secret_input")
                    )

                    if (selectedAction == AccountLifecycleAction.DELETE_REQUEST) {
                        OutlinedTextField(
                            value = deleteConfirmText,
                            onValueChange = {
                                if (it.length <= 12) deleteConfirmText = it
                                errorMsg = null
                            },
                            label = { Text("Type DELETE to confirm") },
                            singleLine = true,
                            isError = deleteConfirmText.isNotBlank() && !deletePhraseOk,
                            modifier = Modifier.fillMaxWidth().testTag("lifecycle_delete_phrase_input")
                        )
                    }

                    if (selectedAction != AccountLifecycleAction.REACTIVATE) {
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { if (it.length <= 300) reason = it },
                            label = { Text("Reason (optional)") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("lifecycle_reason_input")
                        )
                    }

                    errorMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = {
                        errorMsg = null
                        step = 2
                    },
                    enabled = hasCredentials,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedAction == AccountLifecycleAction.REACTIVATE) {
                            EmeraldSuccess
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("lifecycle_continue_button")
                ) {
                    Text("Continue to Verify")
                }
            } else {
                Button(
                    onClick = {
                        val uid = Firebase.auth.currentUser?.uid
                        if (uid.isNullOrBlank()) {
                            errorMsg = "Session expired. Please sign in again."
                            return@Button
                        }
                        if (!gmailMatches) {
                            errorMsg = "Please enter the exact Gmail address linked to this account."
                            return@Button
                        }
                        if (secretInput.isBlank()) {
                            errorMsg = if (usePin) "Please enter your PIN." else "Please enter your password."
                            return@Button
                        }
                        if (!deletePhraseOk) {
                            errorMsg = "Please type DELETE to confirm your deletion request."
                            return@Button
                        }

                        isVerifying = true
                        errorMsg = null
                        scope.launch {
                            when (val verify = authRepo.verifyPinOrPassword(uid, secretInput, usePin)) {
                                is VerifySecretResult.Success -> {
                                    when (selectedAction) {
                                        AccountLifecycleAction.REACTIVATE -> {
                                            onReactivate { res ->
                                                isVerifying = false
                                                res.onSuccess { onDismiss() }
                                                    .onFailure { err ->
                                                        errorMsg = err.localizedMessage ?: "Failed to reactivate account."
                                                    }
                                            }
                                        }
                                        AccountLifecycleAction.DEACTIVATE -> {
                                            onDeactivateOrDelete(false, reason.trim()) { res ->
                                                isVerifying = false
                                                res.onSuccess { onDismiss() }
                                                    .onFailure { err ->
                                                        errorMsg = err.localizedMessage ?: "Failed to deactivate account."
                                                    }
                                            }
                                        }
                                        AccountLifecycleAction.DELETE_REQUEST -> {
                                            onDeactivateOrDelete(true, reason.trim()) { res ->
                                                isVerifying = false
                                                res.onSuccess { onDismiss() }
                                                    .onFailure { err ->
                                                        errorMsg = err.localizedMessage ?: "Failed to submit delete request."
                                                    }
                                            }
                                        }
                                    }
                                }
                                is VerifySecretResult.WrongSecret -> {
                                    isVerifying = false
                                    errorMsg = verify.message
                                }
                                is VerifySecretResult.LockedOut -> {
                                    isVerifying = false
                                    errorMsg = "Too many failed attempts. Wait ${verify.remainingSeconds}s and try again."
                                }
                                is VerifySecretResult.Error -> {
                                    isVerifying = false
                                    errorMsg = verify.message
                                }
                            }
                        }
                    },
                    enabled = !isVerifying && gmailMatches && secretInput.isNotBlank() && deletePhraseOk,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedAction == AccountLifecycleAction.REACTIVATE) EmeraldSuccess else RosePoetry
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_deactivate_or_delete_button")
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Verifying...")
                    } else {
                        Text(
                            when (selectedAction) {
                                AccountLifecycleAction.REACTIVATE -> "Verify & Reactivate"
                                AccountLifecycleAction.DELETE_REQUEST -> "Verify & Request Delete"
                                AccountLifecycleAction.DEACTIVATE -> "Verify & Deactivate"
                            }
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (step == 2 && !isVerifying) {
                        step = 1
                        errorMsg = null
                    } else {
                        onDismiss()
                    }
                },
                enabled = !isVerifying
            ) {
                Text(if (step == 2) "Back" else "Cancel")
            }
        }
    )
}

@Composable
private fun LifecycleOptionCard(
    selected: Boolean,
    title: String,
    description: String,
    accent: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.0f))
        }
    }
}
