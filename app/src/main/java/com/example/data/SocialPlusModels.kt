package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val STORY_EXPIRY_MS = 24L * 60L * 60L * 1000L

val TRANSLATION_LANGUAGES = listOf("Filipino", "Tagalog", "English", "Ilocano")

val WEEKLY_AWARD_CATEGORIES = listOf(
    "Rising Poet",
    "Best Poem",
    "Creative Writer",
    "Most Helpful Member",
    "Featured Author"
)

val DEFAULT_COLLECTION_TEMPLATES = listOf(
    "Favorite Poems",
    "Love Poems",
    "Life Lessons",
    "Favorite Authors",
    "Inspirational Quotes"
)

val LITERARY_EVENT_TYPES = listOf(
    "Poetry Competition",
    "Writing Workshop",
    "Spoken-Word Session",
    "Reading Session",
    "Monthly Challenge"
)

val PROFILE_THEME_OPTIONS = listOf(
    "classic_navy" to "Classic Navy",
    "lavender_mist" to "Lavender Mist",
    "gold_manuscript" to "Gold Manuscript",
    "midnight_rose" to "Midnight Rose",
    "emerald_quill" to "Emerald Quill"
)

enum class NotificationCategory(val label: String) {
    ALL("All"),
    SOCIAL("Social"),
    MESSAGES("Messages"),
    BIRTHDAYS("Birthdays"),
    COMMUNITIES("Communities"),
    CHALLENGES("Challenges"),
    EVENTS("Events"),
    OFFICIAL("Official")
}

fun NotificationType.category(): NotificationCategory = when (this) {
    NotificationType.LIKE,
    NotificationType.COMMENT,
    NotificationType.REPLY,
    NotificationType.REPOST,
    NotificationType.FOLLOW,
    NotificationType.FRIEND_REQUEST,
    NotificationType.FRIEND_ACCEPT,
    NotificationType.MENTION,
    NotificationType.BOOK_REVIEW,
    NotificationType.STORY,
    NotificationType.VOICE,
    NotificationType.COLLAB -> NotificationCategory.SOCIAL
    NotificationType.MESSAGE,
    NotificationType.ANONYMOUS_MESSAGE,
    NotificationType.NOTE_SHARE,
    NotificationType.NOTE_FORM -> NotificationCategory.MESSAGES
    NotificationType.BIRTHDAY -> NotificationCategory.BIRTHDAYS
    NotificationType.GROUP_INVITE,
    NotificationType.GROUP_EVENT,
    NotificationType.POEM_PERMISSION,
    NotificationType.COMMUNITY -> NotificationCategory.COMMUNITIES
    NotificationType.CHALLENGE,
    NotificationType.WEEKLY_AWARD,
    NotificationType.QUIZ_INVITE -> NotificationCategory.CHALLENGES
    NotificationType.EVENT -> NotificationCategory.EVENTS
    NotificationType.VERIFICATION,
    NotificationType.ADMIN_NOTICE,
    NotificationType.HELP_SUPPORT -> NotificationCategory.OFFICIAL
}

const val STORY_MAX_DURATION_SEC = 50L
const val STORY_SLIDE_DEFAULT_SEC = 12L
const val STORY_MAX_PHOTOS = 4

