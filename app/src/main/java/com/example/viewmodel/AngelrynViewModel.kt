package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiPoetryAssistantRepository
import com.example.data.AiTaskKind
import com.example.data.AnnouncementItem
import com.example.data.Book
import com.example.data.BookReview
import com.example.data.Bookmark
import com.example.data.CategoryItem
import com.example.data.Challenge
import com.example.data.Comment
import com.example.data.Conversation
import com.example.data.DEFAULT_POETRY_CATEGORIES
import com.example.data.DeveloperPrivateDetails
import com.example.data.DeveloperProfile
import com.example.data.DirectMessage
import com.example.data.FOUNDER_ADMIN_EMAIL
import com.example.data.FriendRequest
import com.example.data.FriendStatus
import com.example.data.FriendsRepository
import com.example.data.Friendship
import com.example.data.LiteratureRepository
import com.example.data.LiveBattleRepository
import com.example.data.LiveChatMessage
import com.example.data.LiveGiftType
import com.example.data.LiveRoom
import com.example.data.LiveRoomType
import com.example.data.NotificationItem
import com.example.data.Post
import com.example.data.PostType
import com.example.data.PrivateAccount
import com.example.data.ReactionType
import com.example.data.ReadingProgress
import com.example.data.ReportItem
import com.example.data.SocialFeedRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.isCurrentlyOnline
import com.example.util.MediaUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String, val taskKind: AiTaskKind) : AiUiState
    data class Success(val text: String, val taskKind: AiTaskKind) : AiUiState
    data class Error(val message: String) : AiUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AngelrynViewModel(
    private val socialRepo: SocialFeedRepository,
    private val litRepo: LiteratureRepository,
    private val friendsRepo: FriendsRepository,
    private val liveRepo: LiveBattleRepository,
    private val aiRepo: AiPoetryAssistantRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isAdmin: Boolean =
        currentUserEmail.equals(FOUNDER_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    private val _selectedPostId = MutableStateFlow<String?>(null)
    private val _selectedBookId = MutableStateFlow<String?>(null)
    private val _selectedConversationId = MutableStateFlow<String?>(null)
    private val _selectedWriterId = MutableStateFlow<String?>(null)
    private val _selectedLiveRoomId = MutableStateFlow<String?>(null)

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()
    private var aiJob: Job? = null

    private val _appearOnlinePreference = MutableStateFlow(true)
    val appearOnlinePreference: StateFlow<Boolean> = _appearOnlinePreference.asStateFlow()

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { fbUser ->
                socialRepo.ensureUserProfile(fbUser).onFailure { err ->
                    _actionBanner.value = err.localizedMessage ?: "Profile sync issue"
                }
            }
            litRepo.bootstrapOfficialChallengesIfEmpty()
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<T>.toSafeState(defaultValue: T, label: String): StateFlow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Non-fatal error observing $label", firestoreError ?: error)
            emit(defaultValue)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = defaultValue
        )

    val currentUserProfile: StateFlow<UiState<UserProfile?>> =
        socialRepo.observeUserProfile(currentUserId).toUiState("profile")

    val privateAccount: StateFlow<PrivateAccount?> =
        socialRepo.observePrivateAccount(currentUserId).toSafeState(null, "privateAccount")

    val postsState: StateFlow<UiState<List<Post>>> =
        socialRepo.observePublicPosts().toUiState("feed")

    val writersState: StateFlow<UiState<List<UserProfile>>> =
        socialRepo.observePublicWriters().toUiState("writers")

    val booksState: StateFlow<UiState<List<Book>>> =
        litRepo.observePublicBooks().toUiState("books")

    val challengesState: StateFlow<UiState<List<Challenge>>> =
        litRepo.observeChallenges().toUiState("challenges")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        litRepo.observeNotifications().toUiState("notifications")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        litRepo.observeConversations().toUiState("conversations")

    val likedPostsMap: StateFlow<Map<String, String>> =
        socialRepo.observeLikedPostIds().toSafeState(emptyMap(), "likes")

    val bookmarksList: StateFlow<List<Bookmark>> =
        socialRepo.observeBookmarks().toSafeState(emptyList(), "bookmarks")

    val followingIds: StateFlow<Set<String>> =
        socialRepo.observeFollowingIds().toSafeState(emptySet(), "following")

    val readingLists: StateFlow<List<ReadingProgress>> =
        litRepo.observeReadingLists().toSafeState(emptyList(), "readingLists")

    val dynamicCategories: StateFlow<List<String>> =
        litRepo.observeCategories()
            .map { custom ->
                (DEFAULT_POETRY_CATEGORIES + custom.map { it.name }).distinct()
            }
            .toSafeState(DEFAULT_POETRY_CATEGORIES, "categories")

    val announcements: StateFlow<List<AnnouncementItem>> =
        litRepo.observeAnnouncements().toSafeState(emptyList(), "announcements")

    val reportsState: StateFlow<List<ReportItem>> =
        litRepo.observeReports(isAdmin).toSafeState(emptyList(), "reports")

    val adminAllUsers: StateFlow<List<UserProfile>> =
        if (isAdmin) socialRepo.observeAllUsersForAdmin().toSafeState(emptyList(), "adminUsers")
        else MutableStateFlow(emptyList())

    val adminAllPosts: StateFlow<List<Post>> =
        if (isAdmin) socialRepo.observeAllPostsForAdmin().toSafeState(emptyList(), "adminPosts")
        else MutableStateFlow(emptyList())

    val adminAllBooks: StateFlow<List<Book>> =
        if (isAdmin) litRepo.observeAllBooksForAdmin().toSafeState(emptyList(), "adminBooks")
        else MutableStateFlow(emptyList())

    val developerProfile: StateFlow<DeveloperProfile> =
        litRepo.observeDeveloperProfile()
            .map { it ?: DeveloperProfile() }
            .toSafeState(DeveloperProfile(), "developerProfile")

    val developerPrivateDetails: StateFlow<DeveloperPrivateDetails?> =
        litRepo.observeDeveloperPrivateDetails(isAdmin)
            .toSafeState(null, "developerPrivate")

    val selectedPostComments: StateFlow<List<Comment>> =
        _selectedPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else socialRepo.observeComments(postId)
        }.toSafeState(emptyList(), "comments")

    val selectedBookChapters = _selectedBookId.flatMapLatest { bookId ->
        if (bookId.isNullOrBlank()) flowOf(emptyList())
        else litRepo.observeBookChapters(bookId)
    }.toSafeState(emptyList(), "chapters")

    val selectedBookReviews: StateFlow<List<BookReview>> =
        _selectedBookId.flatMapLatest { bookId ->
            if (bookId.isNullOrBlank()) flowOf(emptyList())
            else litRepo.observeBookReviews(bookId)
        }.toSafeState(emptyList(), "reviews")

    val selectedMessages: StateFlow<List<DirectMessage>> =
        _selectedConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else litRepo.observeMessages(convId)
        }.toSafeState(emptyList(), "messages")

    val selectedWriterPosts: StateFlow<List<Post>> =
        _selectedWriterId.flatMapLatest { writerId ->
            if (writerId.isNullOrBlank()) flowOf(emptyList())
            else socialRepo.observeUserPosts(writerId)
        }.toSafeState(emptyList(), "writerPosts")

    val liveRoomsState: StateFlow<UiState<List<LiveRoom>>> =
        liveRepo.observeLiveRooms().toUiState("liveRooms")

    val selectedLiveRoomMessages: StateFlow<List<LiveChatMessage>> =
        _selectedLiveRoomId.flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(emptyList())
            else liveRepo.observeRoomMessages(roomId)
        }.toSafeState(emptyList(), "liveMessages")

    val unreadNotificationCount: StateFlow<Int> =
        notificationsState.map { state ->
            when (state) {
                is UiState.Success -> state.data.count { !it.readStatus }
                else -> 0
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val unreadMessagesCount: StateFlow<Int> =
        conversationsState.map { state ->
            when (state) {
                is UiState.Success -> state.data.count { currentUserId in it.unreadBy }
                else -> 0
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val friendships: StateFlow<List<Friendship>> =
        friendsRepo.observeFriendships().toSafeState(emptyList(), "friendships")

    val incomingFriendRequests: StateFlow<List<FriendRequest>> =
        friendsRepo.observeIncomingFriendRequests().toSafeState(emptyList(), "incomingFriendRequests")

    val sentFriendRequests: StateFlow<List<FriendRequest>> =
        friendsRepo.observeSentFriendRequests().toSafeState(emptyList(), "sentFriendRequests")

    val friendIds: StateFlow<Set<String>> =
        friendships.map { list ->
            list.mapNotNull { fr -> fr.userIds.firstOrNull { it != currentUserId } }.toSet()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val pendingFriendRequestCount: StateFlow<Int> =
        incomingFriendRequests.map { it.size }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val trendingHashtags: StateFlow<List<Pair<String, Int>>> =
        postsState.map { state ->
            if (state is UiState.Success) {
                state.data.flatMap { it.hashtags }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(12)
                    .map { it.key to it.value }
            } else emptyList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val leaderboardWriters: StateFlow<List<UserProfile>> =
        combine(writersState, currentUserProfile) { writersUi, meUi ->
            val list = (writersUi as? UiState.Success)?.data ?: emptyList()
            val me = (meUi as? UiState.Success)?.data
            val combined = if (me != null && list.none { it.userId == me.userId }) list + me else list
            combined.sortedByDescending { it.points }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val onlineWriters: StateFlow<List<UserProfile>> =
        combine(writersState, currentUserProfile) { writersUi, meUi ->
            val list = (writersUi as? UiState.Success)?.data ?: emptyList()
            val me = (meUi as? UiState.Success)?.data
            val combined = if (me != null && list.none { it.userId == me.userId }) list + me else list
            val now = System.currentTimeMillis()
            combined
                .filter { it.isCurrentlyOnline(now) }
                .sortedWith(
                    compareByDescending<UserProfile> { it.userId == currentUserId }
                        .thenByDescending { it.lastActiveAt?.seconds ?: 0L }
                        .thenByDescending { it.points }
                )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun setPresence(online: Boolean, activityStatus: String? = null) {
        val effectiveOnline = online && _appearOnlinePreference.value
        viewModelScope.launch {
            socialRepo.updatePresence(effectiveOnline, activityStatus)
        }
    }

    fun toggleAppearOnline(enabled: Boolean) {
        _appearOnlinePreference.value = enabled
        viewModelScope.launch {
            socialRepo.updatePresence(online = enabled).onSuccess {
                _actionBanner.value = if (enabled) "You are now visible as Online." else "Switched to Quiet / Away mode."
            }
        }
    }

    fun updateActivityMood(mood: String) {
        viewModelScope.launch {
            socialRepo.updatePresence(online = _appearOnlinePreference.value, activityStatus = mood).onSuccess {
                _actionBanner.value = if (mood.isBlank()) "Writing mood cleared." else "Live status: $mood"
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to update live mood."
            }
        }
    }

    fun clearBanner() {
        _actionBanner.value = null
    }

    fun showBanner(msg: String) {
        _actionBanner.value = msg
    }

    fun selectPostForComments(postId: String?) {
        _selectedPostId.value = postId
    }

    fun selectBook(bookId: String?) {
        _selectedBookId.value = bookId
    }

    fun selectConversation(convId: String?) {
        _selectedConversationId.value = convId
    }

    fun selectWriter(writerId: String?) {
        _selectedWriterId.value = writerId
    }

    fun selectLiveRoom(roomId: String?) {
        _selectedLiveRoomId.value = roomId
    }

    private fun activeUserOrFallback(): UserProfile {
        val current = (currentUserProfile.value as? UiState.Success)?.data
        if (current != null) return current
        val fb = Firebase.auth.currentUser
        return UserProfile(
            id = currentUserId,
            userId = currentUserId,
            username = fb?.email?.substringBefore("@") ?: "poet",
            displayName = fb?.displayName ?: "ANGELRYN Poet"
        )
    }

    fun updateProfile(
        username: String,
        displayName: String,
        bio: String,
        favoriteCategory: String,
        avatarKey: String,
        avatarData: String?,
        coverTheme: String,
        publicAccount: Boolean
    ) {
        viewModelScope.launch {
            socialRepo.updateProfile(
                username, displayName, bio, favoriteCategory, avatarKey, avatarData, coverTheme, publicAccount
            ).onSuccess {
                _actionBanner.value = "Profile updated."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to update profile."
            }
        }
    }

    fun createPost(
        postType: PostType,
        category: String,
        title: String,
        body: String,
        quoteBackground: String = "midnight_navy",
        quoteFontStyle: String = "SERIF",
        mediaType: String = "NONE",
        mediaData: String? = null,
        mediaUri: String? = null,
        videoDurationSec: Long = 0L,
        hashtags: List<String> = emptyList(),
        challengeId: String? = null,
        bookId: String? = null,
        bookTitle: String? = null,
        aiAssisted: Boolean = false
    ) {
        val author = activeUserOrFallback()
        if (author.suspended) {
            _actionBanner.value = "Your account is currently suspended from publishing."
            return
        }
        val normalizedMediaType = when (mediaType) {
            "IMAGE", "VIDEO", "NONE" -> mediaType
            else -> if (!mediaUri.isNullOrBlank()) "VIDEO" else if (!mediaData.isNullOrBlank()) "IMAGE" else "NONE"
        }
        viewModelScope.launch {
            socialRepo.createPost(
                author = author,
                postType = postType,
                category = category,
                title = title,
                body = body,
                quoteBackground = quoteBackground,
                quoteFontStyle = quoteFontStyle,
                mediaType = normalizedMediaType,
                mediaData = mediaData,
                mediaUri = mediaUri,
                videoDurationSec = videoDurationSec,
                hashtags = hashtags,
                challengeId = challengeId,
                bookId = bookId,
                bookTitle = bookTitle,
                aiAssisted = aiAssisted
            ).onSuccess {
                _actionBanner.value = "${postType.label} published to ANGELRYN!"
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to publish post."
            }
        }
    }

    fun toggleReaction(post: Post, reactionType: ReactionType) {
        val existing = likedPostsMap.value[post.id]
        val me = activeUserOrFallback()
        viewModelScope.launch {
            socialRepo.toggleReaction(post, me, reactionType, existing)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Reaction failed." }
        }
    }

    fun toggleBookmark(post: Post) {
        val isBookmarked = bookmarksList.value.any { it.postId == post.id }
        viewModelScope.launch {
            socialRepo.toggleBookmark(post, isBookmarked).onSuccess {
                _actionBanner.value = if (isBookmarked) "Removed from bookmarks." else "Saved to bookmarks."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Bookmark failed."
            }
        }
    }

    fun addComment(post: Post, body: String, parentCommentId: String? = null) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            socialRepo.addComment(post, me, body, parentCommentId)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Comment failed." }
        }
    }

    fun sharePost(postId: String) {
        viewModelScope.launch {
            socialRepo.incrementShareCount(postId)
        }
    }

    fun updatePost(
        postId: String,
        title: String,
        body: String,
        category: String,
        hashtags: List<String>
    ) {
        viewModelScope.launch {
            socialRepo.updatePost(postId, title, body, category, hashtags).onSuccess {
                _actionBanner.value = "Post updated."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not update post."
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            socialRepo.deletePost(postId).onSuccess {
                _actionBanner.value = "Post deleted."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not delete post."
            }
        }
    }

    fun sendFriendRequest(targetUser: UserProfile) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            friendsRepo.sendFriendRequest(me, targetUser).onSuccess {
                _actionBanner.value = "Friend request sent to ${targetUser.displayName}."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to send friend request."
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            friendsRepo.acceptFriendRequest(request, me).onSuccess {
                _actionBanner.value = "You and ${request.fromName} are now friends!"
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not accept request."
            }
        }
    }

    fun declineFriendRequest(request: FriendRequest) {
        viewModelScope.launch {
            friendsRepo.declineFriendRequest(request).onSuccess {
                _actionBanner.value = "Friend request declined."
            }
        }
    }

    fun cancelFriendRequest(requestId: String) {
        viewModelScope.launch {
            friendsRepo.cancelFriendRequest(requestId).onSuccess {
                _actionBanner.value = "Friend request canceled."
            }
        }
    }

    fun unfriend(targetUser: UserProfile) {
        viewModelScope.launch {
            friendsRepo.unfriend(targetUser.userId).onSuccess {
                _actionBanner.value = "Removed ${targetUser.displayName} from friends."
            }
        }
    }

    fun toggleFollow(targetUser: UserProfile) {
        val me = activeUserOrFallback()
        val isFollowing = targetUser.userId in followingIds.value
        viewModelScope.launch {
            socialRepo.toggleFollow(me, targetUser, isFollowing).onSuccess {
                _actionBanner.value = if (isFollowing) "Unfollowed ${targetUser.displayName}." else "Following ${targetUser.displayName}."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Follow action failed."
            }
        }
    }

    fun submitReport(targetType: String, targetId: String, targetOwnerId: String, reason: String) {
        viewModelScope.launch {
            socialRepo.submitReport(targetType, targetId, targetOwnerId, reason).onSuccess {
                _actionBanner.value = "Report submitted for publisher review."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to submit report."
            }
        }
    }

    fun toggleBlockUser(targetUserId: String) {
        val currentlyBlocked = targetUserId in (privateAccount.value?.blockedUserIds ?: emptyList())
        viewModelScope.launch {
            socialRepo.toggleBlockUser(targetUserId, currentlyBlocked).onSuccess {
                _actionBanner.value = if (currentlyBlocked) "User unblocked." else "User blocked."
            }
        }
    }

    fun publishBook(
        title: String,
        synopsis: String,
        category: String,
        coverKey: String,
        firstChapterTitle: String,
        firstChapterContent: String
    ) {
        val author = activeUserOrFallback()
        viewModelScope.launch {
            litRepo.publishBookWithFirstChapter(
                author, title, synopsis, category, coverKey, firstChapterTitle, firstChapterContent
            ).onSuccess {
                _actionBanner.value = "Book \"$title\" published to Digital Bookshelf!"
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Book publish failed."
            }
        }
    }

    fun addChapter(book: Book, chapterTitle: String, content: String) {
        viewModelScope.launch {
            litRepo.addChapterToBook(book, chapterTitle, content).onSuccess {
                _actionBanner.value = "Chapter added to \"${book.title}\"."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to add chapter."
            }
        }
    }

    fun submitReview(book: Book, rating: Long, comment: String) {
        val reviewer = activeUserOrFallback()
        viewModelScope.launch {
            litRepo.submitBookReview(book, reviewer, rating, comment).onSuccess {
                _actionBanner.value = "Review saved!"
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to submit review."
            }
        }
    }

    fun saveReadingProgress(book: Book, listName: String, chapterIndex: Long, percent: Long) {
        viewModelScope.launch {
            litRepo.saveReadingProgress(book, listName, chapterIndex, percent).onSuccess {
                _actionBanner.value = "Saved to \"$listName\" ($percent%)."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to update reading progress."
            }
        }
    }

    fun createChallenge(title: String, promptText: String, type: String, wordsCsv: String) {
        val words = wordsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            litRepo.createChallenge(title, promptText, type, words).onSuccess {
                _actionBanner.value = "Challenge created!"
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to create challenge."
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            litRepo.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        val unreadIds = (notificationsState.value as? UiState.Success)?.data
            ?.filter { !it.readStatus }
            ?.map { it.id }
            ?: emptyList()
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            litRepo.markAllNotificationsRead(unreadIds).onSuccess {
                _actionBanner.value = "All notifications marked as read."
            }
        }
    }

    fun startConversationWith(targetUser: UserProfile, onOpened: (String) -> Unit) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            litRepo.getOrCreateConversation(me, targetUser).onSuccess { convId ->
                _selectedConversationId.value = convId
                onOpened(convId)
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not open chat."
            }
        }
    }

    fun sendMessage(conversation: Conversation, text: String, sharedPost: Post? = null) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            litRepo.sendDirectMessage(conversation, me, text, sharedPost)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Message failed." }
        }
    }

    fun markConversationRead(conversation: Conversation) {
        if (currentUserId !in conversation.unreadBy) return
        viewModelScope.launch {
            litRepo.markConversationRead(conversation)
        }
    }

    fun setTypingStatus(conversation: Conversation, isTyping: Boolean) {
        viewModelScope.launch {
            litRepo.setTypingStatus(conversation, isTyping)
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            litRepo.deleteDirectMessage(conversationId, messageId).onSuccess {
                _actionBanner.value = "Message unsent."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not unsend message."
            }
        }
    }

    fun toggleBlockConversation(conversation: Conversation) {
        viewModelScope.launch {
            litRepo.toggleBlockInConversation(conversation)
                .onSuccess { _actionBanner.value = "Conversation privacy updated." }
        }
    }

    fun downloadQuoteCard(
        context: Context,
        quoteText: String,
        authorName: String,
        backgroundKey: String,
        fontStyleKey: String
    ) {
        viewModelScope.launch {
            MediaUtils.saveQuoteCardToGallery(context, quoteText, authorName, backgroundKey, fontStyleKey)
                .onSuccess { fileName ->
                    _actionBanner.value = "Quote image saved to Pictures/ANGELRYN/$fileName"
                }.onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Could not save quote image."
                }
        }
    }

    fun runAiAssistant(taskKind: AiTaskKind, inputText: String, targetLanguage: String = "Tagalog") {
        if (taskKind != AiTaskKind.WRITING_PROMPT && inputText.isBlank()) {
            _aiState.value = AiUiState.Error("Please enter a poem, draft, or word first.")
            return
        }
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                var finalOutput = ""
                aiRepo.streamAssistance(taskKind, inputText, targetLanguage).collect { partial ->
                    finalOutput = partial
                    _aiState.value = AiUiState.Streaming(partial, taskKind)
                }
                if (finalOutput.isNotBlank()) {
                    _aiState.value = AiUiState.Success(finalOutput, taskKind)
                } else {
                    _aiState.value = AiUiState.Error("The AI assistant returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI assistant timed out", e)
                _aiState.value = AiUiState.Error(
                    "The AI muse took too long to respond. Please check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "AI assistance failed.")
            }
        }
    }

    fun resetAiState() {
        aiJob?.cancel()
        aiJob = null
        _aiState.value = AiUiState.Idle
    }

    // --- ADMIN ACTIONS ---
    fun adminToggleFeaturedPost(post: Post) = viewModelScope.launch {
        litRepo.adminTogglePostFeatured(post)
            .onSuccess { _actionBanner.value = if (post.featured) "Post unfeatured." else "Post featured!" }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Admin action failed." }
    }

    fun adminToggleHidePost(post: Post) = viewModelScope.launch {
        val next = if (post.visibility == "HIDDEN") "PUBLIC" else "HIDDEN"
        litRepo.adminSetPostVisibility(post.id, next)
            .onSuccess { _actionBanner.value = "Post visibility set to $next." }
    }

    fun adminToggleFeaturedBook(book: Book) = viewModelScope.launch {
        litRepo.adminToggleBookFeatured(book)
            .onSuccess { _actionBanner.value = if (book.featured) "Book unfeatured." else "Book featured!" }
    }

    fun adminToggleUserSuspended(user: UserProfile) = viewModelScope.launch {
        litRepo.adminToggleUserSuspended(user)
            .onSuccess { _actionBanner.value = if (user.suspended) "${user.displayName} reinstated." else "${user.displayName} suspended." }
    }

    fun adminResolveReport(reportId: String, status: String) = viewModelScope.launch {
        litRepo.adminUpdateReportStatus(reportId, status)
            .onSuccess { _actionBanner.value = "Report marked $status." }
    }

    fun adminAddCategory(name: String) = viewModelScope.launch {
        litRepo.adminCreateCategory(name)
            .onSuccess { _actionBanner.value = "Category \"$name\" added." }
    }

    fun adminPublishAnnouncement(title: String, body: String) = viewModelScope.launch {
        litRepo.adminPublishAnnouncement(title, body)
            .onSuccess { _actionBanner.value = "Announcement published!" }
    }

    fun adminCloseChallenge(challengeId: String) = viewModelScope.launch {
        litRepo.adminCloseChallenge(challengeId)
            .onSuccess { _actionBanner.value = "Challenge closed." }
    }

    fun saveDeveloperProfile(
        profile: DeveloperProfile,
        birthdayPrivate: String,
        privateNotes: String
    ) = viewModelScope.launch {
        litRepo.saveDeveloperProfile(profile, birthdayPrivate, privateNotes)
            .onSuccess { _actionBanner.value = "Developer Profile updated." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to save Developer Profile." }
    }

    // --- LIVE POETRY STAGE & 1v1 PK BATTLE ---
    fun createLiveRoom(
        title: String,
        category: String,
        roomType: LiveRoomType,
        initialVerse: String,
        roundDurationSec: Long,
        onCreated: (String) -> Unit
    ) {
        val host = activeUserOrFallback()
        viewModelScope.launch {
            liveRepo.createLiveRoom(host, title, category, roomType, initialVerse, roundDurationSec)
                .onSuccess { roomId ->
                    _selectedLiveRoomId.value = roomId
                    _actionBanner.value = if (roomType == LiveRoomType.PK_BATTLE) {
                        "1v1 Poetry PK Stage opened! Invite a poet or wait for a challenger."
                    } else {
                        "You are LIVE on ANGELRYN!"
                    }
                    onCreated(roomId)
                }
                .onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Could not start live room."
                }
        }
    }

    fun joinLiveBattle(room: LiveRoom, openingVerse: String) {
        val challenger = activeUserOrFallback()
        viewModelScope.launch {
            liveRepo.joinBattleAsOpponent(room, challenger, openingVerse)
                .onSuccess { _actionBanner.value = "Joined PK Battle! Recite your verse live!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not join PK Battle." }
        }
    }

    fun updateLiveVerse(room: LiveRoom, verse: String) {
        viewModelScope.launch {
            liveRepo.updateLiveVerse(room, verse)
                .onSuccess { _actionBanner.value = "Live verse updated on stage." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update live verse." }
        }
    }

    fun sendLiveGift(room: LiveRoom, targetSide: String, gift: LiveGiftType) {
        val sender = activeUserOrFallback()
        viewModelScope.launch {
            liveRepo.sendBoostOrGift(room, sender, targetSide, gift)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Cheer failed." }
        }
    }

    fun finalizeLiveBattle(room: LiveRoom) {
        viewModelScope.launch {
            liveRepo.finalizeBattleRound(room)
        }
    }

    fun startLiveRematch(room: LiveRoom) {
        val host = activeUserOrFallback()
        viewModelScope.launch {
            liveRepo.startRematch(room, host)
                .onSuccess { _actionBanner.value = "Rematch round started!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not start rematch." }
        }
    }

    fun endLiveRoom(room: LiveRoom) {
        viewModelScope.launch {
            liveRepo.endLiveRoom(room)
                .onSuccess { _actionBanner.value = "Live session ended." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not end live session." }
        }
    }

    fun sendLiveChatMessage(roomId: String, text: String) {
        val sender = activeUserOrFallback()
        viewModelScope.launch {
            liveRepo.sendLiveChat(roomId, sender, text)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send live chat." }
        }
    }

    fun adjustLiveViewerCount(room: LiveRoom, delta: Long) {
        viewModelScope.launch {
            liveRepo.adjustViewerCount(room, delta)
        }
    }

    private companion object {
        const val TAG = "AngelrynVM"
    }
}
