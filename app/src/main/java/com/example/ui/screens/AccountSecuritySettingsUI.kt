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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.AccountAuthRepository
import com.example.auth.SavedAccountEntry
import com.example.auth.SavedAccountsStore
import com.example.auth.SecurityMethod
import com.example.data.AccountRecoveryInquiry
import com.example.data.UserProfile
import com.example.data.formatPostDateLabel
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun AccountAndSecuritySettingsCard(
    profile: UserProfile,
    securityMethod: SecurityMethod,
    savedAccounts: List<SavedAccountEntry>,
    isCurrentAccountSaved: Boolean,
    myRecoveryInquiries: List<AccountRecoveryInquiry> = emptyList(),
    onSaveCurrentAccount: () -> Unit,
    onRemoveSavedAccount: (String) -> Unit,
    onOpenSecuritySetup: () -> Unit,
    onOpenSwitchAccount: () -> Unit,
    onDeactivateAccount: (isDeleteRequest: Boolean, reason: String) -> Unit = { _, _ -> },
    onSubmitRecoveryInquiry: (inquiryType: String, details: String, proofNote: String) -> Unit = { _, _, _ -> }
) {
    var showManageSavedDialog by remember { mutableStateOf(false) }
    var showDeactivateDialog by remember { mutableStateOf<Boolean?>(null) } // false=deactivate, true=delete request
    var showInquiryDialog by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Account & Security",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            SettingsMenuRow(
                icon = if (isCurrentAccountSaved) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
                tint = if (isCurrentAccountSaved) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                title = if (isCurrentAccountSaved) "Account Saved on This Device" else "Save This Account",
                subtitle = if (isCurrentAccountSaved) {
                    "Shows profile card on Login screen (never stores PIN/password)"
                } else {
                    "Save @${profile.username} for quick switching on this device"
                },
                testTag = "settings_save_account_button",
                onClick = {
                    if (isCurrentAccountSaved) {
                        onRemoveSavedAccount(profile.userId)
                    } else {
                        onSaveCurrentAccount()
                    }
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            SettingsMenuRow(
                icon = Icons.Default.ManageAccounts,
                tint = LavenderAccent,
                title = "Manage Saved Accounts (${savedAccounts.size})",
                subtitle = "View or remove saved ANGELRYN accounts from this device",
                testTag = "settings_manage_saved_accounts_button",
                onClick = { showManageSavedDialog = true }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            SettingsMenuRow(
                icon = Icons.Default.Lock,
                tint = MaterialTheme.colorScheme.primary,
                title = "Change PIN / Password",
                subtitle = "Current login protection: ${securityMethod.label}",
                testTag = "settings_change_security_button",
                onClick = onOpenSecuritySetup
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            SettingsMenuRow(
                icon = Icons.Default.SwitchAccount,
                tint = MaterialTheme.colorScheme.secondary,
                title = "Switch Account",
                subtitle = "Securely sign out and return to the Saved Accounts picker",
                testTag = "settings_switch_account_button",
                onClick = onOpenSwitchAccount
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            SettingsMenuRow(
                icon = Icons.Default.SupportAgent,
                tint = LiteraryGold,
                title = "Login Problem / Recovery Inquiry",
                subtitle = if (myRecoveryInquiries.isEmpty()) {
                    "Report account access issues or request reactivation via Staff & Founder"
                } else {
                    "${myRecoveryInquiries.size} submitted • Latest: ${myRecoveryInquiries.first().status}"
                },
                testTag = "settings_recovery_inquiry_button",
                onClick = { showInquiryDialog = true }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            SettingsMenuRow(
                icon = Icons.Default.PauseCircleOutline,
                tint = RosePoetry,
                title = "Deactivate Account",
                subtitle = "Temporarily hide your profile — data stays saved & Founder can restore anytime",
                testTag = "settings_deactivate_account_button",
                onClick = { showDeactivateDialog = false }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            SettingsMenuRow(
                icon = Icons.Default.DeleteOutline,
                tint = RosePoetry,
                title = "Request Account Deletion",
                subtitle = "Submits a Founder-verified deletion request (reversible before final approval)",
                testTag = "settings_delete_request_button",
                onClick = { showDeactivateDialog = true }
            )
        }
    }

    if (showManageSavedDialog) {
        AlertDialog(
            onDismissRequest = { showManageSavedDialog = false },
            title = { Text("Saved Accounts") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (savedAccounts.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "No accounts are saved on this device yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "Removing an account here never deletes its Firebase account or cloud posts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        savedAccounts.forEach { entry ->
                            SavedAccountRowCard(
                                entry = entry,
                                onSelect = {},
                                onRemove = { onRemoveSavedAccount(entry.userId) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageSavedDialog = false }) { Text("Done") }
            }
        )
    }

    showDeactivateDialog?.let { isDeleteReq ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = null },
            icon = {
                Icon(
                    imageVector = if (isDeleteReq) Icons.Default.DeleteOutline else Icons.Default.PauseCircleOutline,
                    contentDescription = null,
                    tint = RosePoetry
                )
            },
            title = { Text(if (isDeleteReq) "Request Account Deletion?" else "Deactivate Your Account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isDeleteReq) {
                            "Your profile will be hidden from public search while your posts and records are safely preserved. Staff will verify your request and ONLY the Founder can finalize or restore your account."
                        } else {
                            "Your profile will be hidden temporarily. None of your posts, books, or friends are deleted — you can ask Staff & Founder to reactivate anytime."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { if (it.length <= 300) reason = it },
                        label = { Text("Reason (optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeactivateAccount(isDeleteReq, reason.trim())
                        showDeactivateDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePoetry),
                    modifier = Modifier.testTag("confirm_deactivate_or_delete_button")
                ) { Text(if (isDeleteReq) "Submit Delete Request" else "Deactivate Now") }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = null }) { Text("Cancel") }
            }
        )
    }

    if (showInquiryDialog) {
        var inquiryType by remember { mutableStateOf("LOGIN_PROBLEM") }
        var details by remember { mutableStateOf("") }
        var proofNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showInquiryDialog = false },
            title = { Text("Account & Login Inquiry") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Staff will check and reply first. Only the Founder can approve final account recovery or restoration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOGIN_PROBLEM" to "Login Issue", "REACTIVATE_REQUEST" to "Reactivate").forEach { (key, label) ->
                            FilterChip(
                                selected = inquiryType == key,
                                onClick = { inquiryType = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { if (it.length <= 600) details = it },
                        label = { Text("Describe your concern") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("inquiry_details_input")
                    )
                    OutlinedTextField(
                        value = proofNote,
                        onValueChange = { if (it.length <= 300) proofNote = it },
                        label = { Text("Verification hint (optional, e.g. last display name)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (myRecoveryInquiries.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Text("Your Submitted Inquiries", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        myRecoveryInquiries.take(5).forEach { inq ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${inq.inquiryType} • ${inq.status}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(inq.details, style = MaterialTheme.typography.bodySmall)
                                    if (inq.staffReply.isNotBlank()) {
                                        Text("Staff: ${inq.staffReply}", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                                    }
                                    if (inq.founderNote.isNotBlank()) {
                                        Text("Founder: ${inq.founderNote}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                                    }
                                    if (inq.createdAt != null) {
                                        Text(formatPostDateLabel(inq.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (details.isNotBlank()) {
                            onSubmitRecoveryInquiry(inquiryType, details.trim(), proofNote.trim())
                            showInquiryDialog = false
                        }
                    },
                    enabled = details.isNotBlank(),
                    modifier = Modifier.testTag("submit_recovery_inquiry_button")
                ) { Text("Send Inquiry") }
            },
            dismissButton = {
                TextButton(onClick = { showInquiryDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
fun LogoutChoiceDialog(
    username: String,
    isSwitchAccount: Boolean = false,
    onDismiss: () -> Unit,
    onLogoutAndSave: () -> Unit,
    onLogoutWithoutSaving: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isSwitchAccount) Icons.Default.SwitchAccount else Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = if (isSwitchAccount) MaterialTheme.colorScheme.secondary else RosePoetry
            )
        },
        title = {
            Text(if (isSwitchAccount) "Switch ANGELRYN Account" else "Log Out of ANGELRYN")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isSwitchAccount) {
                        "Choose whether to keep @$username saved on this device for quick switching. You will still need your PIN or password to reopen it."
                    } else {
                        "Save @$username on this device for faster sign-in next time? PINs and passwords are never saved locally."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onLogoutAndSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("logout_and_save_button")
                ) {
                    Text("LOG OUT AND SAVE ACCOUNT", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onLogoutWithoutSaving,
                    border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RosePoetry),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("logout_without_saving_button")
                ) {
                    Text("LOG OUT WITHOUT SAVING", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SwitchAccountPickerDialog(
    currentUser: UserProfile,
    savedAccounts: List<SavedAccountEntry>,
    onDismiss: () -> Unit,
    onSwitchToAccount: (targetUid: String?, saveCurrentAccount: Boolean) -> Unit
) {
    val otherAccounts = savedAccounts.filterNot { it.userId == currentUser.userId }
    var keepCurrentSaved by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.SwitchAccount,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
        },
        title = { Text("Switch Account") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (otherAccounts.isNotEmpty()) {
                    Text(
                        text = "Choose a saved profile to switch to:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    otherAccounts.forEach { entry ->
                        SavedAccountRowCard(
                            entry = entry,
                            onSelect = { onSwitchToAccount(entry.userId, keepCurrentSaved) }
                        )
                    }
                } else {
                    Text(
                        text = "No other saved accounts yet. Sign out below to add or log in to another ANGELRYN account.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Keep @${currentUser.username.ifBlank { "account" }} saved",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.Switch(
                        checked = keepCurrentSaved,
                        onCheckedChange = { keepCurrentSaved = it },
                        modifier = Modifier.testTag("switch_keep_current_saved_toggle")
                    )
                }

                OutlinedButton(
                    onClick = { onSwitchToAccount(null, keepCurrentSaved) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("switch_to_another_google_account_button")
                ) {
                    Text("Use another Google account")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ChangeSecurityCredentialsDialog(
    onDismiss: () -> Unit,
    onUpdated: (SecurityMethod) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember {
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    }
    val authRepo = remember(db) { AccountAuthRepository(db) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Update PIN or Password") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SecuritySetupContent(
                    headline = "Add or Update Login Security",
                    subtitle = "Configure a PIN or Password. If you set one while already having the other, you can switch between both on the login screen.",
                    confirmButtonLabel = "Save Security",
                    isLoading = isBusy,
                    errorMessage = errorMsg,
                    onClearError = { errorMsg = null },
                    onSubmit = { pin, pwd ->
                        val fb = Firebase.auth.currentUser ?: return@SecuritySetupContent
                        isBusy = true
                        errorMsg = null
                        scope.launch {
                            authRepo.configureSecurityCredentials(fb, pin, pwd)
                                .onSuccess { method ->
                                    SavedAccountsStore.updateSecurityMethodIfSaved(context, fb.uid, method)
                                    isBusy = false
                                    onUpdated(method)
                                }
                                .onFailure { err ->
                                    isBusy = false
                                    errorMsg = err.localizedMessage ?: "Failed to update security credentials."
                                }
                        }
                    }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Close") }
        }
    )
}