val STORY_STICKER_PRESETS = listOf(
    "❤️ Love",
    "✨ Mood",
    "🇵🇭 OPM",
    "📝 Poem",
    "🌙 Night",
    "🔥 Fire",
    "☕ Coffee",
    "🎵 Vibes",
    "👏 Proud",
    "💭 Thoughts",
    "🌸 Soft",
    "📖 Read"
)

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarKey: String = "quill_navy",
    val authorAvatarData: String? = null,
    val mediaType: String = "TEXT", // TEXT, POEM, QUOTE, IMAGE, MULTI_IMAGE, VIDEO
    val text: String = "",
    val mediaData: String? = null,
    val mediaUri: String? = null,
    val extraMediaData: List<String> = emptyList(),
    val videoDurationSec: Long = 0L,
    val trimStartSec: Long = 0L,
    val trimEndSec: Long = STORY_MAX_DURATION_SEC,
    val musicVideoId: String = "",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicStartSec: Long = 0L,
    val stickers: List<String> = emptyList(),
    val subtitleText: String = "",
    val bgTheme: String = "deep_navy",
    val visibility: String = "PUBLIC", // PUBLIC, FOLLOWERS, CLOSE_FRIENDS
    val allowedViewerIds: List<String> = emptyList(),
    val hiddenFromUserIds: List<String> = emptyList(),
    val isHighlight: Boolean = false,
    val highlightTitle: String = "",
    val viewerIds: List<String> = emptyList(),
    val reactions: Map<String, String> = emptyMap(), // userId -> latest emoji (legacy compatible)
    val reactionCounts: Map<String, Long> = emptyMap(), // emoji -> cumulative total across all taps
    val reactionsByUser: Map<String, String> = emptyMap(), // userId -> "❤️x3,👏x1"
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class StoryGroup(
    val authorId: String,
    val authorName: String,
    val authorAvatarKey: String,
    val authorAvatarData: String?,
    val stories: List<StoryItem> // chronological oldest -> newest so viewer plays in order
) {
    val latestStory: StoryItem get() = stories.last()
    val hasCloseFriends: Boolean get() = stories.any { it.visibility == "CLOSE_FRIENDS" }
    fun hasUnseen(viewerId: String): Boolean =
        authorId != viewerId && stories.any { viewerId !in it.viewerIds }
}

/**
 * Groups active stories by author so every user appears as ONE card in the Stories tray
 * even when they publish 5+ stories.
 */
fun groupStoriesByAuthor(
    stories: List<StoryItem>,
    currentUserId: String
): List<StoryGroup> {
    if (stories.isEmpty()) return emptyList()
    return stories
        .distinctBy { it.id }
        .groupBy { it.authorId }
        .entries
        .map { (authorId, list) ->
            val ordered = list.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            val latest = ordered.last()
            StoryGroup(
                authorId = authorId,
                authorName = latest.authorName,
                authorAvatarKey = latest.authorAvatarKey,
                authorAvatarData = latest.authorAvatarData,
                stories = ordered
            )
        }
        .sortedWith(
            compareByDescending<StoryGroup> { it.authorId == currentUserId }
                .thenByDescending { it.hasUnseen(currentUserId) }
                .thenByDescending { it.latestStory.createdAt?.seconds ?: 0L }
        )
}

fun StoryItem.allPhotoBase64(): List<String> = buildList {
    mediaData?.takeIf { it.isNotBlank() }?.let { add(it) }
    extraMediaData.filter { it.isNotBlank() }.forEach { add(it) }
}

fun StoryItem.effectiveDurationSec(): Long {
    val rawRange = (trimEndSec - trimStartSec).coerceAtLeast(0L)
    return when {
        mediaType == "VIDEO" -> {
            val clipLen = if (rawRange > 0L) rawRange else videoDurationSec
            clipLen.coerceIn(5L, STORY_MAX_DURATION_SEC)
        }
        allPhotoBase64().size > 1 -> (allPhotoBase64().size * 5L).coerceIn(STORY_SLIDE_DEFAULT_SEC, STORY_MAX_DURATION_SEC)
        else -> STORY_SLIDE_DEFAULT_SEC
    }
}

fun clampStoryTrim(startSec: Long, endSec: Long, mediaMaxSec: Long): Pair<Long, Long> {
    val ceiling = if (mediaMaxSec > 0L) mediaMaxSec else STORY_MAX_DURATION_SEC
    val safeStart = startSec.coerceIn(0L, (ceiling - 1L).coerceAtLeast(0L))
    val maxAllowedEnd = minOf(ceiling, safeStart + STORY_MAX_DURATION_SEC)
    val safeEnd = endSec.coerceIn((safeStart + 1L).coerceAtMost(maxAllowedEnd), maxAllowedEnd.coerceAtLeast(1L))
    return safeStart to safeEnd
}

fun parseReactionSummary(encoded: String?): Map<String, Long> {
    if (encoded.isNullOrBlank()) return emptyMap()
    val result = linkedMapOf<String, Long>()
    encoded.split(",").forEach { token ->
        val trimmed = token.trim()
        if (trimmed.isEmpty()) return@forEach
        val parts = trimmed.split("x", limit = 2)
        if (parts.size == 2) {
            val emoji = parts[0].trim()
            val count = parts[1].trim().toLongOrNull() ?: 1L
            if (emoji.isNotEmpty() && count > 0L) result[emoji] = (result[emoji] ?: 0L) + count
        } else {
            result[trimmed] = (result[trimmed] ?: 0L) + 1L
        }
    }
    return result
}

