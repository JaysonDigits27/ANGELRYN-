package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AngelAiErrorLog
import com.example.data.Book
import com.example.data.CyberBlackBoxEntry
import com.example.data.CyberCommandLogEntry
import com.example.data.CyberDiagnosticReport
import com.example.data.CyberRiskLevel
import com.example.data.CyberSecurityEvent
import com.example.data.CyberServiceHealth
import com.example.data.CyberServiceStatus
import com.example.data.Post
import com.example.data.ReportItem
import com.example.data.UserProfile
import com.example.data.buildCyberAccountHealthReport
import com.example.data.estimateBase64MediaBytes
import com.example.data.formatPostDateLabel
import com.example.data.isCurrentlyOnline
import com.example.data.isRecentAuthValid
import com.example.data.runDigitalGhostDetector
import com.example.data.todayCyberDateKey
import com.example.ui.theme.PureWhite
import com.google.firebase.auth.FirebaseAuth
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CyberBgDark = Color(0xFF040712)
private val CyberSurface = Color(0xFF0A1024)
private val CyberCard = Color(0xFF0E1630)
private val NeonCyan = Color(0xFF22D3EE)
private val NeonBlue = Color(0xFF38BDF8)
private val NeonViolet = Color(0xFFA78BFA)
private val CyberGreen = Color(0xFF34D399)
private val CyberAmber = Color(0xFFFBBF24)
private val CyberRed = Color(0xFFFB7185)
private val CyberMuted = Color(0xFF94A3B8)

private fun statusColor(status: CyberServiceStatus): Color = when (status) {
    CyberServiceStatus.ONLINE -> CyberGreen
    CyberServiceStatus.WARNING -> CyberAmber
    CyberServiceStatus.OFFLINE -> CyberRed
}

