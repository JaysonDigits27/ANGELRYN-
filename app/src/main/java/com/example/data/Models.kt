package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val FOUNDER_ADMIN_EMAIL = "jaysonangeles549@gmail.com"
const val FOUNDER_DISPLAY_CREDIT = "Jayson Angeles AKA JayBenta Digits"
const val BRAND_IDENTITY = "Gawang Pinoy"
const val APP_TAGLINE = "Where Words Find Their Way."
const val APP_SHARE_URL = "https://ais-pre-wqeyjaf5cngcdzjtp5najc-820823566768.asia-east1.run.app"

val DEFAULT_POETRY_CATEGORIES = listOf(
    "Love Poems",
    "Heartbreak",
    "Friendship",
    "Family",
    "Motivation",
    "Life Lessons",
    "Nature",
    "Dreams and Ambitions",
    "Filipino Poetry",
    "Ilocano Poetry",
    "English Poetry",
    "Tagalog Poetry"
)

val ACHIEVEMENT_BADGES = listOf(
    "First Poem Published",
    "Rising Poet",
    "Creative Soul",
    "Book Author",
    "Poetry Contributor",
    "Challenge Champion"
)

val AVATAR_PRESETS = listOf(
    "quill_navy" to "Quill & Ink",
    "crescent_lavender" to "Moonlight Muse",
    "sampaguita_gold" to "Sampaguita Verse",
    "scroll_ivory" to "Classic Scroll",
    "starlight_ink" to "Starlight Poet"
)

val COVER_THEMES = listOf(
    "midnight_lavender" to "Midnight Lavender",
    "royal_navy" to "Deep Navy Dusk",
    "sampaguita_dawn" to "Sampaguita Dawn",
    "botanical_ink" to "Botanical Ink"
)

val QUOTE_BACKGROUNDS = listOf(
    "midnight_navy" to "Deep Navy",
    "lavender_mist" to "Lavender Mist",
    "botanical_watercolor" to "Botanical Art",
    "warm_parchment" to "Ivory Parchment",
    "twilight_plum" to "Twilight Plum"
)

val QUOTE_FONT_STYLES = listOf(
    "SERIF" to "Playfair Editorial",
    "LITERARY" to "Lora Book",
    "CALLIGRAPHY" to "Dancing Script",
    "MODERN" to "Jakarta Clean"
)

val BOOK_COVER_KEYS = listOf(
    "moonlight" to "Crescent Moon",
    "tahanan" to "Tahanan Dusk",
    "botanical" to "Botanical Ink",
    "hero" to "Evening Journal"
)

val ACTIVITY_MOOD_PRESETS = listOf(
    "" to "Clear status",
    "Writing a poem ✨" to "Writing a poem ✨",
    "Reading verses 📖" to "Reading verses 📖",
    "Seeking inspiration 🌙" to "Seeking inspiration 🌙",
    "Open to collab 🤝" to "Open to collab 🤝",
    "Quote studio mood 🎨" to "Quote studio mood 🎨"
)

enum class PostType(val label: String) {
    POEM("Poem"),
    QUOTE("Quote"),
    QUOTE_CARD("Quote Card"),
    SHORT_STORY("Short Story"),
    BOOK_REC("Book Rec"),
    THOUGHT("Thought"),
    VIDEO("Poetry Video"),
    CHALLENGE_ENTRY("Challenge Entry");

    companion object {
        fun fromRaw(raw: String): PostType =
            entries.firstOrNull { it.name == raw } ?: POEM
    }
}

enum class ReactionType(val label: String, val emoji: String) {
    HEART("Love", "❤️"),
    INSPIRED("Inspired", "✨"),
    TEARS("Moved", "🥹"),
    APPLAUSE("Applause", "👏");

    companion object {
        fun fromRaw(raw: String): ReactionType =
            entries.firstOrNull { it.name == raw } ?: HEART
    }
}

enum class NotificationType(val label: String) {
    FOLLOW("New Follower"),
    LIKE("Reaction"),
    COMMENT("Comment"),
    REPLY("Reply"),
    BOOK_REVIEW("Book Review"),
    MENTION("Mention"),
    CHALLENGE("Challenge"),
    FRIEND_REQUEST("Friend Request"),
    FRIEND_ACCEPT("Friend Accepted"),
    MESSAGE("Direct Message");

    companion object {
        fun fromRaw(raw: String): NotificationType =
            entries.firstOrNull { it.name == raw } ?: LIKE
    }
}

