package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccountRecoveryInquiry
import com.example.data.PanelStaffMember
import com.example.data.UserProfile
import com.example.data.formatPostDateLabel
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FounderStaffAndRecoverySection(
    isFounder: Boolean,
    currentStaffName: String,
    allUsers: List<UserProfile>,
    staffMembers: List<PanelStaffMember>,
    inquiries: List<AccountRecoveryInquiry>,
    onInviteStaff: (UserProfile) -> Unit,
    onRemoveStaff: (String) -> Unit,
    onStaffReply: (inquiryId: String, staffName: String, reply: String, escalate: Boolean) -> Unit,
    onFounderRestore: (AccountRecoveryInquiry, String) -> Unit,
    onFounderClose: (String, String) -> Unit
) {
    var filter by remember { mutableStateOf(if (isFounder) "Verified" else "All") }
    var searchUser by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<AccountRecoveryInquiry?>(null) }
    var replyDraft by remember { mutableStateOf("") }
    var restoreTarget by remember { mutableStateOf<AccountRecoveryInquiry?>(null) }
    var restoreNote by remember { mutableStateOf("") }

    val filteredInquiries = remember(inquiries, filter) {
        when (filter) {
            "Verified" -> inquiries.filter { it.status == "VERIFIED_FOR_FOUNDER" }
            "Open" -> inquiries.filter { it.status == "OPEN" || it.status == "IN_REVIEW" }
            "Restored" -> inquiries.filter { it.status == "RESTORED" || it.status == "CLOSED" }
            else -> inquiries
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Role Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isFounder) LiteraryGold.copy(alpha = 0.16f) else LavenderAccent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, if (isFounder) LiteraryGold else LavenderAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isFounder) Icons.Default.AdminPanelSettings else Icons.Default.SupportAgent,
                    contentDescription = null,
                    tint = if (isFounder) LiteraryGold else LavenderAccent
                )
                Column {
                    Text(
                        text = if (isFounder) "Founder Chief Command • Staff & Recovery Desk" else "Limited Staff Desk (Inquiries & Analytics Only)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isFounder) {
                            "Only you can invite Staff, restore deleted/deactivated accounts, manage badges, or view anonymous sender safety audits."
                        } else {
                            "You can review user login problems, reply, verify ownership, and escalate to the Founder. Badges, account recovery, and Cyber Command stay Founder-only."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Founder-only: Invite Limited Staff
        if (isFounder) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(18.dp))
                        Text("Invited Limited Staff (${staffMembers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (staffMembers.isEmpty()) {
                        Text("No staff invited yet. Search any member below to grant limited Inquiry & Analytics access.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        staffMembers.forEach { st ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${st.displayName} (@${st.username})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text("Limited: Inquiries • Verify • Analytics (No Badges / No Restore)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = { onRemoveStaff(st.userId) },
                                        modifier = Modifier.testTag("remove_staff_${st.userId}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove staff", tint = RosePoetry)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchUser,
                        onValueChange = { searchUser = it },
                        label = { Text("Search writer to invite as limited staff") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (searchUser.isNotBlank()) {
                        val matches = remember(allUsers, searchUser, staffMembers) {
                            val staffIds = staffMembers.map { it.userId }.toSet()
                            allUsers.filter {
                                it.userId !in staffIds && (
                                    it.displayName.contains(searchUser, ignoreCase = true) ||
                                        it.username.contains(searchUser, ignoreCase = true)
                                    )
                            }.take(5)
                        }
                        matches.forEach { u ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = {
                                        onInviteStaff(u)
                                        searchUser = ""
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Invite Staff") }
                            }
                        }
                    }
                }
            }
        }

        // Login Problems, Deactivation & Account Recovery Queue
        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Account Problems & Recovery Inbox (${inquiries.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "All" to "All (${inquiries.size})",
                        "Open" to "Open (${inquiries.count { it.status == "OPEN" || it.status == "IN_REVIEW" }})",
                        "Verified" to "For Founder (${inquiries.count { it.status == "VERIFIED_FOR_FOUNDER" }})",
                        "Restored" to "Done (${inquiries.count { it.status == "RESTORED" || it.status == "CLOSED" }})"
                    ).forEach { (key, label) ->
                        FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
                    }
                }

                if (filteredInquiries.isEmpty()) {
                    Text("No inquiries in this queue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    filteredInquiries.forEach { inq ->
                        val statusColor = when (inq.status) {
                            "VERIFIED_FOR_FOUNDER" -> LiteraryGold
                            "RESTORED" -> EmeraldSuccess
                            "CLOSED" -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> LavenderAccent
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${inq.displayName} (@${inq.username})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(inq.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor)
                                }
                                Text(
                                    text = "${inq.inquiryType} • ${if (inq.createdAt != null) formatPostDateLabel(inq.createdAt) else "Just now"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(inq.details, style = MaterialTheme.typography.bodySmall)
                                if (inq.staffReply.isNotBlank()) {
                                    Text(
                                        text = "Staff (${inq.handledByStaffName.ifBlank { "Support" }}): ${inq.staffReply}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LavenderAccent
                                    )
                                }
                                if (inq.founderNote.isNotBlank()) {
                                    Text(
                                        text = "Founder: ${inq.founderNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess
                                    )
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (inq.status != "RESTORED" && inq.status != "CLOSED") {
                                        OutlinedButton(
                                            onClick = {
                                                replyDraft = inq.staffReply
                                                replyTarget = inq
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Reply / Verify") }
                                    }
                                    if (isFounder && inq.status != "RESTORED") {
                                        Button(
                                            onClick = {
                                                restoreNote = ""
                                                restoreTarget = inq
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Restore Account")
                                        }
                                    }
                                    if (isFounder && inq.status != "CLOSED" && inq.status != "RESTORED") {
                                        TextButton(
                                            onClick = { onFounderClose(inq.id, "Resolved by Founder.") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Close") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    replyTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("Reply & Verify • ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.details, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { if (it.length <= 600) replyDraft = it },
                        label = { Text("Verification / Reply Note") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onStaffReply(target.id, currentStaffName, replyDraft.trim().ifBlank { "Identity checked." }, true)
                        replyTarget = null
                    }
                ) { Text("Verify & Forward to Founder") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            onStaffReply(target.id, currentStaffName, replyDraft.trim().ifBlank { "Reviewing your inquiry." }, false)
                            replyTarget = null
                        }
                    ) { Text("Reply Only") }
                    TextButton(onClick = { replyTarget = null }) { Text("Cancel") }
                }
            }
        )
    }

    restoreTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            title = { Text("Restore ${target.displayName}'s Account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This will reactivate @${target.username}'s account (suspended=false, restricted=false) and log the action to Founder Command History.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = restoreNote,
                        onValueChange = { if (it.length <= 300) restoreNote = it },
                        label = { Text("Founder Recovery Note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onFounderRestore(target, restoreNote.trim().ifBlank { "Verified and restored by Founder." })
                        restoreTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite)
                ) { Text("Confirm Restore") }
            },
            dismissButton = {
                TextButton(onClick = { restoreTarget = null }) { Text("Cancel") }
            }
        )
    }
}

/** Dedicated Limited Staff Desk screen for non-founder invited staff members. */
@Composable
fun LimitedStaffDeskScreen(
    staffName: String,
    usersCount: Int,
    postsCount: Int,
    onlineCount: Int,
    inquiries: List<AccountRecoveryInquiry>,
    onStaffReply: (inquiryId: String, staffName: String, reply: String, escalate: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("staff_desk_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("ANGELRYN Staff Desk", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Limited Access: Inquiries & Read-Only Analytics", style = MaterialTheme.typography.bodySmall, color = LavenderAccent)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$onlineCount", style = MaterialTheme.typography.titleLarge, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                        Text("Online", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$usersCount", style = MaterialTheme.typography.titleLarge, color = DeepNavy, fontWeight = FontWeight.Bold)
                        Text("Users", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Card(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$postsCount", style = MaterialTheme.typography.titleLarge, color = LavenderAccent, fontWeight = FontWeight.Bold)
                        Text("Posts", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        item {
            FounderStaffAndRecoverySection(
                isFounder = false,
                currentStaffName = staffName,
                allUsers = emptyList(),
                staffMembers = emptyList(),
                inquiries = inquiries,
                onInviteStaff = {},
                onRemoveStaff = {},
                onStaffReply = onStaffReply,
                onFounderRestore = { _, _ -> },
                onFounderClose = { _, _ -> }
            )
        }
    }
}
