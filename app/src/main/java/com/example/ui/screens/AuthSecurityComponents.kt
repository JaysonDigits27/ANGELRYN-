package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.PasswordStrengthLevel
import com.example.auth.SavedAccountEntry
import com.example.auth.SecurityCrypto
import com.example.auth.SecurityMethod
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry

@Composable
fun PinDotsIndicator(
    filledCount: Int,
    maxDigits: Int = 6,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DeepNavy.copy(alpha = 0.88f),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isError) RosePoetry else Color.White.copy(alpha = 0.55f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(maxDigits) { index ->
                val filled = index < filledCount
                val fillColor = when {
                    isError -> RosePoetry
                    filled -> Color.White
                    else -> Color.Transparent
                }
                val ringColor = when {
                    isError -> RosePoetry
                    filled -> Color.White
                    else -> Color.White.copy(alpha = 0.78f)
                }
                Box(
                    modifier = Modifier
                        .size(if (filled) 20.dp else 18.dp)
                        .clip(CircleShape)
                        .background(fillColor)
                        .border(width = 2.5.dp, color = ringColor, shape = CircleShape)
                )
            }
        }
    }
}

@Composable
fun NumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("CLR", "0", "DEL")
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { key ->
                    val isAction = key == "CLR" || key == "DEL"
                    Surface(
                        shape = CircleShape,
                        color = if (isAction) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enabled) {
                                when (key) {
                                    "CLR" -> onClear()
                                    "DEL" -> onBackspace()
                                    else -> onDigit(key)
                                }
                            }
                            .testTag("keypad_key_$key")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (key) {
                                "DEL" -> Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Delete last digit",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                                "CLR" -> Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                else -> Text(
                                    text = key,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PasswordStrengthMeter(password: String, modifier: Modifier = Modifier) {
    val result = remember(password) { SecurityCrypto.evaluatePasswordStrength(password) }
    val progress = result.level.score / 4f
    val color = when (result.level) {
        PasswordStrengthLevel.EMPTY -> MaterialTheme.colorScheme.outline
        PasswordStrengthLevel.WEAK -> RosePoetry
        PasswordStrengthLevel.FAIR -> LiteraryGold
        PasswordStrengthLevel.GOOD -> LavenderAccent
        PasswordStrengthLevel.STRONG -> EmeraldSuccess
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Strength: ${result.level.label}",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
            if (result.isAcceptable) {
                Text(
                    text = "Ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (password.isNotEmpty() && result.feedback.isNotEmpty()) {
            Text(
                text = result.feedback.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SecuritySetupContent(
    headline: String,
    subtitle: String,
    confirmButtonLabel: String,
    isLoading: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSubmit: (pin: String?, password: String?) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    var mode by remember { mutableStateOf("PIN") } // "PIN" or "PASSWORD"
    var pinEntry by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinStep by remember { mutableStateOf(1) } // 1 = create, 2 = confirm

    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayError = localError ?: errorMessage

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Text(
            text = headline,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            FilterChip(
                selected = mode == "PIN",
                onClick = {
                    mode = "PIN"
                    localError = null
                    onClearError()
                },
                label = { Text("Option A: PIN") },
                leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("setup_mode_pin_chip")
            )
            FilterChip(
                selected = mode == "PASSWORD",
                onClick = {
                    mode = "PASSWORD"
                    localError = null
                    onClearError()
                },
                label = { Text("Option B: Password") },
                leadingIcon = { Icon(Icons.Default.Password, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("setup_mode_password_chip")
            )
        }

        if (mode == "PIN") {
            val activePin = if (pinStep == 1) pinEntry else pinConfirm
            Text(
                text = if (pinStep == 1) "Create a 4 to 6 digit PIN" else "Confirm your PIN",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            PinDotsIndicator(
                filledCount = activePin.length,
                maxDigits = 6,
                isError = displayError != null
            )
            NumericKeypad(
                enabled = !isLoading,
                onDigit = { d ->
                    localError = null
                    onClearError()
                    if (pinStep == 1 && pinEntry.length < 6) {
                        pinEntry += d
                    } else if (pinStep == 2 && pinConfirm.length < 6) {
                        pinConfirm += d
                    }
                },
                onBackspace = {
                    localError = null
                    if (pinStep == 1) {
                        if (pinEntry.isNotEmpty()) pinEntry = pinEntry.dropLast(1)
                    } else {
                        if (pinConfirm.isNotEmpty()) pinConfirm = pinConfirm.dropLast(1)
                    }
                },
                onClear = {
                    localError = null
                    if (pinStep == 1) pinEntry = "" else pinConfirm = ""
                }
            )
            if (pinStep == 2) {
                TextButton(
                    onClick = {
                        pinStep = 1
                        pinConfirm = ""
                        localError = null
                    }
                ) {
                    Text("Change first PIN")
                }
            }
            Button(
                onClick = {
                    localError = null
                    if (pinStep == 1) {
                        val err = SecurityCrypto.validatePin(pinEntry)
                        if (err != null) {
                            localError = err
                        } else {
                            pinStep = 2
                            pinConfirm = ""
                        }
                    } else {
                        if (pinConfirm != pinEntry) {
                            localError = "PINs do not match. Please try again."
                            pinConfirm = ""
                        } else {
                            onSubmit(pinEntry, null)
                        }
                    }
                },
                enabled = !isLoading && activePin.length >= 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("setup_pin_continue_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(if (pinStep == 1) "Continue to Confirm PIN" else confirmButtonLabel)
                }
            }
        } else {
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    localError = null
                    onClearError()
                },
                label = { Text("Create Password") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_password_input")
            )
            PasswordStrengthMeter(password = password)
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    localError = null
                    onClearError()
                },
                label = { Text("Confirm Password") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                        Icon(
                            imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showConfirmPassword) "Hide confirm password" else "Show confirm password"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_confirm_password_input")
            )
            Button(
                onClick = {
                    localError = null
                    val strength = SecurityCrypto.evaluatePasswordStrength(password)
                    when {
                        !strength.isAcceptable -> localError = "Please use at least 8 characters with letters and numbers or symbols."
                        password != confirmPassword -> localError = "Passwords do not match."
                        else -> onSubmit(null, password)
                    }
                },
                enabled = !isLoading && password.isNotEmpty() && confirmPassword.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("setup_password_continue_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(confirmButtonLabel)
                }
            }
        }

        displayError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }

        onCancel?.let {
            TextButton(onClick = it, enabled = !isLoading) {
                Text("Use a different Google account")
            }
        }
    }
}

@Composable
fun SavedAccountRowCard(
    entry: SavedAccountEntry,
    onSelect: () -> Unit,
    onRemove: (() -> Unit)? = null,
    onToggleLock: (() -> Unit)? = null,
    showOverflowMenu: Boolean = false,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isHighlighted) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("saved_account_card_${entry.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WriterAvatar(
                displayName = entry.displayName,
                avatarKey = entry.avatarKey,
                avatarData = entry.avatarData,
                sizeDp = 46
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@${entry.username}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val secLabel = if (entry.requireLockOnLogin) {
                    "Locked • PIN/Password required"
                } else {
                    "Saved • Tap to log in"
                }
                val secColor = if (entry.requireLockOnLogin) {
                    LiteraryGold
                } else {
                    EmeraldSuccess
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (entry.requireLockOnLogin) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = secColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = secLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = secColor,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (showOverflowMenu && (onToggleLock != null || onRemove != null)) {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("saved_account_menu_${entry.userId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Account options for ${entry.displayName}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (onToggleLock != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (entry.requireLockOnLogin) "Unlock Quick Login"
                                        else "Lock Password / PIN"
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (entry.requireLockOnLogin) Icons.Default.LockOpen else Icons.Default.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleLock()
                                },
                                modifier = Modifier.testTag("saved_account_lock_option_${entry.userId}")
                            )
                        }
                        if (onRemove != null) {
                            DropdownMenuItem(
                                text = {
                                    Text("Remove Account", color = RosePoetry)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = RosePoetry,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRemove()
                                },
                                modifier = Modifier.testTag("saved_account_remove_option_${entry.userId}")
                            )
                        }
                    }
                }
            } else if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_saved_account_${entry.userId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove saved account",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