private fun riskColor(risk: CyberRiskLevel): Color = when (risk) {
    CyberRiskLevel.LOW -> NeonBlue
    CyberRiskLevel.MEDIUM -> CyberAmber
    CyberRiskLevel.HIGH -> Color(0xFFFB923C)
    CyberRiskLevel.CRITICAL -> CyberRed
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShadowCyberCommandSection(
    users: List<UserProfile>,
    posts: List<Post>,
    books: List<Book>,
    reports: List<ReportItem>,
    angelAiErrors: List<AngelAiErrorLog>,
    securityEvents: List<CyberSecurityEvent>,
    blackBoxEntries: List<CyberBlackBoxEntry>,
    commandHistory: List<CyberCommandLogEntry>,
    diagnosticReport: CyberDiagnosticReport?,
    diagnosticRunning: Boolean,
    onRunDiagnostics: () -> Unit,
    onReviewEvent: (eventId: String, newStatus: String, note: String) -> Unit,
    onLogFlaggedEvent: (title: String, eventType: String, service: String, risk: CyberRiskLevel, reason: String, targetUserRef: String, simulated: Boolean) -> Unit,
    onRecordCommand: (action: String, target: String, result: String, simulated: Boolean) -> Unit
) {
    var subTab by remember { mutableStateOf("Radar") }
    var simPreviewTitle by remember { mutableStateOf<String?>(null) }
    var simPreviewBody by remember { mutableStateOf<String?>(null) }
    var pendingReviewEvent by remember { mutableStateOf<Pair<CyberSecurityEvent, String>?>(null) }
    var reviewNote by remember { mutableStateOf("") }
    var blackBoxServiceFilter by remember { mutableStateOf("All") }
    var blackBoxTypeFilter by remember { mutableStateOf("All") }
    var blackBoxDateFilter by remember { mutableStateOf("All") }

    val authUser = remember { FirebaseAuth.getInstance().currentUser }
    val recentAuthOk = isRecentAuthValid(authUser?.metadata?.lastSignInTimestamp)

    val healthReport = remember(users) { buildCyberAccountHealthReport(users) }
    val ghostFlags = remember(users, posts, reports, angelAiErrors) {
        runDigitalGhostDetector(users, posts, reports, angelAiErrors)
    }
    val onlineNow = remember(users) { users.count { it.isCurrentlyOnline() } }
    val estimatedMediaKb = remember(posts, users, books) {
        estimateBase64MediaBytes(posts, users, books) / 1024L
    }

    val liveServices = remember(diagnosticReport, authUser, angelAiErrors, estimatedMediaKb) {
        if (diagnosticReport != null) {
            diagnosticReport.checks.map {
                CyberServiceHealth(it.name, it.status, diagnosticReport.firestorePingMs, it.detail)
            }
        } else {
            listOf(
                CyberServiceHealth(
                    "Firebase Auth",
                    if (authUser?.isEmailVerified == true) CyberServiceStatus.ONLINE else CyberServiceStatus.WARNING,
                    0L,
                    if (authUser?.isEmailVerified == true) "Founder verified" else "Needs verification"
                ),
                CyberServiceHealth("Firestore DB", CyberServiceStatus.ONLINE, 0L, "Live listeners connected"),
                CyberServiceHealth(
                    "Media Storage",
                    if (estimatedMediaKb > 50_000L) CyberServiceStatus.WARNING else CyberServiceStatus.ONLINE,
                    0L,
                    "~${estimatedMediaKb} KB inline media"
                ),
                CyberServiceHealth(
                    "Cloud Functions",
                    CyberServiceStatus.WARNING,
                    0L,
                    "Rules active; run Diagnostics for report"
                ),
                CyberServiceHealth(
                    "ANGEL AI Telemetry",
                    if (angelAiErrors.size >= 5) CyberServiceStatus.WARNING else CyberServiceStatus.ONLINE,
                    0L,
                    "${angelAiErrors.size} error log(s)"
                )
            )
        }
    }

    // Outer futuristic obsidian shell
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(CyberBgDark, CyberSurface, CyberBgDark)),
                RoundedCornerShape(22.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Command Header
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CyberCard,
            border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("shadow_cyber_header")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = NeonViolet.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, NeonCyan),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Security, contentDescription = "Shadow Cyber Command", tint = NeonCyan, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SHADOW CYBER COMMAND",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp,
                            color = NeonCyan
                        )
                        Text(
                            text = "Founder-Only Defensive Security Intelligence Center",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberMuted
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CyberStatusPill("ZERO-IMPACT: PASSIVE", CyberGreen, Icons.Default.Shield)
                    CyberStatusPill(
                        if (recentAuthOk) "RE-AUTH: ACTIVE" else "RE-AUTH: SIGN-IN >5M",
                        if (recentAuthOk) NeonBlue else CyberAmber,
                        Icons.Default.Lock
                    )
                    CyberStatusPill("GHOSTS: ${ghostFlags.size}", if (ghostFlags.isEmpty()) CyberGreen else CyberAmber, Icons.Default.Warning)
                }
                Text(
                    text = "Passive monitoring only: never suspends users, never deletes data automatically, and never accesses private messages, passwords, PINs, or Gmail.",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberMuted
                )
            }
        }

        // Sub-module Navigation Pills
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Radar" to "Radar",
                "Ghost" to "Ghost & Health",
                "Threats" to "Threats (${securityEvents.count { it.status == "OPEN" }})",
                "BlackBox" to "Black Box",
                "SimLab" to "Simulation",
                "Diagnostics" to "Diagnostics",
                "History" to "History"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = subTab == key,
                    onClick = { subTab = key },
                    label = {
                        Text(
                            text = label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonViolet.copy(alpha = 0.28f),
                        selectedLabelColor = NeonCyan,
                        containerColor = CyberCard,
                        labelColor = CyberMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = subTab == key,
                        borderColor = CyberMuted.copy(alpha = 0.35f),
                        selectedBorderColor = NeonCyan
                    ),
                    modifier = Modifier.testTag("shadow_tab_$key")
                )
            }
        }

        when (subTab) {
            "Radar" -> {
                // 1. Global Security Radar + Animated Network Topology + 3. Live System Observatory
                CyberPanelCard(title = "GLOBAL SECURITY RADAR", borderColor = NeonCyan.copy(alpha = 0.5f)) {
                    AnimatedCyberRadar(
                        services = liveServices,
                        ghostCount = ghostFlags.size
                    )
                    Spacer(Modifier.height(8.dp))
                    liveServices.forEach { svc ->
                        val c = statusColor(svc.status)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(c, CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(svc.service, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PureWhite)
                                    Text(svc.detail, style = MaterialTheme.typography.labelSmall, color = CyberMuted)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = c.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, c.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = svc.status.label,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                CyberPanelCard(title = "LIVE SYSTEM OBSERVATORY (READ-ONLY)", borderColor = NeonViolet.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CyberMetricBox("ONLINE", "$onlineNow", CyberGreen, Modifier.weight(1f))
                        CyberMetricBox("USERS", "${users.size}", NeonCyan, Modifier.weight(1f))
                        CyberMetricBox("POSTS", "${posts.size}", NeonViolet, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CyberMetricBox("OPEN REPORTS", "${reports.count { it.status == "OPEN" }}", CyberAmber, Modifier.weight(1f))
                        CyberMetricBox("AI ERRORS", "${angelAiErrors.size}", CyberRed, Modifier.weight(1f))
                        CyberMetricBox("MEDIA KB", "$estimatedMediaKb", NeonBlue, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    AnimatedCyberNetworkGraph()
                }
            }

            "Ghost" -> {
                // 2. Digital Ghost Detector
                CyberPanelCard(title = "DIGITAL GHOST DETECTOR (PASSIVE)", borderColor = NeonViolet.copy(alpha = 0.55f)) {
                    Text(
                        text = "Identifies anomalies for founder review only — never accuses or punishes users automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberMuted
                    )
                    if (ghostFlags.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CyberGreen.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("No unusual account patterns detected right now.", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                            }
                        }
                    } else {
                        ghostFlags.forEach { flag ->
                            val c = riskColor(flag.riskLevel)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, c.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${flag.displayName} (@${flag.username})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = PureWhite)
                                        Text(flag.riskLevel.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c)
                                    }
                                    Text("${flag.category} • ${flag.reason}", style = MaterialTheme.typography.bodySmall, color = CyberMuted)
                                    OutlinedButton(
                                        onClick = {
                                            onLogFlaggedEvent(
                                                flag.category,
                                                "GHOST_FLAG",
                                                "AUTH",
                                                flag.riskLevel,
                                                flag.reason,
                                                flag.userId,
                                                false
                                            )
                                        },
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Log to Threat Timeline", color = NeonCyan, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Account Health Scanner
                CyberPanelCard(title = "ACCOUNT HEALTH SCANNER", borderColor = NeonBlue.copy(alpha = 0.5f)) {
                    Text(
                        text = "Privacy-safe audit: never reads passwords, PIN hashes, tokens, or private messages.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberMuted
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberMetricBox("COMPLETE", "${healthReport.completeProfiles}", CyberGreen, Modifier.weight(1f))
                        CyberMetricBox("INCOMPLETE", "${healthReport.incompleteProfiles}", CyberAmber, Modifier.weight(1f))
                        CyberMetricBox("VERIFIED", "${healthReport.verifiedCount}", NeonCyan, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberMetricBox("NO BIO", "${healthReport.missingBioCount}", CyberMuted, Modifier.weight(1f))
                        CyberMetricBox("RESTRICTED", "${healthReport.restrictedCount}", CyberAmber, Modifier.weight(1f))
                        CyberMetricBox("SUSPENDED", "${healthReport.suspendedCount}", CyberRed, Modifier.weight(1f))
                    }
                    healthReport.issuesSummary.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                    }
                    if (healthReport.duplicateUsernameGroups.isNotEmpty()) {
                        Text(
                            text = "Duplicate handles: " + healthReport.duplicateUsernameGroups.joinToString { "@${it.first} (${it.second})" },
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberAmber
                        )
                    }
                }
            }

            "Threats" -> {
                // 5. Threat Intelligence Center
                CyberPanelCard(title = "THREAT INTELLIGENCE CENTER", borderColor = NeonCyan.copy(alpha = 0.5f)) {
                    if (securityEvents.isEmpty()) {
                        Text(
                            text = "No logged threat events yet. Ghost flags or simulated drills logged by the Founder appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberMuted
                        )
                    } else {
                        securityEvents.forEach { ev ->
                            val c = riskColor(ev.riskEnum())
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CyberSurface,
                                border = BorderStroke(1.dp, c.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${if (ev.simulated) "[TEST] " else ""}${ev.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = PureWhite,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(ev.riskEnum().label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c)
                                    }
                                    Text(
                                        text = "${ev.service} • ${ev.eventType} • ${ev.status}${if (ev.createdAt != null) " • ${formatPostDateLabel(ev.createdAt)}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberMuted
                                    )
                                    Text(ev.reason, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                                    if (ev.dismissNote.isNotBlank()) {
                                        Text("Note: ${ev.dismissNote}", style = MaterialTheme.typography.labelSmall, color = CyberGreen)
                                    }
                                    if (ev.status == "OPEN") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    reviewNote = ""
                                                    pendingReviewEvent = ev to "REVIEWED"
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Mark Reviewed", color = NeonCyan, fontSize = 11.sp) }
                                            OutlinedButton(
                                                onClick = {
                                                    reviewNote = ""
                                                    pendingReviewEvent = ev to "DISMISSED"
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("Dismiss False Alarm", color = CyberAmber, fontSize = 11.sp) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "BlackBox" -> {
                // 6. Digital Black Box
                val services = remember(blackBoxEntries) {
                    listOf("All") + blackBoxEntries.map { it.service }.distinct().sorted()
                }
                val types = remember(blackBoxEntries) {
                    listOf("All") + blackBoxEntries.map { it.eventType }.distinct().sorted()
                }
                val dates = remember(blackBoxEntries) {
                    listOf("All") + blackBoxEntries.map { it.dateKey }.filter { it.isNotBlank() }.distinct().sortedDescending()
                }
                val filtered = remember(blackBoxEntries, blackBoxServiceFilter, blackBoxTypeFilter, blackBoxDateFilter) {
                    blackBoxEntries.filter { e ->
                        (blackBoxServiceFilter == "All" || e.service == blackBoxServiceFilter) &&
                            (blackBoxTypeFilter == "All" || e.eventType == blackBoxTypeFilter) &&
                            (blackBoxDateFilter == "All" || e.dateKey == blackBoxDateFilter)
                    }
                }
                CyberPanelCard(title = "DIGITAL BLACK BOX (IMMUTABLE)", borderColor = NeonViolet.copy(alpha = 0.55f)) {
                    Text("Protected founder-only log. Records cannot be altered or deleted by any account.", style = MaterialTheme.typography.labelSmall, color = CyberMuted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        services.forEach { s ->
                            FilterChip(selected = blackBoxServiceFilter == s, onClick = { blackBoxServiceFilter = s }, label = { Text(s, fontSize = 10.sp) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        types.forEach { t ->
                            FilterChip(selected = blackBoxTypeFilter == t, onClick = { blackBoxTypeFilter = t }, label = { Text(t, fontSize = 10.sp) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dates.forEach { d ->
                            FilterChip(selected = blackBoxDateFilter == d, onClick = { blackBoxDateFilter = d }, label = { Text(d, fontSize = 10.sp) })
                        }
                    }
                    if (filtered.isEmpty()) {
                        Text("No black-box records match these filters yet.", style = MaterialTheme.typography.bodySmall, color = CyberMuted)
                    } else {
                        filtered.forEach { entry ->
                            val c = riskColor(entry.severityEnum())
                            Text(
                                text = "[${entry.dateKey.ifBlank { todayCyberDateKey() }}] [${entry.service}] [${entry.eventType}] ${entry.summary}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = c
                            )
                            HorizontalDivider(color = CyberMuted.copy(alpha = 0.16f))
                        }
                    }
                }
            }

            "SimLab" -> {
                // 7. Emergency Simulation Mode (TEST MODE ONLY)
                CyberPanelCard(title = "EMERGENCY SIMULATION MODE • TEST MODE", borderColor = CyberAmber) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyberAmber.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, CyberAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Science, contentDescription = null, tint = CyberAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "TEST MODE ONLY — Simulations use sample data and NEVER affect real users, posts, or live accounts.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CyberAmber
                            )
                        }
                    }

                    val scenarios = listOf(
                        Triple(
                            "Simulate Suspicious Login Alert",
                            "TEST MODE: Simulated 5 repeated failed sign-in attempts on sample account @demo_writer_test.",
                            CyberRiskLevel.HIGH
                        ),
                        Triple(
                            "Test Account Recovery Workflow",
                            "TEST MODE: Recovery drill — verify identity via Google re-auth, confirm owner email, clear temporary lockout flag.",
                            CyberRiskLevel.MEDIUM
                        ),
                        Triple(
                            "Preview Emergency Lockdown UI",
                            "TEST MODE: Dry-run preview of read-only emergency lockdown banner (NO real user traffic blocked).",
                            CyberRiskLevel.CRITICAL
                        ),
                        Triple(
                            "Preview Maintenance Mode Banner",
                            "TEST MODE: Sample maintenance banner — \"Scheduled ANGELRYN upgrade in progress. Data remains safe.\"",
                            CyberRiskLevel.LOW
                        )
                    )
                    scenarios.forEach { (title, desc, risk) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CyberSurface,
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("[TEST MODE] $title", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = PureWhite)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = CyberMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            simPreviewTitle = "[TEST MODE] $title"
                                            simPreviewBody = desc
                                            onLogFlaggedEvent(title, "SIMULATION", "TEST_SANDBOX", risk, desc, "", true)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = CyberBgDark),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Run Drill", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Diagnostics" -> {
                // 8. System Diagnostic Lab
                CyberPanelCard(title = "SYSTEM DIAGNOSTIC LAB", borderColor = NeonCyan.copy(alpha = 0.6f)) {
                    Text(
                        text = "Runs passive health checks and shows recommended fixes. Never modifies app settings automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberMuted
                    )
                    Button(
                        onClick = {
                            onRunDiagnostics()
                            onRecordCommand("Run System Diagnostics", "Firebase Stack", "Executed read-only lab scan", false)
                        },
                        enabled = !diagnosticRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberBgDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("shadow_run_diagnostics_button")
                    ) {
                        if (diagnosticRunning) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CyberBgDark)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (diagnosticRunning) "Scanning..." else "Run Diagnostic Scan", fontWeight = FontWeight.Bold)
                    }

                    if (diagnosticReport != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF02040A),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                diagnosticReport.terminalLines.forEach { line ->
                                    Text(
                                        text = line,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = CyberGreen
                                    )
                                }
                            }
                        }
                        diagnosticReport.checks.forEach { check ->
                            val c = statusColor(check.status)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CyberSurface,
                                border = BorderStroke(1.dp, c.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(check.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = PureWhite)
                                        Text(check.status.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c)
                                    }
                                    Text(check.detail, style = MaterialTheme.typography.bodySmall, color = CyberMuted)
                                    Text("Fix Tip: ${check.recommendedFix}", style = MaterialTheme.typography.labelSmall, color = NeonBlue)
                                }
                            }
                        }
                    }
                }
            }

            "History" -> {
                // 9. Founder Command History
                CyberPanelCard(title = "FOUNDER COMMAND HISTORY (IMMUTABLE)", borderColor = NeonBlue.copy(alpha = 0.55f)) {
                    Text(
                        text = "Append-only audit trail protected by Firestore rules against tampering or deletion.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberMuted
                    )
                    if (commandHistory.isEmpty()) {
                        Text("No sensitive founder actions recorded yet.", style = MaterialTheme.typography.bodySmall, color = CyberMuted)
                    } else {
                        commandHistory.forEach { log ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CyberSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = "${if (log.simulated) "[TEST] " else ""}${log.action}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (log.simulated) CyberAmber else NeonCyan
                                        )
                                        if (log.createdAt != null) {
                                            Text(formatPostDateLabel(log.createdAt), style = MaterialTheme.typography.labelSmall, color = CyberMuted)
                                        }
                                    }
                                    Text("Target: ${log.target} • Result: ${log.result}", style = MaterialTheme.typography.bodySmall, color = PureWhite)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirm sensitive review / dismiss with recent-auth notice
    pendingReviewEvent?.let { (ev, newStatus) ->
        AlertDialog(
            onDismissRequest = { pendingReviewEvent = null },
            title = { Text(if (newStatus == "DISMISSED") "Dismiss False Alarm?" else "Mark Event Reviewed?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!recentAuthOk) {
                        Text(
                            text = "Security notice: your last Google sign-in was more than 5 minutes ago. Please sign out and sign in again for sensitive changes if required.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberRed
                        )
                    }
                    Text("Event: ${ev.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = reviewNote,
                        onValueChange = { if (it.length <= 240) reviewNote = it },
                        label = { Text("Founder Note (recorded in audit history)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewEvent(ev.id, newStatus, reviewNote.trim().ifBlank { "Reviewed by Founder" })
                        pendingReviewEvent = null
                    }
                ) { Text("Confirm & Log") }
            },
            dismissButton = {
                TextButton(onClick = { pendingReviewEvent = null }) { Text("Cancel") }
            }
        )
    }

    if (simPreviewTitle != null && simPreviewBody != null) {
        AlertDialog(
            onDismissRequest = { simPreviewTitle = null; simPreviewBody = null },
            title = { Text(simPreviewTitle!!, color = CyberAmber) },
            text = { Text(simPreviewBody!!) },
            confirmButton = {
                Button(onClick = { simPreviewTitle = null; simPreviewBody = null }) { Text("Close Preview") }
            }
        )
    }
}

@Composable
private fun CyberPanelCard(
    title: String,
    borderColor: Color,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CyberCard),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Radar, contentDescription = null, tint = borderColor, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp,
                    color = PureWhite
                )
            }
            content()
        }
    }
}

@Composable
private fun CyberStatusPill(text: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Text(text, fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun CyberMetricBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CyberSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = color)
            Text(label, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = CyberMuted)
        }
    }
}

@Composable
private fun AnimatedCyberRadar(
    services: List<CyberServiceHealth>,
    ghostCount: Int
) {
    val infinite = rememberInfiniteTransition(label = "cyber_radar")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_sweep"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(164.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 4f
            // Radar concentric circles
            for (i in 1..4) {
                drawCircle(
                    color = NeonCyan.copy(alpha = 0.16f + i * 0.04f),
                    radius = radius * (i / 4f),
                    center = center,
                    style = Stroke(width = 1.2f)
                )
            }
            // Crosshairs
            drawLine(NeonCyan.copy(alpha = 0.18f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1f)
            drawLine(NeonCyan.copy(alpha = 0.18f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1f)
            // Rotating radar sweep beam
            val rad = sweepAngle * (PI / 180.0)
            val beamEnd = Offset(
                center.x + (cos(rad) * radius).toFloat(),
                center.y + (sin(rad) * radius).toFloat()
            )
            drawLine(
                color = NeonCyan.copy(alpha = 0.9f),
                start = center,
                end = beamEnd,
                strokeWidth = 3f
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, NeonCyan.copy(alpha = 0.25f), Color.Transparent)
                ),
                startAngle = sweepAngle - 50f,
                sweepAngle = 50f,
                useCenter = true
            )
            // Service blips around radar
            services.forEachIndexed { idx, svc ->
                val angle = (idx * (360f / services.size.coerceAtLeast(1))) * (PI / 180.0)
                val dist = radius * (0.45f + (idx % 3) * 0.18f)
                val p = Offset(
                    center.x + (cos(angle) * dist).toFloat(),
                    center.y + (sin(angle) * dist).toFloat()
                )
                drawCircle(color = statusColor(svc.status), radius = 6f, center = p)
            }
            // Ghost anomaly pulse dot if any
            if (ghostCount > 0) {
                val gp = Offset(center.x + radius * 0.35f, center.y - radius * 0.3f)
                drawCircle(color = CyberAmber.copy(alpha = 0.4f), radius = 11f, center = gp)
                drawCircle(color = CyberAmber, radius = 5f, center = gp)
            }
        }
    }
}

@Composable
private fun AnimatedCyberNetworkGraph() {
    val infinite = rememberInfiniteTransition(label = "cyber_net")
    val pulse by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "net_pulse"
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val nodes = listOf(
            Offset(size.width * 0.14f, size.height * 0.28f) to NeonBlue,
            Offset(size.width * 0.14f, size.height * 0.72f) to CyberGreen,
            Offset(size.width * 0.86f, size.height * 0.28f) to NeonViolet,
            Offset(size.width * 0.86f, size.height * 0.72f) to CyberAmber
        )
        nodes.forEach { (pt, c) ->
            drawLine(
                color = c.copy(alpha = 0.35f + pulse * 0.35f),
                start = center,
                end = pt,
                strokeWidth = 2f
            )
            drawCircle(color = c.copy(alpha = 0.25f), radius = 12f * pulse, center = pt)
            drawCircle(color = c, radius = 6f, center = pt)
        }
        drawCircle(color = NeonCyan.copy(alpha = 0.25f), radius = 18f * pulse, center = center)
        drawCircle(color = NeonCyan, radius = 9f, center = center)
    }
}