fun encodeReactionSummary(counts: Map<String, Long>): String =
    counts.entries
        .filter { it.value > 0L }
        .joinToString(",") { "${it.key}x${it.value.coerceAtMost(999L)}" }
        .take(180)

fun formatReactionSummaryReadable(encoded: String?): String {
    val parsed = parseReactionSummary(encoded)
    if (parsed.isEmpty()) return ""
    return parsed.entries.joinToString(" ") { (emoji, count) ->
        if (count > 1L) "$emoji×$count" else emoji
    }
}

fun StoryItem.isActiveNow(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (expiresAtMs <= 0L) {
        val createdMs = createdAt?.toDate()?.time ?: return true
        return (nowMillis - createdMs) <= STORY_EXPIRY_MS
    }
    return nowMillis <= expiresAtMs
}

fun StoryItem.canUserView(
    viewerId: String,
    followingIds: Set<String>,
    viewerUsername: String = ""
): Boolean {
    if (authorId == viewerId) return true
    if (hiddenFromUserIds.isNotEmpty()) {
        val cleanHandle = viewerUsername.trim().removePrefix("@")
        val isHidden = hiddenFromUserIds.any { entry ->
            val e = entry.trim().removePrefix("@")
            (viewerId.isNotBlank() && e == viewerId) ||
                (cleanHandle.isNotBlank() && e.equals(cleanHandle, ignoreCase = true))
        }
        if (isHidden) return false
    }
    return when (visibility) {
        "PUBLIC" -> true
        "FOLLOWERS" -> authorId in followingIds
        "CLOSE_FRIENDS" -> viewerId in allowedViewerIds
        else -> true
    }
}

