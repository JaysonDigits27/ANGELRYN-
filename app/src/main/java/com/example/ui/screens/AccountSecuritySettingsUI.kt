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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.AlertDialog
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
import com.example.data.UserProfile
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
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
    onSaveCurrentAccount: () -> Unit,
    onRemoveSavedAccount: (String) -> Unit,
    onOpenSecuritySetup: () -> Unit,
    onOpenSwitchAccount: () -> Unit
) {
    var showManageSavedDialog by remember { mutableStateOf(false) }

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
