package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val SHADOW_REAUTH_WINDOW_MS = 5L * 60L * 1000L

enum class CyberServiceStatus(val label: String) {
    ONLINE("ONLINE"),
    WARNING("WARNING"),
    OFFLINE("OFFLINE")
}

enum class CyberRiskLevel(val label: String, val rank: Int) {
    LOW("LOW", 1),
    MEDIUM("MEDIUM", 2),
    HIGH("HIGH", 3),
    CRITICAL("CRITICAL", 4);

    companion object {
        fun fromRaw(raw: String): CyberRiskLevel =
            entries.firstOrNull { it.name == raw.uppercase(Locale.US) } ?: LOW
    }
}

data class CyberServiceHealth(
    val service: String,
    val status: CyberServiceStatus,
    val latencyMs: Long,
    val detail: String
)

@Keep
@IgnoreExtraProperties
data class CyberSecurityEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val eventType: String = "SYSTEM",
    val service: String = "FIRESTORE",
    val riskLevel: String = CyberRiskLevel.LOW.name,
    val reason: String = "",
    val targetUserRef: String = "",
    val status: String = "OPEN", // OPEN | REVIEWED | DISMISSED
    val dismissNote: String = "",
    val simulated: Boolean = false,
    val reviewedBy: String = "",
    val createdAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null
) {
    fun riskEnum(): CyberRiskLevel = CyberRiskLevel.fromRaw(riskLevel)
}

@Keep
@IgnoreExtraProperties
data class CyberBlackBoxEntry(
    @DocumentId val id: String = "",
    val eventType: String = "SYSTEM",
    val service: String = "FIRESTORE",
    val severity: String = CyberRiskLevel.LOW.name,
    val summary: String = "",
    val dateKey: String = "",
    val createdAt: Timestamp? = null
) {
    fun severityEnum(): CyberRiskLevel = CyberRiskLevel.fromRaw(severity)
}

@Keep
@IgnoreExtraProperties
data class CyberCommandLogEntry(
    @DocumentId val id: String = "",
    val action: String = "",
    val target: String = "",
    val result: String = "",
    val actorEmail: String = "",
    val simulated: Boolean = false,
    val createdAt: Timestamp? = null
)

data class CyberGhostFlag(
    val id: String,
    val userId: String,
    val displayName: String,
    val username: String,
    val riskLevel: CyberRiskLevel,
    val category: String,
    val reason: String
)

data class CyberAccountHealthReport(
    val totalAccounts: Int,
    val completeProfiles: Int,
    val incompleteProfiles: Int,
    val missingBioCount: Int,
    val missingAvatarCount: Int,
    val verifiedCount: Int,
    val suspendedCount: Int,
    val restrictedCount: Int,
    val duplicateUsernameGroups: List<Pair<String, Int>>,
    val duplicateDisplayNameGroups: List<Pair<String, Int>>,
    val issuesSummary: List<String>
)

data class CyberDiagnosticCheck(
    val name: String,
    val status: CyberServiceStatus,
    val detail: String,
    val recommendedFix: String
)

data class CyberDiagnosticReport(
    val executedAtMs: Long,
    val firestorePingMs: Long,
    val estimatedMediaKb: Long,
    val checks: List<CyberDiagnosticCheck>,
    val terminalLines: List<String>
)

fun todayCyberDateKey(nowMs: Long = System.currentTimeMillis()): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date(nowMs))
}

fun isRecentAuthValid(
    lastSignInTimestampMs: Long?,
    nowMs: Long = System.currentTimeMillis(),
    maxWindowMs: Long = SHADOW_REAUTH_WINDOW_MS
): Boolean {
    if (lastSignInTimestampMs == null || lastSignInTimestampMs <= 0L) return false
    return (nowMs - lastSignInTimestampMs) in 0L..maxWindowMs
}

fun estimateBase64MediaBytes(
    posts: List<Post>,
    users: List<UserProfile>,
    books: List<Book>
): Long {
    val postBytes = posts.sumOf { (it.mediaData?.length ?: 0).toLong() }
    val userBytes = users.sumOf {
        (it.avatarData?.length ?: 0).toLong() + (it.coverData?.length ?: 0).toLong()
    }
    val bookBytes = books.sumOf { (it.coverData?.length ?: 0).toLong() }
    // Base64 overhead factor ~3/4 for rough binary size estimate
    return ((postBytes + userBytes + bookBytes) * 3L) / 4L
}

/**
 * Computes a privacy-safe account health report.
 * NEVER accesses or exposes passwords, PINs, salts, auth tokens, or private conversations.
 */
