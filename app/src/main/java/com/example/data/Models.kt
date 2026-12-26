package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val FOUNDER_PRIMARY_EMAIL = "angelesjayso333@gmail.com"
val FOUNDER_ADMIN_EMAILS = setOf(FOUNDER_PRIMARY_EMAIL)
fun isFounderAdminEmail(email: String?): Boolean =
    !email.isNullOrBlank() && FOUNDER_ADMIN_EMAILS.any { it.equals(email.trim(), ignoreCase = true) }

const val FOUNDER_NAME = "Jayson Angeles"
const val FOUNDER_USERNAME = "JayBenta Digits"
const val FOUNDER_ROLE = "Founder & Publisher of ANGELRYN"
const val FOUNDER_DISPLAY_CREDIT = "Jayson Angeles AKA JayBenta Digits"
const val BRAND_IDENTITY = "Gawang Pinoy"
const val APP_TAGLINE = "Where Words Find Their Way."
const val APP_SHARE_URL = "https://ais-pre-wqeyjaf5cngcdzjtp5najc-820823566768.asia-east1.run.app"
const val VERIFICATION_FEE_PHP = 49
const val DEFAULT_NGL_PROMPT = "Send me an anonymous verse, confession, or honest note!"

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
    "color:red" to "Red",
    "color:orange" to "Orange",
    "color:yellow" to "Yellow",
    "color:green" to "Green",
    "color:teal" to "Teal",
    "color:blue" to "Blue",
    "color:purple" to "Purple",
    "color:pink" to "Pink",
    "color:gold" to "Gold",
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

const val PAYMENTS_TEMPORARILY_LOCKED = true
const val PAYMENTS_LOCKED_MESSAGE =
    "Payments are temporarily unavailable. ANGELRYN is preparing its official payment system. Please check again later."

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
    APPLAUSE("Applause", "👏"),
    LIKE("Like", "👍"),
    CARE("Care", "🤗"),
    HAHA("Haha", "😂"),
    WOW("Wow", "😮"),
    SAD("Sad", "😢");

    companion object {
        fun fromRaw(raw: String): ReactionType =
            entries.firstOrNull { it.name == raw } ?: HEART

        val feedPickerReactions: List<ReactionType> = listOf(LIKE, HEART, CARE, HAHA, WOW, SAD)
    }
}

enum class NotificationType(val label: String) {
    FOLLOW("New Follower"),
    LIKE("Reaction"),
    COMMENT("Comment"),
    REPLY("Reply"),
    BOOK_REVIEW("Book Review"),
    REPOST("Repost"),
    MENTION("Mention"),
    CHALLENGE("Challenge"),
    FRIEND_REQUEST("Friend Request"),
    FRIEND_ACCEPT("Friend Accepted"),
    MESSAGE("Direct Message"),
    ANONYMOUS_MESSAGE("Anonymous Whisper"),
    VERIFICATION("Verification Update"),
    GROUP_INVITE("Group Chat"),
    GROUP_EVENT("Group Event"),
    POEM_PERMISSION("Message-to-Poem"),
    ADMIN_NOTICE("Founder Notice"),
    HELP_SUPPORT("Help Support"),
    BIRTHDAY("Birthday"),
    STORY("Story"),
    COMMUNITY("Community"),
    EVENT("Event"),
    COLLAB("Collaboration"),
    VOICE("Voice"),
    WEEKLY_AWARD("Weekly Award"),
    NOTE_SHARE("Shared Note"),
    NOTE_FORM("Note Form"),
    QUIZ_INVITE("Quiz Race Invite");

    companion object {
        fun fromRaw(raw: String): NotificationType =
            entries.firstOrNull { it.name == raw } ?: LIKE
    }
}

enum class VerifiedBadgeTier {
    NONE,
    BLUE,
    GOLD;