@Keep
@IgnoreExtraProperties
data class StoryReply(
    @DocumentId val id: String = "",
    val storyId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarKey: String = "quill_navy",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonalCollection(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val isPublic: Boolean = false,
    val postIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoicePost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarKey: String = "quill_navy",
    val authorAvatarData: String? = null,
    val title: String = "",
    val description: String = "",
    val category: String = "Spoken Word", // Spoken Word, Poetry Reading, Voice Intro
    val audioData: String = "",
    val durationSec: Long = 0L,
    val likedBy: List<String> = emptyList(),
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceComment(
    @DocumentId val id: String = "",
    val voiceId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CollabProject(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val draftBody: String = "",
    val collaboratorIds: List<String> = emptyList(),
    val collaboratorNames: Map<String, String> = emptyMap(),
    val contributions: List<String> = emptyList(), // "uid|||displayName|||stanza text"
    val status: String = "DRAFT", // DRAFT, PUBLISHED
    val publishedPostId: String = "",
    val requireOwnerApproval: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun encodeContribution(uid: String, name: String, text: String): String =
    "${uid.replace("|||", "")}|||${name.replace("|||", "").take(60)}|||${text.trim().take(1200)}"

data class CollabContributionEntry(
    val userId: String,
    val authorName: String,
    val text: String
)

fun decodeContribution(raw: String): CollabContributionEntry {
    val parts = raw.split("|||", limit = 3)
    return if (parts.size == 3) {
        CollabContributionEntry(parts[0], parts[1], parts[2])
    } else {
        CollabContributionEntry("", "Writer", raw)
    }
}

@Keep
@IgnoreExtraProperties
data class WeeklyAward(
    @DocumentId val id: String = "",
    val category: String = "Rising Poet",
    val winnerUserId: String = "",
    val winnerName: String = "",
    val winnerUsername: String = "",
    val winnerAvatarKey: String = "quill_navy",
    val winnerAvatarData: String? = null,
    val weekLabel: String = "",
    val workTitle: String = "",
    val note: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiteraryEvent(
    @DocumentId val id: String = "",
    val organizerId: String = "",
    val organizerName: String = "",
    val title: String = "",
    val description: String = "",
    val eventType: String = "Poetry Competition",
    val dateLabel: String = "",
    val dateMillis: Long = 0L,
    val locationOrLink: String = "",
    val attendeeIds: List<String> = emptyList(),
    val announcement: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Returns true if the post was authored on the same month & day (Asia/Manila) in a previous year.
 */
fun Post.isMemoryFromPastYear(nowMillis: Long = System.currentTimeMillis()): Boolean {
    val createdMs = createdAt?.toDate()?.time ?: return false
    val today = nowInManila(nowMillis)
    val postDate = nowInManila(createdMs)
    return postDate.year < today.year && postDate.month == today.month && postDate.day == today.day
}

fun Post.memoryYearsAgo(nowMillis: Long = System.currentTimeMillis()): Int {
    val createdMs = createdAt?.toDate()?.time ?: return 0
    return (nowInManila(nowMillis).year - nowInManila(createdMs).year).coerceAtLeast(0)
}

data class CreatorAnalyticsSummary(
    val profileViews: Long,
    val totalPostReach: Long,
    val totalLikes: Long,
    val totalComments: Long,
    val totalShares: Long,
    val followersCount: Long,
    val followingCount: Long = 0L,
    val friendsCount: Long = 0L,
    val storyViewsCount: Long = 0L,
    val reelViewsCount: Long = 0L,
    val bookmarksCount: Long = 0L,
    val postsCount: Long,
    val booksCount: Long,
    val engagementRatePercent: Double,
    val topPosts: List<Post>
)

fun computeCreatorAnalytics(
    profile: UserProfile?,
    myPosts: List<Post>,
    myBooks: List<Book>,
    myStories: List<StoryItem> = emptyList(),
    myBookmarksCount: Long = 0L,
    actualFollowingCount: Long? = null,
    actualFollowersCount: Long? = null,
    friendsCount: Long = 0L
): CreatorAnalyticsSummary {
    val activePosts = myPosts.distinctBy { it.id }
    val totalLikes = activePosts.sumOf { it.likesCount.coerceAtLeast(0L) }
    val totalComments = activePosts.sumOf { it.commentsCount.coerceAtLeast(0L) }
    val totalShares = activePosts.sumOf { it.sharesCount.coerceAtLeast(0L) }
    val rawViews = activePosts.sumOf { it.viewsCount.coerceAtLeast(0L) }
    val reelViews = activePosts
        .filter { it.postType == PostType.VIDEO.name || it.mediaType == "VIDEO" }
        .sumOf { it.viewsCount.coerceAtLeast(0L) }
    val storyViews = myStories.distinctBy { it.id }.sumOf { it.viewerIds.distinct().size.toLong() }
    val interactions = totalLikes + totalComments + totalShares
    val denom = maxOf(rawViews, interactions, 1L)
    val rate = if (activePosts.isEmpty() || (rawViews == 0L && interactions == 0L)) 0.0
    else (interactions.toDouble() / denom.toDouble() * 100.0).coerceAtMost(100.0)
    val top = activePosts
        .sortedByDescending { it.likesCount * 2 + it.commentsCount * 3 + it.sharesCount * 2 + it.viewsCount }
        .take(5)
    val profileFollowers = (profile?.followersCount ?: 0L).coerceAtLeast(0L)
    val liveFollowers = (actualFollowersCount ?: 0L).coerceAtLeast(0L)
    return CreatorAnalyticsSummary(
        profileViews = (profile?.profileViewsCount ?: 0L).coerceAtLeast(0L),
        totalPostReach = rawViews,
        totalLikes = totalLikes,
        totalComments = totalComments,
        totalShares = totalShares,
        followersCount = maxOf(profileFollowers, liveFollowers),
        followingCount = (actualFollowingCount ?: profile?.followingCount ?: 0L).coerceAtLeast(0L),
        friendsCount = friendsCount.coerceAtLeast(0L),
        storyViewsCount = storyViews,
        reelViewsCount = reelViews,
        bookmarksCount = myBookmarksCount.coerceAtLeast(0L),
        postsCount = activePosts.size.toLong(),
        booksCount = myBooks.distinctBy { it.id }.size.toLong(),
        engagementRatePercent = rate,
        topPosts = top
    )
}