fun buildCyberAccountHealthReport(users: List<UserProfile>): CyberAccountHealthReport {
    val total = users.size
    val missingBio = users.count { it.bio.isBlank() }
    val missingAvatar = users.count { it.avatarData.isNullOrBlank() && it.avatarKey.isBlank() }
    val incomplete = users.count { it.displayName.isBlank() || it.username.length < 3 || it.bio.isBlank() }
    val complete = (total - incomplete).coerceAtLeast(0)
    val verified = users.count { it.badgeTier() != VerifiedBadgeTier.NONE }
    val suspended = users.count { it.suspended }
    val restricted = users.count { it.restricted }

    val dupUsernames = users
        .map { it.username.trim().lowercase(Locale.US) }
        .filter { it.isNotBlank() }
        .groupingBy { it }
        .eachCount()
        .filterValues { it > 1 }
        .entries
        .sortedByDescending { it.value }
        .map { it.key to it.value }

    val dupDisplayNames = users
        .map { it.displayName.trim().lowercase(Locale.US) }
        .filter { it.isNotBlank() }
        .groupingBy { it }
        .eachCount()
        .filterValues { it > 1 }
        .entries
        .sortedByDescending { it.value }
        .map { it.key to it.value }

    val summary = buildList {
        if (dupUsernames.isNotEmpty()) {
            add("${dupUsernames.size} duplicate username indicator(s) found — verify manually.")
        }
        if (incomplete > 0) {
            add("$incomplete profile(s) are missing bio, avatar, or full username details.")
        }
        if (suspended > 0 || restricted > 0) {
            add("$suspended suspended and $restricted restricted account(s) currently recorded.")
        }
        if (isEmpty()) {
            add("All scanned accounts look healthy with no duplicate handle indicators.")
        }
    }

    return CyberAccountHealthReport(
        totalAccounts = total,
        completeProfiles = complete,
        incompleteProfiles = incomplete,
        missingBioCount = missingBio,
        missingAvatarCount = missingAvatar,
        verifiedCount = verified,
        suspendedCount = suspended,
        restrictedCount = restricted,
        duplicateUsernameGroups = dupUsernames,
        duplicateDisplayNameGroups = dupDisplayNames,
        issuesSummary = summary
    )
}

/**
 * Passive Digital Ghost Detector: flags potential anomalies for founder review ONLY.
 * Never accuses, suspends, or modifies user accounts automatically.
 */
fun runDigitalGhostDetector(
    users: List<UserProfile>,
    posts: List<Post>,
    reports: List<ReportItem>,
    angelAiErrors: List<AngelAiErrorLog>
): List<CyberGhostFlag> {
    val flags = mutableListOf<CyberGhostFlag>()

    // 1. Duplicate username indicators
    val byHandle = users.groupBy { it.username.trim().lowercase(Locale.US) }
    byHandle.filter { it.key.isNotBlank() && it.value.size > 1 }.forEach { (handle, dupes) ->
        dupes.forEach { u ->
            flags.add(
                CyberGhostFlag(
                    id = "dup_handle_${u.userId}",
                    userId = u.userId,
                    displayName = u.displayName,
                    username = u.username,
                    riskLevel = CyberRiskLevel.MEDIUM,
                    category = "Duplicate Indicator",
                    reason = "Handle @$handle appears on ${dupes.size} profiles. Review manually for clone accounts."
                )
            )
        }
    }

    // 2. Repeated open abuse/spam reports on the same account
    val reportsByOwner = reports.filter { it.status == "OPEN" && it.targetOwnerId.isNotBlank() }
        .groupBy { it.targetOwnerId }
    reportsByOwner.forEach { (ownerId, ownerReports) ->
        if (ownerReports.size >= 2) {
            val u = users.firstOrNull { it.userId == ownerId }
            flags.add(
                CyberGhostFlag(
                    id = "rep_cluster_$ownerId",
                    userId = ownerId,
                    displayName = u?.displayName ?: "Account $ownerId",
                    username = u?.username ?: "unknown",
                    riskLevel = if (ownerReports.size >= 4) CyberRiskLevel.HIGH else CyberRiskLevel.MEDIUM,
                    category = "Report Cluster",
                    reason = "${ownerReports.size} open community reports reference this account. Passive review advised."
                )
            )
        }
    }

    // 3. Rapid posting burst in the last 30 minutes
    val thirtyMinAgoSec = (System.currentTimeMillis() / 1000L) - 1800L
    val recentPostsByAuthor = posts
        .filter { (it.createdAt?.seconds ?: 0L) >= thirtyMinAgoSec && it.authorId.isNotBlank() }
        .groupBy { it.authorId }
    recentPostsByAuthor.forEach { (authorId, authorPosts) ->
        if (authorPosts.size >= 6) {
            val u = users.firstOrNull { it.userId == authorId }
            flags.add(
                CyberGhostFlag(
                    id = "burst_post_$authorId",
                    userId = authorId,
                    displayName = u?.displayName ?: "Writer",
                    username = u?.username ?: "writer",
                    riskLevel = if (authorPosts.size >= 12) CyberRiskLevel.HIGH else CyberRiskLevel.LOW,
                    category = "Posting Burst",
                    reason = "${authorPosts.size} posts published within 30 minutes. Verify whether normal activity or spam."
                )
            )
        }
    }

    // 4. Elevated AI / Auth error spike indicator (system-level)
    val authLikeErrors = angelAiErrors.count {
        it.errorType.contains("403") || it.errorType.contains("AUTH") || it.errorType.contains("APP_CHECK")
    }
    if (authLikeErrors >= 2) {
        flags.add(
            CyberGhostFlag(
                id = "sys_auth_errors",
                userId = "",
                displayName = "Platform Auth / App Check",
                username = "system",
                riskLevel = CyberRiskLevel.HIGH,
                category = "Auth Failures",
                reason = "$authLikeErrors recent 403/Auth/App Check errors recorded in ANGEL AI telemetry."
            )
        )
    }

    return flags.sortedByDescending { it.riskLevel.rank }
}