    companion object {
        fun fromRaw(raw: String?): VerifiedBadgeTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class VerificationFeatureType(val label: String, val pricePhp: Int) {
    BLUE_BADGE("Blue Verified Badge", 49),
    ANON_IDENTITY_REVEAL("Anonymous Identity Disclosure", 49);

    companion object {
        fun fromRaw(raw: String): VerificationFeatureType =
            entries.firstOrNull { it.name == raw } ?: BLUE_BADGE
    }
}

enum class PaymentMethodType(val label: String) {
    GCASH("GCash"),
    STAPAY("StaPay");

    companion object {
        fun fromRaw(raw: String): PaymentMethodType =
            entries.firstOrNull { it.name == raw } ?: GCASH
    }
}

enum class VerificationStatus(val label: String) {
    PENDING("Pending Admin Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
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
    val nickname: String = "",
    val gender: String = "",
    val location: String = "",
    val bio: String = "",
    val favoriteCategory: String = "Filipino Poetry",
    val avatarKey: String = "quill_navy",
    val avatarData: String? = null,
    val coverTheme: String = "midnight_lavender",
    val coverData: String? = null,
    val publicAccount: Boolean = true,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val likesReceivedCount: Long = 0L,
    val poemsCount: Long = 0L,
    val booksCount: Long = 0L,
    val points: Long = 0L,
    val badges: List<String> = emptyList(),
    val suspended: Boolean = false,
    val restricted: Boolean = false,
    val featured: Boolean = false,
    val nominatedTitle: String = "",
    val verifiedBadgeTier: String = "NONE",
    val blueBadgeEligible: Boolean = false,
    val anonymousRevealUnlocked: Boolean = false,
    val nglPrompt: String = DEFAULT_NGL_PROMPT,
    val allowAnonymousMessages: Boolean = true,
    val nglBlockedWords: List<String> = emptyList(),
    val online: Boolean = false,
    val activityStatus: String = "",
    val birthMonth: Long = 0L,
    val birthDay: Long = 0L,
    val birthdayVisible: Boolean = true,
    val birthdayNotifyFriends: Boolean = true,
    val birthdayShowInFeed: Boolean = true,
    val showBirthYear: Boolean = false,
    val publicBirthYear: Long = 0L,
    val profileViewsCount: Long = 0L,
    val profileTheme: String = "classic_navy",
    val favoriteQuote: String = "",
    val featuredPostIds: List<String> = emptyList(),
    val featuredBookIds: List<String> = emptyList(),
    val profileMusicVideoId: String = "",
    val profileMusicTitle: String = "",
    val profileMusicArtist: String = "",
    val profileMusicStartSec: Long = 0L,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun UserProfile.badgeTier(): VerifiedBadgeTier = VerifiedBadgeTier.fromRaw(verifiedBadgeTier)

fun UserProfile.isRecognizedForBlueBadge(config: PaymentConfig = PaymentConfig()): Boolean {
    if (badgeTier() != VerifiedBadgeTier.NONE) return true
    if (!config.blueBadgeRequireFounderUnlock) return true
    if (blueBadgeEligible) return true
    if (config.autoUnlockRecognizedWriters) {
        val meetsMilestones = followersCount >= config.minFollowersForBlueBadge &&
            poemsCount >= config.minPoemsForBlueBadge
        if (featured || nominatedTitle.isNotBlank() || meetsMilestones) {
            return true
        }
    }
    return false
}

fun UserProfile.blueBadgeRecognitionSummary(config: PaymentConfig = PaymentConfig()): String {
    return when {
        badgeTier() != VerifiedBadgeTier.NONE -> "Verified (${badgeTier().name})"
        !config.blueBadgeRequireFounderUnlock -> "Open to all writers"
        blueBadgeEligible -> "Unlocked by Founder (Recognized Writer)"
        config.autoUnlockRecognizedWriters && (featured || nominatedTitle.isNotBlank() ||
            (followersCount >= config.minFollowersForBlueBadge && poemsCount >= config.minPoemsForBlueBadge)) ->
            "Auto-Unlocked (Recognized Writer)"
        config.autoUnlockRecognizedWriters ->
            "Locked • Needs Founder unlock or ${config.minFollowersForBlueBadge} followers & ${config.minPoemsForBlueBadge} poems"
        else -> "Locked • Founder unlocks access once your account is recognized"
    }
}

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

fun Timestamp?.dateTimeLabel(): String {
    val ts = this ?: return "Just now"
    val fmt = java.text.SimpleDateFormat("MMM d, yyyy • h:mm a", java.util.Locale.getDefault())
    return fmt.format(ts.toDate())
}

@Keep
@IgnoreExtraProperties
data class PrivateAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val blockedUserIds: List<String> = emptyList(),
    val birthYear: Long = 0L,
    val closeFriendIds: List<String> = emptyList(),
    val securityConfigured: Boolean = false,
    val securityMethod: String = "NONE",
    val pinHash: String = "",
    val pinSalt: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val failedAttempts: Long = 0L,
    val lockoutUntilMs: Long = 0L,
    val registrationCompleted: Boolean = false,
    @ServerTimestamp val securityUpdatedAt: Timestamp? = null,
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
    val repostedFromPostId: String? = null,
    val repostedFromAuthorId: String = "",
    val repostedFromAuthorName: String = "",
    val repostedFromAuthorUsername: String = "",
    val repostedFromTitle: String = "",
    val repostedFromBody: String = "",
    val aiAssisted: Boolean = false,
    val visibility: String = "PUBLIC",
    val featured: Boolean = false,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val closeFriendAllowedIds: List<String> = emptyList(),
    val gameType: String? = null,
    val gameScore: Long = 0L,
    val gameBestScore: Long = 0L,
    val gameLevel: Int = 0,
    val gameMode: String? = null,
    val gameOpponentName: String? = null,
    val gameOpponentScore: Long? = null,
    val gameRecordedFrames: Int = 0,
    val gamePreviewGrid: String? = null,
    val gameVoiceAudio: String? = null,
    val gameVoiceSec: Long = 0L,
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
    val authorAvatarKey: String = "quill_navy",
    val authorAvatarData: String? = null,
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
data class PostReaction(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userUsername: String = "",
    val userAvatarKey: String = "quill_navy",
    val userAvatarData: String? = null,
    val reactionType: String = ReactionType.HEART.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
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
    val coverData: String? = null,
    val language: String = "English",
    val genre: String = "Poetry",
    val publicationDate: String = "",
    val readingCategory: String = "Contemporary Poetry",
    val fileType: String = "CHAPTERS",
    val fileName: String = "",
    val fileData: String? = null,
    val previewText: String = "",
    val copyrightConfirmed: Boolean = true,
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
    val actorUsername: String = "",
    val actorAvatarKey: String = "quill_navy",
    val actorAvatarData: String? = null,
    val type: String = NotificationType.LIKE.name,
    val message: String = "",
    val targetId: String = "",
    val secondaryTargetId: String = "",
    val readStatus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val conversationType: String = "DIRECT",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val memberNicknames: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    val blockedBy: List<String> = emptyList(),
    val unreadBy: List<String> = emptyList(),
    val typingBy: List<String> = emptyList(),
    val pinnedBy: List<String> = emptyList(),
    val archivedBy: List<String> = emptyList(),
    val mutedBy: List<String> = emptyList(),
    val groupName: String = "",
    val groupDescription: String = "",
    val groupAnnouncement: String = "",
    val groupAvatarData: String? = null,
    val inviteCode: String = "",
    val createdBy: String = "",
    val adminIds: List<String> = emptyList(),
    val moderatorIds: List<String> = emptyList(),
    val featuredGroup: Boolean = false,
    val pinnedMessageId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun String.shortChatDisplayName(): String {
    val cleaned = this
        .substringBefore(" • ")
        .substringBefore(" — ")
        .substringBefore(" - ")
        .substringBefore(" (")
        .trim()
    val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "Writer"
        words.size <= 2 -> words.joinToString(" ")
        else -> "${words[0]} ${words[1]}"
    }
}

fun Conversation.isGroup(): Boolean = conversationType == "GROUP"
fun Conversation.isGroupAdmin(uid: String): Boolean =
    isGroup() && (uid == createdBy || uid in adminIds)
fun Conversation.isGroupStaff(uid: String): Boolean =
    isGroup() && (uid == createdBy || uid in adminIds || uid in moderatorIds)

fun Conversation.memberDisplayName(
    uid: String,
    writersById: Map<String, UserProfile> = emptyMap(),
    fallback: String = ""
): String {
    val nick = memberNicknames[uid]?.trim().orEmpty()
    if (nick.isNotEmpty()) return nick
    val raw = writersById[uid]?.displayName?.takeIf { it.isNotBlank() }
        ?: participantNames[uid]?.takeIf { it.isNotBlank() }
        ?: fallback.ifBlank { "Writer" }
    return raw.shortChatDisplayName()
}

fun Conversation.displayTitle(currentUserId: String, writersById: Map<String, UserProfile> = emptyMap()): String {
    if (isGroup()) return groupName.ifBlank { "Literary Circle" }
    val otherUid = participantIds.firstOrNull { it != currentUserId }.orEmpty()
    return memberDisplayName(otherUid, writersById)
}

val MESSAGE_REACTION_EMOJIS = listOf("❤️", "✨", "🔥", "😂", "👏", "🥹")

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderUsername: String = "",
    val senderAvatarKey: String = "quill_navy",
    val senderAvatarData: String? = null,
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "TEXT",
    val mediaData: String? = null,
    val mediaUri: String? = null,
    val documentName: String? = null,
    val documentMimeType: String? = null,
    val documentData: String? = null,
    val audioData: String? = null,
    val audioDurationSec: Long = 0L,
    val voiceTitle: String? = null,
    val replyToMessageId: String? = null,
    val replyToText: String? = null,
    val replyToSenderName: String? = null,
    val reactions: Map<String, List<String>> = emptyMap(),
    val mentionUserIds: List<String> = emptyList(),
    val readBy: List<String> = emptyList(),
    val pinned: Boolean = false,
    val edited: Boolean = false,
    val sharedPostId: String? = null,
    val sharedPostTitle: String? = null,
    val sharedPostExcerpt: String? = null,
    val isAiAssistant: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupPoll(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val allowMultiple: Boolean = false,
    val isAnonymous: Boolean = false,
    val closesAtMs: Long = 0L,
    val closed: Boolean = false,
    val votesByUser: Map<String, List<Int>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun GroupPoll.isClosedNow(nowMs: Long = System.currentTimeMillis()): Boolean =
    closed || (closesAtMs > 0L && nowMs > closesAtMs)

@Keep
@IgnoreExtraProperties
data class PoemStanza(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val lines: String = "",
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class CollaborativePoem(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val title: String = "",
    val theme: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val stanzas: List<PoemStanza> = emptyList(),
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyQuestionResponse(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val responseText: String = "",
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class GroupDailyQuestion(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val question: String = "",
    val responses: List<DailyQuestionResponse> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupReadingItem(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val sharedById: String = "",
    val sharedByName: String = "",
    val itemType: String = "POEM",
    val refId: String = "",
    val title: String = "",
    val authorName: String = "",
    val excerpt: String = "",
    val currentReaderCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupEvent(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val description: String = "",
    val eventType: String = "Poetry Session",
    val scheduledAtLabel: String = "",
    val attendeeIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PoemPermissionRequest(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val messageId: String = "",
    val messageText: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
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
    val adminNote: String = "",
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

data class AiQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class AiQuizGame(
    val title: String,
    val topic: String,
    val difficulty: String,
    val questions: List<AiQuizQuestion>
)

@Keep
@IgnoreExtraProperties
data class AnonymousMessage(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val recipientUsername: String = "",
    val recipientName: String = "",
    val promptQuestion: String = DEFAULT_NGL_PROMPT,
    val messageText: String = "",
    val blocked: Boolean = false,
    val repliedText: String = "",
    @ServerTimestamp val repliedAt: Timestamp? = null,
    val isSharedAsPost: Boolean = false,
    val senderConsentedReveal: Boolean = false,
    val identityRevealed: Boolean = false,
    val revealedSenderId: String = "",
    val revealedSenderName: String = "",
    val revealedSenderUsername: String = "",
    val revealedSenderAvatarKey: String = "quill_navy",
    val moderationStatus: String = "ACTIVE",
    val adminSafetyNote: String = "",
    val safetyDigest: String = "",
    val needsHelp: Boolean = false,
    val angelVerified: Boolean = false,
    val angelHelpSummary: String = "",
    val helpTicketId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnonSafetyAudit(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderUsername: String = "",
    val senderAvatarKey: String = "quill_navy",
    val needsHelp: Boolean = false,
    val angelVerified: Boolean = false,
    val angelSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AngelHelpVerificationResult(
    val verifiedForFounder: Boolean,
    val needsMoreInfo: Boolean,
    val category: String,
    val urgency: String,
    val angelReply: String,
    val summaryForFounder: String
)

@Keep
@IgnoreExtraProperties
data class HelpTicket(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterUsername: String = "",
    val requesterAvatarKey: String = "quill_navy",
    val sourceType: String = "SETTINGS_HELP",
    val relatedAnonMessageId: String = "",
    val subject: String = "",
    val initialConcern: String = "",
    val category: String = "GENERAL_INQUIRY",
    val urgency: String = "NORMAL",
    val angelVerified: Boolean = false,
    val angelReply: String = "",
    val angelSummary: String = "",
    val status: String = "VERIFIED_FOR_FOUNDER",
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    val unreadByFounder: Boolean = true,
    val unreadByUser: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HelpChatMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val requesterId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "USER",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val featureType: String = VerificationFeatureType.BLUE_BADGE.name,
    val amountPhp: Long = VERIFICATION_FEE_PHP.toLong(),
    val paymentMethod: String = PaymentMethodType.GCASH.name,
    val transactionReference: String = "",
    val proofImageData: String = "",
    val status: String = VerificationStatus.PENDING.name,
    val adminNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val reviewedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    @DocumentId val id: String = "official",
    val gcashQrData: String = "",
    val gcashAccountName: String = "JA***N A. (+63 994 110 ••••)",
    val stapayQrData: String = "",
    val stapayAccountName: String = "",
    val instructions: String = "Scan the official ANGELRYN QR code via GCash or StaPay, pay exactly ₱49.00, enter your reference number, and upload your receipt screenshot for manual verification.",
    val feeAmountPhp: Long = VERIFICATION_FEE_PHP.toLong(),
    val blueBadgeRequireFounderUnlock: Boolean = true,
    val autoUnlockRecognizedWriters: Boolean = false,
    val minFollowersForBlueBadge: Long = 50L,
    val minPoemsForBlueBadge: Long = 10L,
    val blueBadgeLockReason: String = "Blue Check Badge is locked for now because your account is not yet recognized as a well-known ANGELRYN writer. Keep sharing quality poetry, grow your readers, or wait for the Founder to unlock your access.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun resolvePostBodyWithMediaFallback(
    rawBody: String,
    title: String = "",
    mediaType: String = "NONE"
): String {
    val trimmed = rawBody.trim()
    if (trimmed.isNotEmpty()) return trimmed
    val cleanTitle = title.trim()
    return when (mediaType.uppercase()) {
        "VIDEO" -> cleanTitle.ifBlank { "Shared a spoken-word video reel on ANGELRYN." }
        "IMAGE" -> cleanTitle.ifBlank { "Shared a photo reel on ANGELRYN." }
        else -> ""
    }
}

fun clampVideoDurationSec(
    durationSec: Long,
    mediaType: String = "NONE",
    postTypeName: String = PostType.POEM.name
): Long {
    val upperMedia = mediaType.uppercase()
    return when {
        upperMedia == "VIDEO" -> durationSec.coerceIn(1L, 86400L)
        upperMedia == "IMAGE" -> durationSec.coerceIn(0L, 86400L)
        postTypeName == PostType.VIDEO.name -> (if (durationSec <= 0L) 45L else durationSec).coerceIn(15L, 86400L)
        else -> durationSec.coerceIn(0L, 86400L)
    }
}

fun isPlayableVideoUriFormat(uriStr: String?): Boolean {
    if (uriStr.isNullOrBlank()) return false
    val lower = uriStr.trim().lowercase()
    return lower.startsWith("https://") ||
        lower.startsWith("http://") ||
        lower.startsWith("file://") ||
        lower.startsWith("content://")
}