enum class FriendStatus {
    NONE,
    OUTGOING_PENDING,
    INCOMING_PENDING,
    FRIENDS
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val favoriteCategory: String = "Filipino Poetry",
    val avatarKey: String = "quill_navy",
    val avatarData: String? = null,
    val coverTheme: String = "midnight_lavender",
    val publicAccount: Boolean = true,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val likesReceivedCount: Long = 0L,
    val poemsCount: Long = 0L,
    val booksCount: Long = 0L,
    val points: Long = 0L,
    val badges: List<String> = emptyList(),
    val suspended: Boolean = false,
    val online: Boolean = false,
    val activityStatus: String = "",
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

private const val ONLINE_FRESHNESS_WINDOW_MS = 5 * 60 * 1000L

fun UserProfile.isCurrentlyOnline(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (!online) return false
    val lastMs = lastActiveAt?.toDate()?.time ?: return true
    return (nowMillis - lastMs) <= ONLINE_FRESHNESS_WINDOW_MS
}

fun UserProfile.lastSeenLabel(nowMillis: Long = System.currentTimeMillis()): String {
    if (isCurrentlyOnline(nowMillis)) return "Active now"
    val lastMs = lastActiveAt?.toDate()?.time ?: return "Offline"
    val diffSec = ((nowMillis - lastMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Active just now"
        diffSec < 3600L -> "Active ${diffSec / 60L}m ago"
        diffSec < 86400L -> "Active ${diffSec / 3600L}h ago"
        else -> "Active ${diffSec / 86400L}d ago"
    }
}

fun Timestamp?.relativeTimeLabel(nowMillis: Long = System.currentTimeMillis()): String {
    val ts = this ?: return "Just now"
    val diffSec = ((nowMillis - ts.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        diffSec < 604800L -> "${diffSec / 86400L}d ago"
        else -> "${diffSec / 604800L}w ago"
    }
}

@Keep
@IgnoreExtraProperties
data class PrivateAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarKey: String = "quill_navy",
    val postType: String = PostType.POEM.name,
    val category: String = "Love Poems",
    val title: String = "",
    val body: String = "",
    val quoteBackground: String = "midnight_navy",
    val quoteFontStyle: String = "SERIF",
    val mediaType: String = "NONE",
    val mediaData: String? = null,
    val mediaUri: String? = null,
    val videoDurationSec: Long = 0L,
    val hashtags: List<String> = emptyList(),
    val challengeId: String? = null,
    val bookId: String? = null,
    val bookTitle: String? = null,
    val aiAssisted: Boolean = false,
    val visibility: String = "PUBLIC",
    val featured: Boolean = false,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val parentCommentId: String? = null,
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Bookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val postTitle: String = "",
    val authorName: String = "",
    val category: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikedPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val reactionType: String = ReactionType.HEART.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetUserId: String = "",
    val followerName: String = "",
    val targetName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Book(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val title: String = "",
    val synopsis: String = "",
    val category: String = "Filipino Poetry",
    val coverKey: String = "moonlight",
    val chapterCount: Long = 0L,
    val averageRating: Double = 0.0,
    val reviewsCount: Long = 0L,
    val featured: Boolean = false,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val authorId: String = "",
    val chapterNumber: Long = 1L,
    val title: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookReview(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val userId: String = "",
    val reviewerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReadingProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val authorName: String = "",
    val listName: String = "Favorites",
    val currentChapterIndex: Long = 0L,
    val progressPercent: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Challenge(
    @DocumentId val id: String = "",
    val title: String = "",
    val promptText: String = "",
    val challengeType: String = "DAILY",
    val requiredWords: List<String> = emptyList(),
    val status: String = "ACTIVE",
    val entriesCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val type: String = NotificationType.LIKE.name,
    val message: String = "",
    val targetId: String = "",
    val readStatus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    val blockedBy: List<String> = emptyList(),
    val unreadBy: List<String> = emptyList(),
    val typingBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val sharedPostId: String? = null,
    val sharedPostTitle: String? = null,
    val sharedPostExcerpt: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUserId: String = "",
    val fromName: String = "",
    val fromUsername: String = "",
    val fromAvatarKey: String = "quill_navy",
    val toUserId: String = "",
    val toName: String = "",
    val toUsername: String = "",
    val toAvatarKey: String = "quill_navy",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val userIds: List<String> = emptyList(),
    val userNames: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val targetOwnerId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnnouncementItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val active: Boolean = true,
    val authorName: String = FOUNDER_DISPLAY_CREDIT,
    @ServerTimestamp val createdAt: Timestamp? = null
)

val COMMUNITY_GUIDELINES = listOf(
    "Originality & Copyright: Publish only your own original poems, stories, quotes, and books—or clearly credit public domain/authorized works.",
    "Protected Digital Books: Copying or republishing another author's book chapters without permission is strictly prohibited.",
    "Respect & Empathy: Critique literature kindly. Harassment, hate speech, bullying, and personal attacks are never tolerated.",
    "AI Transparency: Works created or refined with the ANGELRYN AI Writing Assistant are labeled AI-Assisted to honor human authorship.",
    "Safety Controls: Use Mute, Block, and Report tools anytime to protect your creative space."
)

const val FOUNDER_PERSONAL_INTRODUCTION =
    "Hello! I'm Jayson Angeles, also known as JayBenta Digits.\n\n" +
        "I created ANGELRYN from a personal story and an inspiration that stayed with me for years.\n\n" +
        "There was someone I admired from Grade 7 until Grade 12. I never found the courage to tell her how I felt. Even as time passed, that story remained a part of my memories.\n\n" +
        "Instead of expressing everything through words alone, I decided to turn that inspiration into something creative.\n\n" +
        "That's one of the personal stories behind the name ANGELRYN.\n\n" +
        "I wanted to create a platform where people can express their thoughts, emotions, stories, and creativity through poetry.\n\n" +
        "Because sometimes, the words we cannot say become the stories we write.\n\n" +
        "Sincerely yours,\n\n" +
        "Jayson Angeles\n" +
        "AKA JayBenta Digits"

val FOUNDER_EDUCATION_BACKGROUND = listOf(
    "Capo Elementary School",
    "Tangkul San Isidro Elementary School",
    "Manaring Integrated School",
    "ISAT – TESDA Diploma in Restaurant Operations Technology"
)

@Keep
@IgnoreExtraProperties
data class DeveloperProfile(
    @DocumentId val id: String = "founder",
    val name: String = "Jayson Angeles",
    val publicIdentity: String = FOUNDER_DISPLAY_CREDIT,
    val role: String = "Founder, Creator & Publisher of ANGELRYN",
    val brand: String = "JayBenta Digits",
    val origin: String = "Philippines \uD83C\uDDF5\uD83C\uDDED",
    val shortBio: String = "Filipino founder, literary community builder, and creator turning heartfelt memories into creative technology.",
    val educationHistory: List<String> = FOUNDER_EDUCATION_BACKGROUND,
    val personalIntroduction: String = FOUNDER_PERSONAL_INTRODUCTION,
    val aboutAngelryn: String = "ANGELRYN (\"Where Words Find Their Way.\") is a Gawang Pinoy social platform for poetry, quotes, digital books, spoken-word performances, creative challenges, and literary community.",
    val messageFromFounder: String = "Sometimes the words we cannot say aloud become the poems that heal others. Welcome to your creative home on ANGELRYN.",
    val optionalNotes: String = "",
    val publicBirthdayDisplay: String = "",
    val avatarData: String? = null,
    val coverData: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeveloperPrivateDetails(
    @DocumentId val id: String = "founder_private",
    val birthday: String = "",
    val privateNotes: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun Long.formatMmSs(): String {
    val safe = coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return "%02d:%02d".format(mins, secs)
}

enum class LiveRoomType(val label: String) {
    SOLO("Solo Live Stage"),
    PK_BATTLE("1v1 Live PK Battle");

    companion object {
        fun fromRaw(raw: String): LiveRoomType =
            entries.firstOrNull { it.name == raw } ?: PK_BATTLE
    }
}

enum class LiveRoomStatus {
    WAITING_OPPONENT,
    LIVE,
    ENDED;

    companion object {
        fun fromRaw(raw: String): LiveRoomStatus =
            entries.firstOrNull { it.name == raw } ?: LIVE
    }
}

enum class LiveGiftType(val label: String, val emoji: String, val points: Long) {
    TAP_BOOST("Cheer", "\uD83D\uDD25", 1L),
    ROSE("Sampaguita", "\uD83C\uDF39", 5L),
    STARLIGHT("Starlight", "\u2728", 15L),
    GOLDEN_QUILL("Golden Quill", "\uD83D\uDCDC", 50L),
    MAKATA_CROWN("Makata Crown", "\uD83D\uDC51", 100L)
}

@Keep
@IgnoreExtraProperties
data class LiveRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Filipino Poetry",
    val roomType: String = LiveRoomType.PK_BATTLE.name,
    val status: String = LiveRoomStatus.WAITING_OPPONENT.name,
    val hostId: String = "",
    val hostName: String = "",
    val hostUsername: String = "",
    val hostAvatarKey: String = "quill_navy",
    val hostVerse: String = "",
    val hostScore: Long = 0L,
    val opponentId: String = "",
    val opponentName: String = "",
    val opponentUsername: String = "",
    val opponentAvatarKey: String = "crescent_lavender",
    val opponentVerse: String = "",
    val opponentScore: Long = 0L,
    val roundDurationSec: Long = 120L,
    val battleStartedAtMs: Long = 0L,
    val battleEndsAtMs: Long = 0L,
    val viewerCount: Long = 1L,
    val likesCount: Long = 0L,
    val winnerSide: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarKey: String = "quill_navy",
    val messageType: String = "CHAT",
    val targetSide: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)


