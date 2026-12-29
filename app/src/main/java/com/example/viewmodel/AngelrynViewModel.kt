package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiPoetryAssistantRepository
import com.example.data.CyberBlackBoxEntry
import com.example.data.CyberCommandLogEntry
import com.example.data.CyberDiagnosticReport
import com.example.data.CyberRiskLevel
import com.example.data.CyberSecurityEvent
import com.example.data.AccountRecoveryInquiry
import com.example.data.ImpostorGameMessage
import com.example.data.ImpostorGameRoom
import com.example.data.MerlitaImpostorRepository
import com.example.data.PanelStaffMember
import com.example.data.ProfilePyramidConfig
import com.example.data.ProfilePyramidLayout
import com.example.data.ProfilePyramidMessage
import com.example.data.ProfilePyramidRepository
import com.example.data.ProfilePyramidTheme
import com.example.data.PyramidQuizPlayer
import com.example.data.PyramidQuizQuestion
import com.example.data.PyramidQuizRepository
import com.example.data.PyramidQuizRoom
import com.example.data.QuizAnimal
import com.example.data.QuizGenerationFormat
import com.example.data.QuizSourceType
import com.example.data.buildConnectedFriendSummariesMap
import com.example.data.buildConnectedPyramidOwnerIds
import com.example.data.buildQuizFeedSummaryPost
import com.example.data.buildQuizGroupScoreShareMessage
import com.example.data.buildQuizInviteFeedPost
import com.example.data.extractQuizRoomIdFromInput
import com.example.data.formatQuizShareMessage
import com.example.data.friendlyAppErrorMessage
import com.example.data.ShadowCyberRepository
import com.example.data.StaffAndRecoveryRepository
import com.example.data.WilmaSearchAssistantRepository
import com.example.data.WilmaSearchUiState
import com.example.data.AiQuizGame
import com.example.data.AiTaskKind
import com.example.data.ANGEL_AI_DEFAULT_THREAD_ID
import com.example.data.AngelAiChatMeta
import com.example.data.AngelAiChatRepository
import com.example.data.AngelAiConfig
import com.example.data.AngelAiDailyStats
import com.example.data.AngelAiErrorLog
import com.example.data.AngelAiMessage
import com.example.data.AngelAiThread
import com.example.data.AngelAiUsage
import com.example.data.AnnouncementItem
import com.example.data.AnonymousMessage
import com.example.data.friendlyAngelAiErrorMessage
import com.example.data.sanitizeAiErrorForTelemetry
import com.example.data.Book
import com.example.data.BookReview
import com.example.data.Bookmark
import com.example.data.CategoryItem
import com.example.data.Challenge
import com.example.data.CollaborativePoem
import com.example.data.Comment
import com.example.data.Conversation
import com.example.data.DEFAULT_POETRY_CATEGORIES
import com.example.data.DeveloperPrivateDetails
import com.example.data.DeveloperProfile
import com.example.data.DirectMessage
import com.example.data.FriendRequest
import com.example.data.FriendStatus
import com.example.data.FriendsRepository
import com.example.data.Friendship
import com.example.data.GroupDailyQuestion
import com.example.data.GroupEvent
import com.example.data.GroupPoll
import com.example.data.GroupReadingItem
import com.example.data.AngelHelpVerificationResult
import com.example.data.AnonSafetyAudit
import com.example.data.HelpChatMessage
import com.example.data.HelpSupportRepository
import com.example.data.HelpTicket
import com.example.data.LiteratureRepository
import com.example.data.LiveBattleRepository
import com.example.data.LiveChatMessage
import com.example.data.LiveGiftType
import com.example.data.LiveRoom
import com.example.data.LiveRoomType
import com.example.data.MessengerRepository
import com.example.data.NglAndVerificationRepository
import com.example.data.NotificationItem
import com.example.data.NotificationType
import com.example.data.PaymentConfig
import com.example.data.PaymentMethodType
import com.example.data.PoemPermissionRequest
import com.example.data.PAYMENTS_LOCKED_MESSAGE
import com.example.data.PAYMENTS_TEMPORARILY_LOCKED
import com.example.data.Post
import com.example.data.PostReaction
import com.example.data.PostType
import com.example.data.PrivateAccount
import com.example.data.PyramidChatMessage
import com.example.data.PyramidCheerGift
import com.example.data.PyramidJoinRequest
import com.example.data.PyramidRepository
import com.example.data.PyramidRoom
import com.example.data.PyramidSeat
import com.example.data.ReactionType
import com.example.data.isGroup
import com.example.data.mentionsAngelAi
import com.example.data.ReadingProgress
import com.example.data.ReportItem
import com.example.data.SocialFeedRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerifiedBadgeTier
import com.example.data.VerificationFeatureType
import com.example.data.VerificationRequest
import com.example.data.ActiveCelebration
import com.example.data.CollabProject
import com.example.data.CreatorAnalyticsSummary
import com.example.data.LiteraryEvent
import com.example.data.NotificationCategory
import com.example.data.PersonalCollection
import com.example.data.SeasonalEvent
import com.example.data.SocialPlusRepository
import com.example.data.StoryItem
import com.example.data.StoryReply
import com.example.data.VoiceComment
import com.example.data.VoicePost
import com.example.data.WeeklyAward
import com.example.data.computeCreatorAnalytics
import com.example.data.isBirthdayToday
import com.example.data.isCurrentlyOnline
import com.example.data.isFounderAdminEmail
import com.example.data.isMemoryFromPastYear
import com.example.data.nowInManila
import com.example.data.resolveActiveSeasonalCelebration
import com.example.util.CelebrationNotifier
import com.example.util.MediaUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String, val taskKind: AiTaskKind) : AiUiState
    data class Success(val text: String, val taskKind: AiTaskKind) : AiUiState
    data class Error(val message: String) : AiUiState
}

sealed interface QuizUiState {
    data object Idle : QuizUiState
    data object Loading : QuizUiState
    data class Ready(val game: AiQuizGame) : QuizUiState
    data class Error(val message: String) : QuizUiState
}

sealed interface AngelHelpUiState {
    data object Idle : AngelHelpUiState
    data object Screening : AngelHelpUiState
    data class NeedsMoreInfo(val result: AngelHelpVerificationResult) : AngelHelpUiState
    data class Verified(val result: AngelHelpVerificationResult, val ticketId: String) : AngelHelpUiState
    data class Error(val message: String) : AngelHelpUiState
}

sealed interface FounderBriefingUiState {
    data object Idle : FounderBriefingUiState
    data object Loading : FounderBriefingUiState
    data class Success(val summary: String) : FounderBriefingUiState
    data class Error(val message: String) : FounderBriefingUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AngelrynViewModel(
    private val socialRepo: SocialFeedRepository,
    private val litRepo: LiteratureRepository,
    private val friendsRepo: FriendsRepository,
    private val liveRepo: LiveBattleRepository,
    private val nglRepo: NglAndVerificationRepository,
    private val messengerRepo: MessengerRepository,
    private val aiRepo: AiPoetryAssistantRepository,
    private val helpRepo: HelpSupportRepository,
    private val plusRepo: SocialPlusRepository,
    private val angelAiRepo: AngelAiChatRepository,
    private val pyramidRepo: PyramidRepository? = null,
    private val profilePyramidRepo: ProfilePyramidRepository? = null,
    private val shadowCyberRepo: ShadowCyberRepository? = null,
    private val merlitaImpostorRepo: MerlitaImpostorRepository? = null,
    private val staffRecoveryRepo: StaffAndRecoveryRepository? = null,
    private val wilmaSearchRepo: WilmaSearchAssistantRepository? = null,
    private val pyramidQuizRepo: PyramidQuizRepository? = null,
    private val notifPrefs: android.content.SharedPreferences? = null,
    val currentUserId: String,
    val currentUserEmail: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isAdmin: Boolean =
        isFounderAdminEmail(currentUserEmail) && isEmailVerified

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    private val _selectedPostId = MutableStateFlow<String?>(null)
    private val _selectedReactionPostId = MutableStateFlow<String?>(null)
    private val _selectedBookId = MutableStateFlow<String?>(null)
    private val _selectedConversationId = MutableStateFlow<String?>(null)
    private val _selectedWriterId = MutableStateFlow<String?>(null)
    private val _selectedLiveRoomId = MutableStateFlow<String?>(null)
    private val _selectedPyramidRoomId = MutableStateFlow<String?>(null)
    private val _angelAiGroupTypingConvId = MutableStateFlow<String?>(null)
    val angelAiGroupTypingConvId: StateFlow<String?> = _angelAiGroupTypingConvId.asStateFlow()
    private val _selectedHelpTicketId = MutableStateFlow<String?>(null)
    val selectedHelpTicketId: StateFlow<String?> = _selectedHelpTicketId.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()
    private var aiJob: Job? = null

    private val _quizState = MutableStateFlow<QuizUiState>(QuizUiState.Idle)
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()
    private var quizJob: Job? = null

    private val _angelHelpState = MutableStateFlow<AngelHelpUiState>(AngelHelpUiState.Idle)
    val angelHelpState: StateFlow<AngelHelpUiState> = _angelHelpState.asStateFlow()
    private var helpJob: Job? = null

    private val _founderBriefingState = MutableStateFlow<FounderBriefingUiState>(FounderBriefingUiState.Idle)
    val founderBriefingState: StateFlow<FounderBriefingUiState> = _founderBriefingState.asStateFlow()
    private var briefingJob: Job? = null

    private val _appearOnlinePreference = MutableStateFlow(true)
    val appearOnlinePreference: StateFlow<Boolean> = _appearOnlinePreference.asStateFlow()

    private val _feedRefreshSeed = MutableStateFlow(0)
    val feedRefreshSeed: StateFlow<Int> = _feedRefreshSeed.asStateFlow()

    private val _isRefreshingFeed = MutableStateFlow(false)
    val isRefreshingFeed: StateFlow<Boolean> = _isRefreshingFeed.asStateFlow()

    private val _isRefreshingFriends = MutableStateFlow(false)
    val isRefreshingFriends: StateFlow<Boolean> = _isRefreshingFriends.asStateFlow()

    private val _friendsSyncError = MutableStateFlow<String?>(null)
    val friendsSyncError: StateFlow<String?> = _friendsSyncError.asStateFlow()

    private val _serverPostsOverlay = MutableStateFlow<List<Post>?>(null)
    private val _serverWritersOverlay = MutableStateFlow<List<UserProfile>?>(null)
    private val _streamRetryTrigger = MutableStateFlow(0)

    private val _selectedStoryId = MutableStateFlow<String?>(null)
    private val _selectedVoiceId = MutableStateFlow<String?>(null)
    private val _translationState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val translationState: StateFlow<AiUiState> = _translationState.asStateFlow()
    private var translationJob: Job? = null
    private val viewedProfilesThisSession = mutableSetOf<String>()
    private val viewedPostsThisSession = mutableSetOf<String>()

    private val _disabledNotifCategories = MutableStateFlow<Set<String>>(emptySet())
    val disabledNotifCategories: StateFlow<Set<String>> = _disabledNotifCategories.asStateFlow()

    private val _seenFriendRequestIds = MutableStateFlow<Set<String>>(emptySet())
    private val seenFriendReqsPrefKey: String
        get() = "seen_friend_requests_${currentUserId.ifBlank { "guest" }}"

    init {
        viewModelScope.launch {
            yield()
            val savedDisabled = withContext(Dispatchers.IO) {
                runCatching {
                    notifPrefs?.getStringSet("disabled_notif_categories", emptySet())?.toSet()
                }.getOrNull() ?: emptySet()
            }
            if (savedDisabled.isNotEmpty()) {
                _disabledNotifCategories.value = savedDisabled
            }
            val savedSeenReqs = withContext(Dispatchers.IO) {
                runCatching {
                    notifPrefs?.getStringSet(seenFriendReqsPrefKey, emptySet())?.toSet()
                }.getOrNull() ?: emptySet()
            }
            if (savedSeenReqs.isNotEmpty()) {
                _seenFriendRequestIds.value = savedSeenReqs
            }
            val profileErr = withContext(Dispatchers.IO) {
                var errMsg: String? = null
                Firebase.auth.currentUser?.let { fbUser ->
                    socialRepo.ensureUserProfile(fbUser).onFailure { err ->
                        errMsg = friendlyAppErrorMessage(err, "Profile sync issue. Please retry.")
                    }
                }
                litRepo.bootstrapOfficialChallengesIfEmpty()
                errMsg
            }
            if (profileErr != null) {
                _actionBanner.value = profileErr
            }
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
                emit(UiState.Error(friendlyAppErrorMessage(root, "Failed to load $label")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun <T> retryableUiState(label: String, provider: () -> Flow<T>): StateFlow<UiState<T>> =
        _streamRetryTrigger
            .flatMapLatest {
                provider()
                    .map<T, UiState<T>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing $label", root)
                        emit(UiState.Error(friendlyAppErrorMessage(root, "Failed to load $label")))
                    }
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
        retryableUiState("profile") { socialRepo.observeUserProfile(currentUserId) }

    val privateAccount: StateFlow<PrivateAccount?> =
        socialRepo.observePrivateAccount(currentUserId).toSafeState(null, "privateAccount")

    val postsState: StateFlow<UiState<List<Post>>> =
        retryableUiState("feed") {
            combine(
                socialRepo.observePublicPosts().onEach { _serverPostsOverlay.value = null },
                socialRepo.observeFriendsOnlyPosts().catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "Non-fatal error observing friends-only posts", e)
                    emit(emptyList())
                },
                _serverPostsOverlay
            ) { publicPosts, friendsPosts, serverOverlay ->
                val base = serverOverlay ?: publicPosts
                (base + friendsPosts)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
        }

    val myPosts: StateFlow<List<Post>> =
        socialRepo.observeUserPosts(currentUserId).toSafeState(emptyList(), "myPosts")

    val writersState: StateFlow<UiState<List<UserProfile>>> =
        retryableUiState("writers") {
            combine(
                socialRepo.observePublicWriters().onEach { _serverWritersOverlay.value = null },
                _serverWritersOverlay
            ) { liveWriters, serverOverlay ->
                serverOverlay ?: liveWriters
            }
        }

    val booksState: StateFlow<UiState<List<Book>>> =
        retryableUiState("books") { litRepo.observePublicBooks() }

    val myBooks: StateFlow<List<Book>> =
        litRepo.observeUserBooks(currentUserId).toSafeState(emptyList(), "myBooks")

    val challengesState: StateFlow<UiState<List<Challenge>>> =
        retryableUiState("challenges") { litRepo.observeChallenges() }

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        retryableUiState("notifications") { litRepo.observeNotifications() }

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        retryableUiState("conversations") { messengerRepo.observeConversations() }

    val featuredGroups: StateFlow<List<Conversation>> =
        messengerRepo.observeFeaturedGroups().toSafeState(emptyList(), "featuredGroups")

    val likedPostsMap: StateFlow<Map<String, String>> =
        socialRepo.observeLikedPostIds().toSafeState(emptyMap(), "likes")

    val bookmarksList: StateFlow<List<Bookmark>> =
        socialRepo.observeBookmarks().toSafeState(emptyList(), "bookmarks")

    val followingIds: StateFlow<Set<String>> =
        socialRepo.observeFollowingIds().toSafeState(emptySet(), "following")

    val followerIds: StateFlow<Set<String>> =
        socialRepo.observeFollowerIds().toSafeState(emptySet(), "followers")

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

    val adminAllGroups: StateFlow<List<Conversation>> =
        if (isAdmin) messengerRepo.observeAllGroupsForAdmin(true).toSafeState(emptyList(), "adminGroups")
        else MutableStateFlow(emptyList())

    val adminAnonymousMessages: StateFlow<List<AnonymousMessage>> =
        if (isAdmin) nglRepo.observeAllAnonymousMessagesForAdmin(true).toSafeState(emptyList(), "adminAnonMsgs")
        else MutableStateFlow(emptyList())

    val adminAnonSafetyMap: StateFlow<Map<String, AnonSafetyAudit>> =
        if (isAdmin) nglRepo.observeAdminSafetyAuditMap(true).toSafeState(emptyMap(), "adminSafetyAudit")
        else MutableStateFlow(emptyMap())

    val myHelpTickets: StateFlow<List<HelpTicket>> =
        helpRepo.observeMyHelpTickets().toSafeState(emptyList(), "myHelpTickets")

    val adminHelpTickets: StateFlow<List<HelpTicket>> =
        if (isAdmin) helpRepo.observeAllHelpTicketsForAdmin(true).toSafeState(emptyList(), "adminHelpTickets")
        else MutableStateFlow(emptyList())

    val selectedHelpMessages: StateFlow<List<HelpChatMessage>> =
        _selectedHelpTicketId.flatMapLatest { ticketId ->
            if (ticketId.isNullOrBlank()) flowOf(emptyList())
            else helpRepo.observeHelpMessages(ticketId, isAdmin)
        }.toSafeState(emptyList(), "helpMessages")

    val developerProfile: StateFlow<DeveloperProfile> =
        litRepo.observeDeveloperProfile()
            .map { it ?: DeveloperProfile() }
            .toSafeState(DeveloperProfile(), "developerProfile")

    val developerPrivateDetails: StateFlow<DeveloperPrivateDetails?> =
        litRepo.observeDeveloperPrivateDetails(isAdmin)
            .toSafeState(null, "developerPrivate")

    val anonymousMessagesState: StateFlow<UiState<List<AnonymousMessage>>> =
        retryableUiState("anonymousMessages") { nglRepo.observeAnonymousMessages() }

    val paymentConfig: StateFlow<PaymentConfig> =
        nglRepo.observePaymentConfig().toSafeState(PaymentConfig(), "paymentConfig")

    val myVerificationRequests: StateFlow<List<VerificationRequest>> =
        nglRepo.observeMyVerificationRequests().toSafeState(emptyList(), "myVerifications")

    val adminVerificationRequests: StateFlow<List<VerificationRequest>> =
        nglRepo.observeAllVerificationRequests(isAdmin).toSafeState(emptyList(), "adminVerifications")

    val selectedPostComments: StateFlow<List<Comment>> =
        _selectedPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else socialRepo.observeComments(postId)
        }.toSafeState(emptyList(), "comments")

    val selectedPostReactions: StateFlow<List<PostReaction>> =
        _selectedReactionPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else socialRepo.observePostReactions(postId)
        }.toSafeState(emptyList(), "postReactions")

    val selectedBookChapters = _selectedBookId.flatMapLatest { bookId ->
        if (bookId.isNullOrBlank()) flowOf(emptyList())
        else litRepo.observeBookChapters(bookId)
    }.toSafeState(emptyList(), "chapters")

    val selectedBookReviews: StateFlow<List<BookReview>> =
        _selectedBookId.flatMapLatest { bookId ->
            if (bookId.isNullOrBlank()) flowOf(emptyList())
            else litRepo.observeBookReviews(bookId)
        }.toSafeState(emptyList(), "reviews")

    private val verifiedSelectedConv: Flow<Conversation?> =
        combine(_selectedConversationId, conversationsState) { convId, state ->
            val id = convId?.takeIf { it.isNotBlank() } ?: return@combine null
            val list = (state as? UiState.Success)?.data ?: return@combine null
            val conv = list.firstOrNull { it.id == id } ?: return@combine null
            if (isAdmin || currentUserId in conv.participantIds) conv else null
        }.distinctUntilChanged()

    val selectedMessages: StateFlow<List<DirectMessage>> =
        verifiedSelectedConv
            .map { it?.id }
            .distinctUntilChanged()
            .flatMapLatest { convId ->
                if (convId.isNullOrBlank()) flowOf(emptyList())
                else messengerRepo.observeMessages(convId)
            }.toSafeState(emptyList(), "messages")

    private val verifiedSelectedGroupConvId: Flow<String?> =
        verifiedSelectedConv
            .map { conv -> conv?.takeIf { it.isGroup() }?.id }
            .distinctUntilChanged()

    val selectedGroupPolls: StateFlow<List<GroupPoll>> =
        verifiedSelectedGroupConvId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else messengerRepo.observeGroupPolls(convId)
        }.toSafeState(emptyList(), "groupPolls")

    val selectedCollabPoems: StateFlow<List<CollaborativePoem>> =
        verifiedSelectedGroupConvId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else messengerRepo.observeCollaborativePoems(convId)
        }.toSafeState(emptyList(), "collabPoems")

    val selectedDailyQuestions: StateFlow<List<GroupDailyQuestion>> =
        verifiedSelectedGroupConvId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else messengerRepo.observeDailyQuestions(convId)
        }.toSafeState(emptyList(), "dailyQuestions")

    val selectedReadingRoomItems: StateFlow<List<GroupReadingItem>> =
        verifiedSelectedGroupConvId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else messengerRepo.observeReadingRoom(convId)
        }.toSafeState(emptyList(), "readingRoom")

    val selectedGroupEvents: StateFlow<List<GroupEvent>> =
        verifiedSelectedGroupConvId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else messengerRepo.observeGroupEvents(convId)
        }.toSafeState(emptyList(), "groupEvents")

    val selectedPoemRequests: StateFlow<List<PoemPermissionRequest>> =
        verifiedSelectedGroupConvId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else messengerRepo.observePoemPermissionRequests(convId)
        }.toSafeState(emptyList(), "poemRequests")

    val selectedWriterPosts: StateFlow<List<Post>> =
        _selectedWriterId.flatMapLatest { writerId ->
            if (writerId.isNullOrBlank()) flowOf(emptyList())
            else socialRepo.observeUserPosts(writerId)
        }.toSafeState(emptyList(), "writerPosts")

    val liveRoomsState: StateFlow<UiState<List<LiveRoom>>> =
        retryableUiState("liveRooms") { liveRepo.observeLiveRooms() }

    val selectedLiveRoomMessages: StateFlow<List<LiveChatMessage>> =
        _selectedLiveRoomId.flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(emptyList())
            else liveRepo.observeRoomMessages(roomId)
        }.toSafeState(emptyList(), "liveMessages")

    val pyramidRoomsState: StateFlow<UiState<List<PyramidRoom>>> =
        retryableUiState("pyramidRooms") {
            pyramidRepo?.observePyramidRooms() ?: flowOf(emptyList())
        }

    val selectedPyramidSeats: StateFlow<List<PyramidSeat>> =
        _selectedPyramidRoomId.flatMapLatest { roomId ->
            if (roomId.isNullOrBlank() || pyramidRepo == null) flowOf(emptyList())
            else pyramidRepo.observePyramidSeats(roomId)
        }.toSafeState(emptyList(), "pyramidSeats")

    val selectedPyramidMessages: StateFlow<List<PyramidChatMessage>> =
        _selectedPyramidRoomId.flatMapLatest { roomId ->
            if (roomId.isNullOrBlank() || pyramidRepo == null) flowOf(emptyList())
            else pyramidRepo.observePyramidMessages(roomId)
        }.toSafeState(emptyList(), "pyramidMessages")

    val selectedPyramidJoinRequests: StateFlow<List<PyramidJoinRequest>> =
        _selectedPyramidRoomId.flatMapLatest { roomId ->
            if (roomId.isNullOrBlank() || pyramidRepo == null) flowOf(emptyList())
            else pyramidRepo.observeJoinRequests(roomId)
        }.toSafeState(emptyList(), "pyramidJoinRequests")

    val unreadNotificationCount: StateFlow<Int> =
        notificationsState.map { state ->
            when (state) {
                is UiState.Success -> state.data.count { !it.readStatus }
                else -> 0
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val unreadNormalNotificationCount: StateFlow<Int> =
        notificationsState.map { state ->
            when (state) {
                is UiState.Success -> state.data.count {
                    !it.readStatus && it.type != NotificationType.HELP_SUPPORT.name
                }
                else -> 0
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val unreadHelpNotificationCount: StateFlow<Int> =
        notificationsState.map { state ->
            when (state) {
                is UiState.Success -> state.data.count {
                    !it.readStatus && it.type == NotificationType.HELP_SUPPORT.name
                }
                else -> 0
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val unreadMessagesCount: StateFlow<Int> =
        conversationsState.map { state ->
            when (state) {
                is UiState.Success -> state.data.count { currentUserId in it.unreadBy }
                else -> 0
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val friendships: StateFlow<List<Friendship>> =
        _streamRetryTrigger.flatMapLatest {
            friendsRepo.observeFriendships()
                .onEach { _friendsSyncError.value = null }
                .catch { e ->
                    if (e is CancellationException) throw e
                    _friendsSyncError.value = friendlyAppErrorMessage(e, "Could not sync friends list.")
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val incomingFriendRequests: StateFlow<List<FriendRequest>> =
        _streamRetryTrigger.flatMapLatest {
            friendsRepo.observeIncomingFriendRequests()
                .catch { e ->
                    if (e is CancellationException) throw e
                    _friendsSyncError.value = friendlyAppErrorMessage(e, "Could not sync friend requests.")
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sentFriendRequests: StateFlow<List<FriendRequest>> =
        _streamRetryTrigger.flatMapLatest {
            friendsRepo.observeSentFriendRequests()
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val friendIds: StateFlow<Set<String>> =
        friendships.map { list ->
            list.mapNotNull { fr -> fr.userIds.firstOrNull { it != currentUserId } }.toSet()
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val pendingFriendRequestCount: StateFlow<Int> =
        combine(incomingFriendRequests, _seenFriendRequestIds) { reqs, seen ->
            val currentIds = reqs.map { it.id }.filter { it.isNotBlank() }.toSet()
            currentIds.count { it !in seen }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    fun markIncomingRequestsSeen() {
        val currentIds = incomingFriendRequests.value.map { it.id }.filter { it.isNotBlank() }.toSet()
        if (currentIds.isEmpty()) return
        val merged = (_seenFriendRequestIds.value + currentIds)
        if (merged == _seenFriendRequestIds.value) return
        _seenFriendRequestIds.value = merged
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                notifPrefs?.edit()?.putStringSet(seenFriendReqsPrefKey, merged)?.apply()
            }
        }
    }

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
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val leaderboardWriters: StateFlow<List<UserProfile>> =
        combine(writersState, currentUserProfile) { writersUi, meUi ->
            val list = (writersUi as? UiState.Success)?.data ?: emptyList()
            val me = (meUi as? UiState.Success)?.data
            val combined = if (me != null && list.none { it.userId == me.userId }) list + me else list
            combined.sortedByDescending { it.points }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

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
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _seasonalAnimationsEnabled = MutableStateFlow(true)
    val seasonalAnimationsEnabled: StateFlow<Boolean> = _seasonalAnimationsEnabled.asStateFlow()

    private val _celebrationAlertsEnabled = MutableStateFlow(true)
    val celebrationAlertsEnabled: StateFlow<Boolean> = _celebrationAlertsEnabled.asStateFlow()

    private val _dismissedCelebrationKey = MutableStateFlow<String?>(null)
    val dismissedCelebrationKey: StateFlow<String?> = _dismissedCelebrationKey.asStateFlow()

    private val _wishedBirthdayIds = MutableStateFlow<Set<String>>(emptySet())
    val wishedBirthdayIds: StateFlow<Set<String>> = _wishedBirthdayIds.asStateFlow()

    val seasonalEvents: StateFlow<List<SeasonalEvent>> =
        socialRepo.observeSeasonalEvents().toSafeState(emptyList(), "seasonalEvents")

    val activeCelebration: StateFlow<ActiveCelebration?> =
        combine(seasonalEvents, currentUserProfile) { events, meUi ->
            val me = (meUi as? UiState.Success)?.data
            resolveActiveSeasonalCelebration(
                nowMillis = System.currentTimeMillis(),
                founderEvents = events,
                currentUser = me
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val todayBirthdayWriters: StateFlow<List<UserProfile>> =
        combine(writersState, friendIds, followingIds) { writersUi, friends, following ->
            val writers = (writersUi as? UiState.Success)?.data.orEmpty()
            val now = System.currentTimeMillis()
            writers.filter { w ->
                w.userId != currentUserId &&
                    w.birthdayVisible &&
                    w.birthdayShowInFeed &&
                    w.isBirthdayToday(now) &&
                    (w.userId in friends || w.userId in following)
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun dismissCelebrationBanner(key: String) {
        _dismissedCelebrationKey.value = key
    }

    fun syncCelebrationPrefs(context: Context) {
        val appCtx = context.applicationContext
        _seasonalAnimationsEnabled.value = CelebrationNotifier.areAnimationsEnabled(appCtx)
        _celebrationAlertsEnabled.value = CelebrationNotifier.areAlertsEnabled(appCtx)
    }

    fun setSeasonalAnimationsEnabled(context: Context, enabled: Boolean) {
        CelebrationNotifier.setAnimationsEnabled(context.applicationContext, enabled)
        _seasonalAnimationsEnabled.value = enabled
        _actionBanner.value = if (enabled) "Seasonal animations enabled." else "Seasonal animations paused."
    }

    fun setCelebrationAlertsEnabled(context: Context, enabled: Boolean) {
        CelebrationNotifier.setAlertsEnabled(context.applicationContext, enabled)
        _celebrationAlertsEnabled.value = enabled
        _actionBanner.value = if (enabled) "Birthday & holiday alerts enabled." else "Birthday & holiday alerts muted."
    }

    fun runCelebrationCheckOnce(context: Context) {
        val appCtx = context.applicationContext
        val me = (currentUserProfile.value as? UiState.Success)?.data ?: return
        val celebSnapshot = activeCelebration.value
        val friendIdsSnapshot = friendIds.value
        viewModelScope.launch {
            val (animEnabled, alertsEnabled) = withContext(Dispatchers.IO) {
                CelebrationNotifier.areAnimationsEnabled(appCtx) to CelebrationNotifier.areAlertsEnabled(appCtx)
            }
            _seasonalAnimationsEnabled.value = animEnabled
            _celebrationAlertsEnabled.value = alertsEnabled

            val today = nowInManila()
            // 1. User's actual birthday notification (Firestore + local Android notification, strictly deduped)
            if (me.isBirthdayToday()) {
                val prefs = withContext(Dispatchers.IO) {
                    appCtx.getSharedPreferences("angelryn_birthday_dedup", Context.MODE_PRIVATE)
                }
                val followerIds = if (me.birthdayNotifyFriends && me.birthdayVisible) {
                    socialRepo.getMyFollowerIds()
                } else emptySet()
                val recipients = friendIdsSnapshot + followerIds
                socialRepo.ensureBirthdayNotifications(
                    me = me,
                    recipientIds = recipients,
                    year = today.year,
                    isAlreadyAlerted = { key -> prefs.getBoolean(key, false) },
                    markAlerted = { key -> prefs.edit().putBoolean(key, true).apply() }
                )
                withContext(Dispatchers.IO) {
                    CelebrationNotifier.notifyOnce(
                        context = appCtx,
                        dedupKey = "local_bday_${me.userId}_${today.dateKey}",
                        title = "Happy Birthday, ${me.displayName.ifBlank { "Poet" }}! 🎂",
                        message = "ANGELRYN wishes you love, light, and unforgettable verses today.",
                        notificationId = 9101
                    )
                }
            } else {
                // 2. Active Philippine holiday or Founder celebration local alert (max once per day)
                if (celebSnapshot != null && !celebSnapshot.isBirthday && celebSnapshot.showBanner) {
                    withContext(Dispatchers.IO) {
                        CelebrationNotifier.notifyOnce(
                            context = appCtx,
                            dedupKey = "local_hol_${celebSnapshot.key}",
                            title = "${celebSnapshot.themeKey.emoji} ${celebSnapshot.title}",
                            message = celebSnapshot.message,
                            notificationId = 9102
                        )
                    }
                }
            }
        }
    }

    fun updateBirthdaySettings(
        birthMonth: Int,
        birthDay: Int,
        birthYear: Int,
        birthdayVisible: Boolean,
        birthdayNotifyFriends: Boolean,
        birthdayShowInFeed: Boolean,
        showBirthYear: Boolean
    ) {
        viewModelScope.launch {
            socialRepo.updateBirthdaySettings(
                birthMonth = birthMonth,
                birthDay = birthDay,
                birthYear = birthYear,
                birthdayVisible = birthdayVisible,
                birthdayNotifyFriends = birthdayNotifyFriends,
                birthdayShowInFeed = birthdayShowInFeed,
                showBirthYear = showBirthYear
            ).onSuccess {
                _actionBanner.value = if (birthMonth == 0) {
                    "Birthday removed from your profile."
                } else if (showBirthYear) {
                    "Birthday & privacy preferences saved."
                } else {
                    "Birthday saved! Your birth year stays private."
                }
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not save birthday settings."
            }
        }
    }

    fun sendBirthdayWish(recipient: UserProfile, customMessage: String = "") {
        val me = activeUserOrFallback()
        val year = nowInManila().year
        viewModelScope.launch {
            socialRepo.sendBirthdayWish(me, recipient, customMessage, year)
                .onSuccess {
                    _wishedBirthdayIds.value = _wishedBirthdayIds.value + recipient.userId
                    _actionBanner.value = "Birthday greeting sent to ${recipient.displayName}! 🎂"
                }
                .onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Could not send birthday greeting."
                }
        }
    }

    fun saveSeasonalEvent(event: SeasonalEvent) {
        viewModelScope.launch {
            socialRepo.saveSeasonalEvent(event)
                .onSuccess {
                    _actionBanner.value = if (event.id.isBlank()) {
                        "Celebration \"${event.title}\" scheduled!"
                    } else {
                        "Updated \"${event.title}\"."
                    }
                }
                .onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Could not save celebration."
                }
        }
    }

    fun deleteSeasonalEvent(eventId: String) {
        viewModelScope.launch {
            socialRepo.deleteSeasonalEvent(eventId)
                .onSuccess {
                    _actionBanner.value = "Calendar event deleted."
                }
                .onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Could not delete calendar event."
                }
        }
    }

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

    fun selectPostForReactions(postId: String?) {
        _selectedReactionPostId.value = postId
    }

    fun retryAllStreams() {
        _friendsSyncError.value = null
        _streamRetryTrigger.value = _streamRetryTrigger.value + 1
    }

    fun refreshFeed() {
        if (_isRefreshingFeed.value) return
        viewModelScope.launch {
            _isRefreshingFeed.value = true
            try {
                if (postsState.value is UiState.Error || writersState.value is UiState.Error || _friendsSyncError.value != null) {
                    retryAllStreams()
                }
                val (publicRes, friendsRes, writersRes) = coroutineScope {
                    val pub = async { socialRepo.refreshPublicPosts() }
                    val fr = async { socialRepo.refreshFriendsOnlyPosts() }
                    val wr = async { socialRepo.refreshPublicWriters() }
                    Triple(pub.await(), fr.await(), wr.await())
                }
                val freshPublic = publicRes.getOrNull()
                val freshFriends = friendsRes.getOrNull()
                if (freshPublic != null || freshFriends != null) {
                    val combined = ((freshPublic ?: emptyList()) + (freshFriends ?: emptyList()))
                        .distinctBy { it.id }
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    if (combined.isNotEmpty()) {
                        _serverPostsOverlay.value = combined
                    }
                } else {
                    publicRes.exceptionOrNull()?.let { err ->
                        _actionBanner.value = friendlyAppErrorMessage(err, "Unable to refresh newsfeed. Check your connection.")
                    }
                }
                writersRes.getOrNull()?.takeIf { it.isNotEmpty() }?.let {
                    _serverWritersOverlay.value = it
                }
                _feedRefreshSeed.value = _feedRefreshSeed.value + 1
            } finally {
                kotlinx.coroutines.delay(250L)
                _isRefreshingFeed.value = false
            }
        }
    }

    fun refreshFriends() {
        if (_isRefreshingFriends.value) return
        viewModelScope.launch {
            _isRefreshingFriends.value = true
            try {
                retryAllStreams()
                socialRepo.refreshPublicWriters()
                    .onSuccess { list ->
                        if (list.isNotEmpty()) _serverWritersOverlay.value = list
                    }
                    .onFailure { err ->
                        _friendsSyncError.value = friendlyAppErrorMessage(err, "Could not refresh writers.")
                    }
            } finally {
                kotlinx.coroutines.delay(250L)
                _isRefreshingFriends.value = false
            }
        }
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

    fun selectPyramidRoom(roomId: String?) {
        _selectedPyramidRoomId.value = roomId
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
        nickname: String,
        gender: String,
        location: String,
        bio: String,
        favoriteCategory: String,
        avatarKey: String,
        avatarData: String?,
        coverTheme: String,
        coverData: String?,
        publicAccount: Boolean
    ) {
        viewModelScope.launch {
            socialRepo.updateProfile(
                username = username,
                displayName = displayName,
                nickname = nickname,
                gender = gender,
                location = location,
                bio = bio,
                favoriteCategory = favoriteCategory,
                avatarKey = avatarKey,
                avatarData = avatarData,
                coverTheme = coverTheme,
                coverData = coverData,
                publicAccount = publicAccount
            ).onSuccess {
                _actionBanner.value = "Profile updated."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to update profile."
            }
        }
    }

    fun updateProfileDetails(
        username: String,
        displayName: String,
        nickname: String,
        gender: String,
        location: String,
        bio: String,
        favoriteCategory: String,
        publicAccount: Boolean
    ) {
        viewModelScope.launch {
            socialRepo.updateProfileDetails(
                username = username,
                displayName = displayName,
                nickname = nickname,
                gender = gender,
                location = location,
                bio = bio,
                favoriteCategory = favoriteCategory,
                publicAccount = publicAccount
            ).onSuccess {
                _actionBanner.value = "Profile details updated in Settings."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to update details."
            }
        }
    }

    fun updateAvatarOnly(
        avatarKey: String,
        avatarData: String?,
        postVisibility: String = "PUBLIC",
        caption: String = ""
    ) {
        val me = activeUserOrFallback()
        val currentFriendIds = friendIds.value.toList()
        viewModelScope.launch {
            socialRepo.updateAvatarOnly(
                author = me,
                avatarKey = avatarKey,
                avatarData = avatarData,
                postVisibility = postVisibility,
                caption = caption,
                friendIds = currentFriendIds
            ).onSuccess {
                val hasPhoto = !avatarData.isNullOrBlank()
                _actionBanner.value = if (!hasPhoto) {
                    "Profile avatar updated everywhere!"
                } else {
                    when (postVisibility.uppercase()) {
                        "PUBLIC" -> "Profile picture updated & posted publicly!"
                        "FOLLOWERS" -> "Profile picture updated & shared with friends only!"
                        "PRIVATE" -> "Profile picture updated & saved privately on your profile!"
                        else -> "Profile picture updated everywhere!"
                    }
                }
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to update profile picture."
            }
        }
    }

    fun updateCoverOnly(
        coverTheme: String,
        coverData: String?,
        sharePublicPost: Boolean,
        caption: String = ""
    ) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            socialRepo.updateCoverOnly(
                author = me,
                coverTheme = coverTheme,
                coverData = coverData,
                sharePublicPost = sharePublicPost,
                caption = caption
            ).onSuccess {
                _actionBanner.value = if (sharePublicPost && !coverData.isNullOrBlank()) {
                    "Cover photo updated & shared publicly!"
                } else {
                    "Cover photo updated."
                }
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to update cover photo."
            }
        }
    }

    private var isPublishingPost = false
    private val inFlightReactionPostIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private var isPublishingStory = false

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
        aiAssisted: Boolean = false,
        visibility: String = "PUBLIC",
        onResult: (Result<String>) -> Unit = {}
    ) {
        if (isPublishingPost) {
            onResult(Result.failure(IllegalStateException("Already publishing your post. Please wait a moment.")))
            return
        }
        val author = activeUserOrFallback()
        if (author.suspended || author.restricted) {
            val msg = "Your account is currently restricted from publishing."
            _actionBanner.value = msg
            onResult(Result.failure(IllegalStateException(msg)))
            return
        }
        val normalizedMediaType = when (mediaType) {
            "IMAGE", "VIDEO", "NONE" -> mediaType
            else -> if (!mediaUri.isNullOrBlank()) "VIDEO" else if (!mediaData.isNullOrBlank()) "IMAGE" else "NONE"
        }
        isPublishingPost = true
        viewModelScope.launch {
            try {
                val res = socialRepo.createPost(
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
                    aiAssisted = aiAssisted,
                    visibility = visibility,
                    closeFriendAllowedIds = if (visibility.uppercase() == "FOLLOWERS") {
                        friendIds.value.toList()
                    } else emptyList()
                )
                res.onSuccess {
                    _actionBanner.value = when (visibility.uppercase()) {
                        "PRIVATE" -> "${postType.label} saved privately to your profile."
                        "FOLLOWERS" -> "${postType.label} shared with your followers!"
                        else -> "${postType.label} published to ANGELRYN!"
                    }
                }.onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Failed to publish post."
                }
                onResult(res)
            } finally {
                isPublishingPost = false
            }
        }
    }

    fun toggleReaction(post: Post, reactionType: ReactionType) {
        if (!inFlightReactionPostIds.add(post.id)) return
        val existing = likedPostsMap.value[post.id]
        val me = activeUserOrFallback()
        viewModelScope.launch {
            try {
                socialRepo.toggleReaction(post, me, reactionType, existing)
                    .onFailure { _actionBanner.value = it.localizedMessage ?: "Reaction failed." }
            } finally {
                inFlightReactionPostIds.remove(post.id)
            }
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

    fun addComment(
        post: Post,
        body: String,
        parentCommentId: String? = null,
        replyToAuthorId: String? = null
    ) {
        val me = activeUserOrFallback()
        if (me.suspended || me.restricted) {
            _actionBanner.value = "Your account is currently restricted from commenting."
            return
        }
        viewModelScope.launch {
            socialRepo.addComment(post, me, body, parentCommentId, replyToAuthorId)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Comment failed." }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            socialRepo.deleteComment(postId, commentId)
                .onSuccess { _actionBanner.value = "Comment deleted." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete comment." }
        }
    }

    fun sharePost(postId: String) {
        viewModelScope.launch {
            socialRepo.incrementShareCount(postId)
        }
    }

    fun repostPost(originalPost: Post, commentary: String = "", visibility: String = "PUBLIC") {
        val me = activeUserOrFallback()
        if (me.suspended || me.restricted) {
            _actionBanner.value = "Your account is currently restricted from reposting."
            return
        }
        viewModelScope.launch {
            socialRepo.repostPost(me, originalPost, commentary, visibility).onSuccess {
                _actionBanner.value = if (visibility == "PRIVATE") {
                    "Repost saved privately to your profile."
                } else {
                    "Reposted to public feed!"
                }
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Repost failed."
            }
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

    fun updatePostVisibility(postId: String, visibility: String) {
        val currentFriendIds = friendIds.value.toList()
        viewModelScope.launch {
            socialRepo.updatePostVisibility(postId, visibility, currentFriendIds).onSuccess {
                _actionBanner.value = when (visibility.uppercase()) {
                    "PRIVATE" -> "Post set to Private (Only Me)."
                    "FOLLOWERS" -> "Post set to Friends Only."
                    else -> "Post is now Public."
                }
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not update post visibility."
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            socialRepo.deletePost(postId).onSuccess {
                _serverPostsOverlay.value = _serverPostsOverlay.value?.filterNot { it.id == postId }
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
                _actionBanner.value = friendlyAppErrorMessage(it, "Failed to send friend request.")
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            friendsRepo.acceptFriendRequest(request, me).onSuccess {
                _actionBanner.value = "You and ${request.fromName} are now friends!"
            }.onFailure {
                _actionBanner.value = friendlyAppErrorMessage(it, "Could not accept request.")
            }
        }
    }

    fun declineFriendRequest(request: FriendRequest) {
        viewModelScope.launch {
            friendsRepo.declineFriendRequest(request).onSuccess {
                _actionBanner.value = "Friend request declined."
            }.onFailure {
                _actionBanner.value = friendlyAppErrorMessage(it, "Could not decline friend request.")
            }
        }
    }

    fun cancelFriendRequest(requestId: String) {
        viewModelScope.launch {
            friendsRepo.cancelFriendRequest(requestId).onSuccess {
                _actionBanner.value = "Friend request canceled."
            }.onFailure {
                _actionBanner.value = friendlyAppErrorMessage(it, "Could not cancel friend request.")
            }
        }
    }

    fun unfriend(targetUser: UserProfile) {
        viewModelScope.launch {
            friendsRepo.unfriend(targetUser.userId).onSuccess {
                _actionBanner.value = "Removed ${targetUser.displayName} from friends."
            }.onFailure {
                _actionBanner.value = friendlyAppErrorMessage(it, "Could not remove friend.")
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
        firstChapterContent: String,
        coverData: String? = null,
        language: String = "English",
        genre: String = "Poetry",
        publicationDate: String = "",
        readingCategory: String = "Contemporary Poetry",
        fileType: String = "CHAPTERS",
        fileName: String = "",
        fileData: String? = null,
        previewText: String = "",
        copyrightConfirmed: Boolean = true
    ) {
        val author = activeUserOrFallback()
        if (author.suspended || author.restricted) {
            _actionBanner.value = "Your account is currently restricted from publishing books."
            return
        }
        viewModelScope.launch {
            litRepo.publishBookWithFirstChapter(
                author = author,
                title = title,
                synopsis = synopsis,
                category = category,
                coverKey = coverKey,
                firstChapterTitle = firstChapterTitle,
                firstChapterContent = firstChapterContent,
                coverData = coverData,
                language = language,
                genre = genre,
                publicationDate = publicationDate,
                readingCategory = readingCategory,
                fileType = fileType,
                fileName = fileName,
                fileData = fileData,
                previewText = previewText,
                copyrightConfirmed = copyrightConfirmed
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

    fun updateBook(
        bookId: String,
        title: String,
        synopsis: String,
        category: String,
        coverKey: String,
        coverData: String?,
        language: String,
        genre: String,
        readingCategory: String,
        visibility: String
    ) {
        viewModelScope.launch {
            litRepo.updateBook(
                bookId = bookId,
                title = title,
                synopsis = synopsis,
                category = category,
                coverKey = coverKey,
                coverData = coverData,
                language = language,
                genre = genre,
                readingCategory = readingCategory,
                visibility = visibility
            ).onSuccess {
                _actionBanner.value = "Library book \"$title\" updated."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not update book."
            }
        }
    }

    fun deleteBook(bookId: String) {
        viewModelScope.launch {
            litRepo.deleteBook(bookId).onSuccess {
                _actionBanner.value = "Book deleted from your library."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not delete book."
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

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            litRepo.deleteNotification(id).onSuccess {
                _actionBanner.value = "Notification removed. Original post/message is safe."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not delete notification."
            }
        }
    }

    fun clearAllNotifications() {
        val allIds = (notificationsState.value as? UiState.Success)?.data
            ?.map { it.id }
            ?: emptyList()
        if (allIds.isEmpty()) return
        viewModelScope.launch {
            litRepo.clearAllNotifications(allIds).onSuccess {
                _actionBanner.value = "All notifications cleared. Original posts and messages were kept."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not clear notifications."
            }
        }
    }

    fun startConversationWith(targetUser: UserProfile, onOpened: (String) -> Unit) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.getOrCreateDirectConversation(me, targetUser).onSuccess { convId ->
                _selectedConversationId.value = convId
                onOpened(convId)
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not open chat."
            }
        }
    }

    fun createGroupChat(
        groupName: String,
        groupDescription: String,
        groupAvatarData: String?,
        members: List<UserProfile>,
        onOpened: (String) -> Unit
    ) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.createGroupConversation(me, groupName, groupDescription, groupAvatarData, members)
                .onSuccess { convId ->
                    _selectedConversationId.value = convId
                    _actionBanner.value = "Group \"$groupName\" created!"
                    onOpened(convId)
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not create group." }
        }
    }

    fun joinGroupByInviteCode(codeOrLink: String, onJoined: (Conversation) -> Unit) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.joinGroupByInviteCode(codeOrLink, me)
                .onSuccess { conv ->
                    _selectedConversationId.value = conv.id
                    _actionBanner.value = "Joined \"${conv.groupName}\"!"
                    onJoined(conv)
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not join group." }
        }
    }

    fun joinFeaturedGroup(group: Conversation, onJoined: (Conversation) -> Unit) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.joinFeaturedGroup(group, me)
                .onSuccess { conv ->
                    _selectedConversationId.value = conv.id
                    _actionBanner.value = "Joined \"${conv.groupName}\"!"
                    onJoined(conv)
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not join group." }
        }
    }

    fun sendMessage(
        conversation: Conversation,
        text: String,
        sharedPost: Post? = null,
        messageType: String = "TEXT",
        mediaData: String? = null,
        audioData: String? = null,
        audioDurationSec: Long = 0L,
        mediaUri: String? = null,
        documentName: String? = null,
        documentMimeType: String? = null,
        documentData: String? = null,
        voiceTitle: String? = null,
        replyTo: DirectMessage? = null,
        mentionUsers: List<UserProfile> = emptyList()
    ) {
        val me = activeUserOrFallback()
        val resolvedMentions = if (conversation.isGroup()) {
            val lower = text.lowercase()
            val allWriters = (writersState.value as? UiState.Success)?.data.orEmpty()
            val byTyping = allWriters.filter { w ->
                w.userId in conversation.participantIds &&
                    w.userId != currentUserId &&
                    w.username.isNotBlank() &&
                    lower.contains("@${w.username.lowercase()}")
            }
            (mentionUsers + byTyping).distinctBy { it.userId }
        } else {
            mentionUsers
        }
        val shouldTriggerGroupAngelAi = conversation.isGroup() &&
            messageType == "TEXT" &&
            mentionsAngelAi(text)
        val priorContext = if (shouldTriggerGroupAngelAi) selectedMessages.value else emptyList()

        viewModelScope.launch {
            val sendRes = messengerRepo.sendMessage(
                conversation = conversation,
                sender = me,
                text = text,
                sharedPost = sharedPost,
                messageType = messageType,
                mediaData = mediaData,
                mediaUri = mediaUri,
                videoDurationSec = audioDurationSec,
                documentName = documentName,
                documentMimeType = documentMimeType,
                documentData = documentData,
                audioData = audioData,
                audioDurationSec = audioDurationSec,
                voiceTitle = voiceTitle,
                replyTo = replyTo,
                mentionUsers = resolvedMentions
            )
            sendRes.onFailure { _actionBanner.value = it.localizedMessage ?: "Message failed." }

            if (sendRes.isSuccess && shouldTriggerGroupAngelAi) {
                if (_angelAiGroupTypingConvId.value == conversation.id) return@launch
                _angelAiGroupTypingConvId.value = conversation.id
                try {
                    val replyRes = angelAiRepo.generateGroupHelpReply(
                        groupName = conversation.groupName,
                        recentMessages = priorContext,
                        requesterName = me.displayName.ifBlank { "Friend" },
                        userQuestion = text,
                        config = angelAiConfig.value
                    )
                    replyRes.onSuccess { aiText ->
                        messengerRepo.sendAngelAiGroupReply(
                            conversation = conversation,
                            replyText = aiText,
                            replyToText = text.take(240),
                            replyToSenderName = me.displayName.ifBlank { "Member" }
                        )
                    }.onFailure { err ->
                        _actionBanner.value = err.localizedMessage ?: "ANGEL AI couldn't reply right now."
                    }
                } finally {
                    if (_angelAiGroupTypingConvId.value == conversation.id) {
                        _angelAiGroupTypingConvId.value = null
                    }
                }
            }
        }
    }

    fun toggleMessageReaction(conversationId: String, msg: DirectMessage, emoji: String) {
        viewModelScope.launch {
            messengerRepo.toggleMessageReaction(conversationId, msg, emoji)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not add reaction." }
        }
    }

    fun togglePinMessage(conversation: Conversation, msg: DirectMessage) {
        viewModelScope.launch {
            messengerRepo.togglePinMessage(conversation, msg)
                .onSuccess { _actionBanner.value = if (msg.pinned) "Message unpinned." else "Message pinned!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not pin message." }
        }
    }

    fun markMessagesSeen(conversation: Conversation, messages: List<DirectMessage>) {
        viewModelScope.launch { messengerRepo.markMessagesSeen(conversation, messages) }
    }

    fun editMessage(conversationId: String, messageId: String, newText: String, isLatestMessage: Boolean) {
        viewModelScope.launch {
            messengerRepo.editDirectMessage(conversationId, messageId, newText, isLatestMessage)
                .onSuccess { _actionBanner.value = "Message updated." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not edit message." }
        }
    }

    fun markConversationRead(conversation: Conversation) {
        if (currentUserId !in conversation.unreadBy) return
        viewModelScope.launch { messengerRepo.markConversationRead(conversation) }
    }

    fun setTypingStatus(conversation: Conversation, isTyping: Boolean) {
        viewModelScope.launch { messengerRepo.setTypingStatus(conversation, isTyping) }
    }

    fun deleteMessage(conversationId: String, messageId: String, isLatestMessage: Boolean = false) {
        viewModelScope.launch {
            messengerRepo.deleteDirectMessage(conversationId, messageId, isLatestMessage)
                .onSuccess { _actionBanner.value = "Message unsent." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not unsend message." }
        }
    }

    fun toggleBlockConversation(conversation: Conversation) {
        viewModelScope.launch {
            messengerRepo.toggleConversationListFlag(conversation, "blockedBy")
                .onSuccess { _actionBanner.value = "Conversation privacy updated." }
        }
    }

    fun togglePinConversation(conversation: Conversation) {
        viewModelScope.launch {
            messengerRepo.toggleConversationListFlag(conversation, "pinnedBy")
                .onSuccess {
                    _actionBanner.value = if (currentUserId in conversation.pinnedBy) "Unpinned chat." else "Pinned chat to top."
                }
        }
    }

    fun toggleArchiveConversation(conversation: Conversation) {
        viewModelScope.launch {
            messengerRepo.toggleConversationListFlag(conversation, "archivedBy")
                .onSuccess {
                    _actionBanner.value = if (currentUserId in conversation.archivedBy) "Restored from Archive." else "Conversation archived."
                }
        }
    }

    fun toggleMuteConversation(conversation: Conversation) {
        viewModelScope.launch {
            messengerRepo.toggleConversationListFlag(conversation, "mutedBy")
                .onSuccess {
                    _actionBanner.value = if (currentUserId in conversation.mutedBy) "Notifications unmuted." else "Notifications muted."
                }
        }
    }

    fun updateGroupDetails(
        conversation: Conversation,
        name: String,
        description: String,
        announcement: String,
        avatarData: String?
    ) {
        viewModelScope.launch {
            messengerRepo.updateGroupDetails(conversation, name, description, announcement, avatarData)
                .onSuccess { _actionBanner.value = "Group details updated!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update group." }
        }
    }

    fun updateGroupAvatarOnly(conversation: Conversation, avatarData: String) {
        viewModelScope.launch {
            messengerRepo.updateGroupAvatarOnly(conversation, avatarData)
                .onSuccess { _actionBanner.value = "Group photo updated!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update group photo." }
        }
    }

    fun updateMemberNickname(conversation: Conversation, targetUid: String, nickname: String) {
        viewModelScope.launch {
            messengerRepo.updateMemberNickname(conversation, targetUid, nickname)
                .onSuccess {
                    _actionBanner.value = if (nickname.trim().isEmpty()) "Nickname reset." else "Nickname updated!"
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update nickname." }
        }
    }

    fun addMemberToGroup(conversation: Conversation, member: UserProfile) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.addMemberToGroup(conversation, member, me)
                .onSuccess { _actionBanner.value = "${member.displayName} added to group." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not add member." }
        }
    }

    fun removeMemberFromGroup(conversation: Conversation, targetUid: String) {
        viewModelScope.launch {
            messengerRepo.removeMemberFromGroup(conversation, targetUid)
                .onSuccess { _actionBanner.value = "Member removed from group." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not remove member." }
        }
    }

    fun setGroupMemberRole(conversation: Conversation, targetUid: String, role: String) {
        viewModelScope.launch {
            messengerRepo.setGroupMemberRole(conversation, targetUid, role)
                .onSuccess { _actionBanner.value = "Member role updated to $role." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update role." }
        }
    }

    fun leaveGroup(conversation: Conversation, onLeft: () -> Unit) {
        viewModelScope.launch {
            messengerRepo.leaveGroup(conversation)
                .onSuccess {
                    _selectedConversationId.value = null
                    _actionBanner.value = "Left \"${conversation.groupName}\"."
                    onLeft()
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not leave group." }
        }
    }

    fun createGroupPoll(
        convId: String,
        question: String,
        options: List<String>,
        allowMultiple: Boolean,
        isAnonymous: Boolean,
        durationHours: Long
    ) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.createGroupPoll(convId, me, question, options, allowMultiple, isAnonymous, durationHours)
                .onSuccess { _actionBanner.value = "Poll launched in group!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not create poll." }
        }
    }

    fun voteInPoll(poll: GroupPoll, selectedIndices: List<Int>) {
        viewModelScope.launch {
            messengerRepo.voteInPoll(poll, selectedIndices)
                .onSuccess { _actionBanner.value = "Vote recorded!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not record vote." }
        }
    }

    fun closeGroupPoll(poll: GroupPoll) {
        viewModelScope.launch {
            messengerRepo.closeGroupPoll(poll)
                .onSuccess { _actionBanner.value = "Poll closed." }
        }
    }

    fun createCollaborativePoem(convId: String, title: String, theme: String, openingStanza: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.createCollaborativePoem(convId, me, title, theme, openingStanza)
                .onSuccess { _actionBanner.value = "Collaborative poem \"$title\" started!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not start poem." }
        }
    }

    fun addStanzaToPoem(poem: CollaborativePoem, lines: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.addStanzaToPoem(poem, me, lines)
                .onSuccess { _actionBanner.value = "Stanza added to \"${poem.title}\"!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not add stanza." }
        }
    }

    fun postDailyQuestion(convId: String, question: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.postDailyQuestion(convId, me, question)
                .onSuccess { _actionBanner.value = "Question of the Day posted!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not post QOTD." }
        }
    }

    fun answerDailyQuestion(qotd: GroupDailyQuestion, answer: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.answerDailyQuestion(qotd, me, answer)
                .onSuccess { _actionBanner.value = "Response added!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not submit response." }
        }
    }

    fun shareToReadingRoom(convId: String, itemType: String, refId: String, title: String, authorName: String, excerpt: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.shareToReadingRoom(convId, me, itemType, refId, title, authorName, excerpt)
                .onSuccess { _actionBanner.value = "Shared \"$title\" to Group Reading Room!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not share to Reading Room." }
        }
    }

    fun createGroupEvent(conversation: Conversation, title: String, description: String, eventType: String, scheduledAtLabel: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.createGroupEvent(conversation, me, title, description, eventType, scheduledAtLabel)
                .onSuccess { _actionBanner.value = "Event \"$title\" scheduled!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not schedule event." }
        }
    }

    fun toggleEventRsvp(event: GroupEvent) {
        viewModelScope.launch {
            messengerRepo.toggleEventRsvp(event)
                .onSuccess { _actionBanner.value = "RSVP updated." }
        }
    }

    fun requestMessageToPoem(conversation: Conversation, msg: DirectMessage, onApprovedImmediate: (String) -> Unit) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.requestMessageToPoem(conversation, msg, me)
                .onSuccess { status ->
                    if (status == "APPROVED") {
                        onApprovedImmediate(msg.text)
                    } else {
                        _actionBanner.value = "Permission request sent to ${msg.senderName}!"
                    }
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send request." }
        }
    }

    fun respondPoemPermissionRequest(req: PoemPermissionRequest, approve: Boolean) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            messengerRepo.respondPoemPermissionRequest(req, me, approve)
                .onSuccess {
                    _actionBanner.value = if (approve) "Permission approved!" else "Request declined."
                }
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
        if (taskKind != AiTaskKind.WRITING_PROMPT && taskKind != AiTaskKind.GENERATE_POEM && inputText.isBlank()) {
            _aiState.value = AiUiState.Error("Please enter a poem, draft, title, or word first.")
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
                    "AI Assistant (Angel) took too long to respond. Please check your connection and try again."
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

    fun generateAiQuiz(topic: String, difficulty: String, questionCount: Int) {
        quizJob?.cancel()
        quizJob = viewModelScope.launch {
            _quizState.value = QuizUiState.Loading
            try {
                val game = aiRepo.generatePoetryQuiz(topic, difficulty, questionCount)
                _quizState.value = QuizUiState.Ready(game)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Quiz generation timed out", e)
                _quizState.value = QuizUiState.Error(
                    "The AI Quiz Master timed out. Please check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Quiz generation failed", e)
                _quizState.value = QuizUiState.Error(e.localizedMessage ?: "Failed to create AI quiz.")
            }
        }
    }

    fun resetQuizState() {
        quizJob?.cancel()
        quizJob = null
        _quizState.value = QuizUiState.Idle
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
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update post visibility." }
    }

    fun adminDeletePost(post: Post) = viewModelScope.launch {
        socialRepo.adminDeletePost(post.id)
            .onSuccess { _actionBanner.value = "Post deleted by Founder Moderation." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to delete post." }
    }

    fun adminToggleFeaturedBook(book: Book) = viewModelScope.launch {
        litRepo.adminToggleBookFeatured(book)
            .onSuccess { _actionBanner.value = if (book.featured) "Book unfeatured." else "Book featured!" }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update book." }
    }

    fun adminToggleHideBook(book: Book) = viewModelScope.launch {
        val next = if (book.visibility == "HIDDEN") "PUBLIC" else "HIDDEN"
        litRepo.adminSetBookVisibility(book.id, next)
            .onSuccess { _actionBanner.value = "Book visibility set to $next." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update book visibility." }
    }

    fun adminDeleteBook(book: Book) = viewModelScope.launch {
        litRepo.adminDeleteBook(book.id)
            .onSuccess { _actionBanner.value = "Book \"${book.title}\" deleted." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to delete book." }
    }

    fun adminToggleUserSuspended(user: UserProfile) = viewModelScope.launch {
        litRepo.adminToggleUserSuspended(user)
            .onSuccess { _actionBanner.value = if (user.suspended) "${user.displayName} reinstated." else "${user.displayName} suspended." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update suspension." }
    }

    fun adminToggleUserRestricted(user: UserProfile) = viewModelScope.launch {
        socialRepo.adminToggleUserRestricted(user)
            .onSuccess { _actionBanner.value = if (user.restricted) "${user.displayName} unrestricted." else "${user.displayName} restricted." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update restriction." }
    }

    fun adminGrantFreeBlueBadge(user: UserProfile) = viewModelScope.launch {
        socialRepo.adminSetVerificationBadgeTier(user, VerifiedBadgeTier.BLUE)
            .onSuccess { _actionBanner.value = "Granted free Blue Verified Badge to ${user.displayName}!" }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not grant badge." }
    }

    fun adminRevokeVerificationBadge(user: UserProfile) = viewModelScope.launch {
        socialRepo.adminSetVerificationBadgeTier(user, VerifiedBadgeTier.NONE)
            .onSuccess { _actionBanner.value = "Revoked verification badge for ${user.displayName}." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not revoke badge." }
    }

    fun adminToggleBlueBadgeAccess(user: UserProfile) = viewModelScope.launch {
        socialRepo.adminToggleBlueBadgeAccess(user)
            .onSuccess {
                _actionBanner.value = if (!user.blueBadgeEligible) {
                    "Unlocked Blue Badge access for ${user.displayName}!"
                } else {
                    "Locked Blue Badge access for ${user.displayName}."
                }
            }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update Blue Badge access." }
    }

    fun adminToggleUserFeatured(user: UserProfile) = viewModelScope.launch {
        socialRepo.adminToggleUserFeatured(user)
            .onSuccess { _actionBanner.value = if (user.featured) "Removed ${user.displayName} from Featured Creators." else "Featured ${user.displayName} on Discover!" }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update featured user." }
    }

    fun adminNominateUser(user: UserProfile, nominationTitle: String) = viewModelScope.launch {
        socialRepo.adminNominateUser(user, nominationTitle)
            .onSuccess { _actionBanner.value = "Nominated ${user.displayName} as \"$nominationTitle\"!" }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to nominate user." }
    }

    fun adminAwardWriter(user: UserProfile, pointsToAdd: Long, customBadge: String, reasonNote: String) = viewModelScope.launch {
        socialRepo.adminAwardWriter(user, pointsToAdd, customBadge, reasonNote)
            .onSuccess { _actionBanner.value = "Reward sent to ${user.displayName}!" }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to send writer reward." }
    }

    fun adminToggleFeaturedGroup(group: Conversation) = viewModelScope.launch {
        messengerRepo.adminToggleFeaturedGroup(group)
            .onSuccess { _actionBanner.value = if (group.featuredGroup) "Group unfeatured." else "\"${group.groupName}\" featured in Discover & Chat Sya Ohh!" }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update featured group." }
    }

    fun adminModerateAnonymousMessage(msg: AnonymousMessage, status: String, blocked: Boolean, note: String) = viewModelScope.launch {
        nglRepo.adminModerateAnonymousMessage(msg.id, status, blocked, note)
            .onSuccess { _actionBanner.value = "Anonymous message safety status updated ($status)." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Safety moderation failed." }
    }

    fun adminResolveReport(reportId: String, status: String, note: String = "") = viewModelScope.launch {
        litRepo.adminUpdateReportStatus(reportId, status, note)
            .onSuccess { _actionBanner.value = "Report marked $status." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update report." }
    }

    fun adminDeleteReport(reportId: String) = viewModelScope.launch {
        litRepo.adminDeleteReport(reportId)
            .onSuccess { _actionBanner.value = "Report removed." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to remove report." }
    }

    fun adminAddCategory(name: String) = viewModelScope.launch {
        litRepo.adminCreateCategory(name)
            .onSuccess { _actionBanner.value = "Category \"$name\" added." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to add category." }
    }

    fun adminPublishAnnouncement(title: String, body: String) = viewModelScope.launch {
        litRepo.adminPublishAnnouncement(title, body)
            .onSuccess { _actionBanner.value = "Announcement published!" }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to publish announcement." }
    }

    fun adminToggleAnnouncementActive(announcement: AnnouncementItem) = viewModelScope.launch {
        litRepo.adminToggleAnnouncementActive(announcement)
            .onSuccess { _actionBanner.value = if (announcement.active) "Announcement archived." else "Announcement activated." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update announcement." }
    }

    fun adminDeleteAnnouncement(announcementId: String) = viewModelScope.launch {
        litRepo.adminDeleteAnnouncement(announcementId)
            .onSuccess { _actionBanner.value = "Announcement deleted." }
            .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to delete announcement." }
    }

    fun adminCloseChallenge(challengeId: String) = viewModelScope.launch {
        litRepo.adminCloseChallenge(challengeId)
            .onSuccess { _actionBanner.value = "Challenge closed." }
    }

    fun adminSetChallengeStatus(challengeId: String, status: String) = viewModelScope.launch {
        litRepo.adminSetChallengeStatus(challengeId, status)
            .onSuccess { _actionBanner.value = "Challenge status set to $status." }
    }

    fun adminDeleteChallenge(challengeId: String) = viewModelScope.launch {
        litRepo.adminDeleteChallenge(challengeId)
            .onSuccess { _actionBanner.value = "Challenge removed." }
    }

    fun generateFounderBriefing() {
        if (!isAdmin) return
        val users = adminAllUsers.value
        val posts = adminAllPosts.value
        val books = adminAllBooks.value
        val groups = adminAllGroups.value
        val tickets = adminHelpTickets.value
        val reps = reportsState.value
        val verifs = adminVerificationRequests.value
        val anons = adminAnonymousMessages.value

        briefingJob?.cancel()
        briefingJob = viewModelScope.launch {
            _founderBriefingState.value = FounderBriefingUiState.Loading
            try {
                val topCategories = posts
                    .map { it.category }
                    .filter { it.isNotBlank() }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(4)
                    .map { it.key }
                val summary = aiRepo.generateFounderCommunityBriefing(
                    totalUsers = users.size,
                    onlineNow = users.count { it.isCurrentlyOnline() },
                    totalPosts = posts.size,
                    totalReels = posts.count { it.postType == PostType.VIDEO.name || it.mediaType == "VIDEO" },
                    totalBooks = books.size,
                    totalGroups = groups.size,
                    openHelpTickets = tickets.count { it.unreadByFounder || it.status != "RESOLVED" },
                    openReports = reps.count { it.status == "OPEN" },
                    pendingVerifications = verifs.count { it.status == "PENDING" },
                    anonHelpFlags = anons.count { it.needsHelp && it.helpTicketId.isBlank() },
                    topCategories = topCategories
                )
                _founderBriefingState.value = FounderBriefingUiState.Success(summary)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Founder AI briefing timed out", e)
                _founderBriefingState.value = FounderBriefingUiState.Error("AI Assistant (Angel) timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Founder AI briefing failed", e)
                _founderBriefingState.value = FounderBriefingUiState.Error(
                    e.localizedMessage ?: "Could not generate Founder Pulse Briefing."
                )
            }
        }
    }

    fun resetFounderBriefing() {
        briefingJob?.cancel()
        briefingJob = null
        _founderBriefingState.value = FounderBriefingUiState.Idle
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

    // --- ANONYMOUS NGL MESSAGING ---
    fun sendAnonymousMessage(
        recipient: UserProfile,
        messageText: String,
        senderConsentedReveal: Boolean,
        needsHelp: Boolean = false,
        onSent: () -> Unit = {}
    ) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            var angelVerified = false
            var angelSummary = ""
            var createdHelpTicketId = ""
            if (needsHelp) {
                try {
                    val verification = aiRepo.verifyHelpRequestWithAngel(
                        userName = me.displayName,
                        concernText = messageText,
                        isAnonymousSource = true
                    )
                    angelVerified = verification.verifiedForFounder
                    angelSummary = verification.summaryForFounder
                    if (verification.verifiedForFounder) {
                        helpRepo.createVerifiedHelpTicket(
                            requester = me,
                            concernText = messageText,
                            sourceType = "ANONYMOUS_HELP",
                            verification = verification
                        ).onSuccess { ticketId ->
                            createdHelpTicketId = ticketId
                        }
                    } else {
                        _actionBanner.value = "Angel needs more detail before alerting Founder: ${verification.angelReply}"
                        return@launch
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _actionBanner.value = e.localizedMessage ?: "AI Assistant (Angel) could not verify help request."
                    return@launch
                }
            }

            nglRepo.sendAnonymousMessage(
                recipient = recipient,
                sender = me,
                messageText = messageText,
                senderConsentedReveal = senderConsentedReveal,
                needsHelp = needsHelp,
                angelVerified = angelVerified,
                angelHelpSummary = angelSummary,
                helpTicketId = createdHelpTicketId
            ).onSuccess {
                _actionBanner.value = if (needsHelp && angelVerified) {
                    "Whisper sent & Angel notified Founder Support privately!"
                } else {
                    "Anonymous whisper sent to @${recipient.username}!"
                }
                onSent()
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to send anonymous message."
            }
        }
    }

    // --- ANGEL AI VERIFICATION & SEPARATE FOUNDER HELP INBOX ---
    fun selectHelpTicket(ticketId: String?, isAdminViewer: Boolean = isAdmin) {
        _selectedHelpTicketId.value = ticketId
        if (!ticketId.isNullOrBlank()) {
            val ticket = (if (isAdminViewer) adminHelpTickets.value else myHelpTickets.value)
                .firstOrNull { it.id == ticketId }
            if (ticket != null) {
                viewModelScope.launch {
                    helpRepo.markTicketRead(ticket, isAdminViewer)
                }
            }
        }
    }

    fun submitHelpRequestWithAngel(concernText: String, onTicketReady: (String) -> Unit = {}) {
        val me = activeUserOrFallback()
        helpJob?.cancel()
        helpJob = viewModelScope.launch {
            _angelHelpState.value = AngelHelpUiState.Screening
            try {
                val result = aiRepo.verifyHelpRequestWithAngel(
                    userName = me.displayName,
                    concernText = concernText,
                    isAnonymousSource = false
                )
                if (!result.verifiedForFounder || result.needsMoreInfo) {
                    _angelHelpState.value = AngelHelpUiState.NeedsMoreInfo(result)
                    return@launch
                }
                helpRepo.createVerifiedHelpTicket(
                    requester = me,
                    concernText = concernText,
                    sourceType = "SETTINGS_HELP",
                    verification = result
                ).onSuccess { ticketId ->
                    _selectedHelpTicketId.value = ticketId
                    _angelHelpState.value = AngelHelpUiState.Verified(result, ticketId)
                    _actionBanner.value = "Verified by Angel! Sent to Founder Help Inbox."
                    onTicketReady(ticketId)
                }.onFailure { err ->
                    _angelHelpState.value = AngelHelpUiState.Error(err.localizedMessage ?: "Failed to save help ticket.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Angel verification timed out", e)
                _angelHelpState.value = AngelHelpUiState.Error("AI Assistant (Angel) timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Angel verification failed", e)
                _angelHelpState.value = AngelHelpUiState.Error(e.localizedMessage ?: "Failed to verify help request.")
            }
        }
    }

    fun resetAngelHelpState() {
        helpJob?.cancel()
        helpJob = null
        _angelHelpState.value = AngelHelpUiState.Idle
    }

    fun sendHelpChatMessage(ticket: HelpTicket, text: String, asFounder: Boolean = false) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            helpRepo.sendHelpChatMessage(
                ticket = ticket,
                sender = me,
                text = text,
                isFounderSender = asFounder && isAdmin
            ).onFailure {
                _actionBanner.value = it.localizedMessage ?: "Failed to send help message."
            }
        }
    }

    fun adminUpdateHelpTicketStatus(ticket: HelpTicket, status: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            helpRepo.updateTicketStatus(ticket, status)
                .onSuccess { _actionBanner.value = "Help ticket marked $status." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update ticket status." }
        }
    }

    fun adminOpenHelpForAnonymousSender(
        msg: AnonymousMessage,
        audit: AnonSafetyAudit,
        onOpened: (String) -> Unit
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            helpRepo.createDirectFounderSupportTicketForAnonUser(msg, audit)
                .onSuccess { ticketId ->
                    _selectedHelpTicketId.value = ticketId
                    _actionBanner.value = "Opened Founder Help Support thread for ${audit.senderName}!"
                    onOpened(ticketId)
                }
                .onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Could not open Help Support thread."
                }
        }
    }

    fun replyAnonymousMessage(messageId: String, replyText: String) {
        viewModelScope.launch {
            nglRepo.replyAnonymousMessage(messageId, replyText)
                .onSuccess { _actionBanner.value = "Reply saved to your anonymous note." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to save reply." }
        }
    }

    fun toggleBlockAnonymousMessage(msg: AnonymousMessage) {
        viewModelScope.launch {
            nglRepo.toggleBlockAnonymousMessage(msg)
                .onSuccess {
                    _actionBanner.value = if (msg.blocked) "Message unblocked." else "Message blocked & hidden."
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun shareAnonymousMessageAsPost(msg: AnonymousMessage, replyText: String) {
        val author = activeUserOrFallback()
        val bodyText = buildString {
            append("Anonymous Whisper:\n“${msg.messageText}”")
            if (replyText.isNotBlank()) {
                append("\n\nMy Response:\n$replyText")
            }
        }
        viewModelScope.launch {
            socialRepo.createPost(
                author = author,
                postType = PostType.THOUGHT,
                category = author.favoriteCategory.ifBlank { "Love Poems" },
                title = "NGL Q&A • ${msg.promptQuestion.take(60)}",
                body = bodyText,
                hashtags = listOf("#ANGELRYN", "#NGL", "#AnonymousNotes"),
                visibility = "PUBLIC"
            ).onSuccess {
                nglRepo.markAnonymousMessageShared(msg.id)
                _actionBanner.value = "Anonymous note & reply shared to the Home feed!"
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not share anonymous note."
            }
        }
    }

    fun revealAnonymousSender(msg: AnonymousMessage) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            nglRepo.revealConsentedSenderIdentity(msg, me)
                .onSuccess { _actionBanner.value = "Sender identity revealed (sender pre-consented)." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Cannot reveal sender identity." }
        }
    }

    fun deleteAnonymousMessage(messageId: String) {
        viewModelScope.launch {
            nglRepo.deleteAnonymousMessage(messageId)
                .onSuccess { _actionBanner.value = "Anonymous message deleted." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun updateNglSettings(prompt: String, allowMessages: Boolean, blockedWordsCsv: String) {
        val words = blockedWordsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            nglRepo.updateNglSettings(prompt, allowMessages, words)
                .onSuccess { _actionBanner.value = "NGL privacy & prompt updated." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to update NGL settings." }
        }
    }

    // --- VERIFICATION & PAYMENT MANAGEMENT ---
    fun submitVerificationRequest(
        featureType: VerificationFeatureType,
        paymentMethod: PaymentMethodType,
        transactionReference: String,
        proofImageData: String
    ) {
        if (PAYMENTS_TEMPORARILY_LOCKED) {
            _actionBanner.value = PAYMENTS_LOCKED_MESSAGE
            return
        }
        val me = activeUserOrFallback()
        viewModelScope.launch {
            nglRepo.submitVerificationRequest(me, featureType, paymentMethod, transactionReference, proofImageData)
                .onSuccess {
                    _actionBanner.value = "₱49 payment proof submitted! Awaiting Founder confirmation."
                }
                .onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Failed to submit payment proof."
                }
        }
    }

    fun adminSavePaymentConfig(
        gcashQrData: String,
        gcashAccountName: String,
        stapayQrData: String,
        stapayAccountName: String,
        instructions: String,
        blueBadgeRequireFounderUnlock: Boolean = true,
        autoUnlockRecognizedWriters: Boolean = false,
        minFollowersForBlueBadge: Long = 50L,
        minPoemsForBlueBadge: Long = 10L,
        blueBadgeLockReason: String = PaymentConfig().blueBadgeLockReason
    ) {
        viewModelScope.launch {
            nglRepo.savePaymentConfig(
                gcashQrData = gcashQrData,
                gcashAccountName = gcashAccountName,
                stapayQrData = stapayQrData,
                stapayAccountName = stapayAccountName,
                instructions = instructions,
                blueBadgeRequireFounderUnlock = blueBadgeRequireFounderUnlock,
                autoUnlockRecognizedWriters = autoUnlockRecognizedWriters,
                minFollowersForBlueBadge = minFollowersForBlueBadge,
                minPoemsForBlueBadge = minPoemsForBlueBadge,
                blueBadgeLockReason = blueBadgeLockReason
            )
                .onSuccess { _actionBanner.value = "Payment QR & Blue Badge access settings updated." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to save payment settings." }
        }
    }

    fun adminReviewVerificationRequest(
        req: VerificationRequest,
        approve: Boolean,
        adminNote: String
    ) {
        viewModelScope.launch {
            nglRepo.adminReviewVerificationRequest(req, approve, adminNote)
                .onSuccess {
                    _actionBanner.value = if (approve) {
                        "Approved ${req.displayName}'s ${VerificationFeatureType.fromRaw(req.featureType).label}!"
                    } else {
                        "Declined ${req.displayName}'s submission."
                    }
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Review action failed." }
        }
    }

    fun fetchPostForNotification(postId: String, onLoaded: (Post?) -> Unit) {
        val cached = (postsState.value as? UiState.Success)?.data?.firstOrNull { it.id == postId }
            ?: myPosts.value.firstOrNull { it.id == postId }
        if (cached != null) {
            onLoaded(cached)
            return
        }
        viewModelScope.launch {
            val fetched = socialRepo.fetchPostById(postId)
            onLoaded(fetched)
        }
    }

    // ==================== SOCIAL PLUS: STORIES, VOICE, COLLAB, EVENTS, ANALYTICS ====================

    val stories: StateFlow<List<StoryItem>> =
        plusRepo.observeStories().toSafeState(emptyList(), "stories")

    val selectedStoryReplies: StateFlow<List<StoryReply>> =
        _selectedStoryId.flatMapLatest { sid ->
            if (sid.isNullOrBlank()) flowOf(emptyList())
            else plusRepo.observeStoryReplies(sid)
        }.toSafeState(emptyList(), "storyReplies")

    val collections: StateFlow<List<PersonalCollection>> =
        plusRepo.observeCollections().toSafeState(emptyList(), "collections")

    val voicePosts: StateFlow<List<VoicePost>> =
        plusRepo.observeVoicePosts().toSafeState(emptyList(), "voicePosts")

    val selectedVoiceComments: StateFlow<List<VoiceComment>> =
        _selectedVoiceId.flatMapLatest { vid ->
            if (vid.isNullOrBlank()) flowOf(emptyList())
            else plusRepo.observeVoiceComments(vid)
        }.toSafeState(emptyList(), "voiceComments")

    val collabProjects: StateFlow<List<CollabProject>> =
        plusRepo.observeCollabProjects().toSafeState(emptyList(), "collabProjects")

    val weeklyAwards: StateFlow<List<WeeklyAward>> =
        plusRepo.observeWeeklyAwards().toSafeState(emptyList(), "weeklyAwards")

    val literaryEvents: StateFlow<List<LiteraryEvent>> =
        plusRepo.observeLiteraryEvents().toSafeState(emptyList(), "literaryEvents")

    val memoriesPosts: StateFlow<List<Post>> = myPosts
        .map { posts -> posts.filter { it.isMemoryFromPastYear() } }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val creatorAnalytics: StateFlow<CreatorAnalyticsSummary> = combine(
        combine(currentUserProfile, myPosts, myBooks) { p, posts, books -> Triple(p, posts, books) },
        stories,
        bookmarksList,
        combine(followingIds, followerIds, friendIds) { following, followers, friends -> Triple(following, followers, friends) }
    ) { (profileState, posts, books), allStories, savedBookmarks, (following, followers, friends) ->
        val profile = (profileState as? UiState.Success)?.data
        val uid = profile?.userId ?: currentUserId
        val mineStories = allStories.filter { it.authorId == uid }
        computeCreatorAnalytics(
            profile = profile,
            myPosts = posts,
            myBooks = books,
            myStories = mineStories,
            myBookmarksCount = savedBookmarks.size.toLong(),
            actualFollowingCount = following.size.toLong(),
            actualFollowersCount = followers.size.toLong(),
            friendsCount = friends.size.toLong()
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = computeCreatorAnalytics(null, emptyList(), emptyList())
    )

    fun toggleNotifCategoryPref(category: NotificationCategory) {
        if (category == NotificationCategory.ALL) return
        val curr = _disabledNotifCategories.value.toMutableSet()
        if (category.name in curr) curr.remove(category.name) else curr.add(category.name)
        _disabledNotifCategories.value = curr
        viewModelScope.launch(Dispatchers.IO) {
            notifPrefs?.edit()?.putStringSet("disabled_notif_categories", curr)?.apply()
        }
    }

    fun selectStoryForReplies(storyId: String?) {
        _selectedStoryId.value = storyId
    }

    fun createStory(draft: com.example.ui.screens.StoryDraftPayload) {
        if (isPublishingStory) return
        val author = activeUserOrFallback()
        val allowed = if (draft.visibility == "CLOSE_FRIENDS") {
            privateAccount.value?.closeFriendIds.orEmpty()
        } else emptyList()
        isPublishingStory = true
        viewModelScope.launch {
            try {
                plusRepo.createStory(
                    author = author,
                    mediaType = draft.mediaType,
                    text = draft.text,
                    mediaData = draft.mediaData,
                    mediaUri = draft.mediaUri,
                    extraMediaData = draft.extraMediaData,
                    videoDurationSec = draft.videoDurationSec,
                    trimStartSec = draft.trimStartSec,
                    trimEndSec = draft.trimEndSec,
                    musicVideoId = draft.musicVideoId,
                    musicTitle = draft.musicTitle,
                    musicArtist = draft.musicArtist,
                    musicStartSec = draft.musicStartSec,
                    stickers = draft.stickers,
                    subtitleText = draft.subtitleText,
                    bgTheme = draft.bgTheme,
                    visibility = draft.visibility,
                    allowedViewerIds = allowed,
                    hiddenFromUserIds = draft.hiddenFromUserIds,
                    isHighlight = draft.isHighlight,
                    highlightTitle = draft.highlightTitle
                ).onSuccess {
                    _actionBanner.value = "Story shared for 24 hours!"
                }.onFailure {
                    _actionBanner.value = it.localizedMessage ?: "Could not share story."
                }
            } finally {
                isPublishingStory = false
            }
        }
    }

    fun markStoryViewed(story: StoryItem) {
        viewModelScope.launch { plusRepo.markStoryViewed(story) }
    }

    fun reactToStory(story: StoryItem, emoji: String) {
        reactToStoryBatch(story, mapOf(emoji to 1L))
    }

    fun reactToStoryBatch(story: StoryItem, addedCounts: Map<String, Long>) {
        val actor = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.reactToStoryBatch(story, actor, addedCounts)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send reaction." }
        }
    }

    fun updateProfileMusic(
        videoId: String,
        title: String,
        artist: String,
        startSec: Long
    ) {
        viewModelScope.launch {
            plusRepo.updateProfileMusic(videoId, title, artist, startSec)
                .onSuccess {
                    _actionBanner.value = if (videoId.isBlank()) {
                        "Profile music removed."
                    } else {
                        "Profile music updated to \"$title\"!"
                    }
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not save profile music." }
        }
    }

    fun toggleStoryHighlight(story: StoryItem, title: String) {
        viewModelScope.launch {
            plusRepo.toggleStoryHighlight(story, title)
                .onSuccess {
                    _actionBanner.value = if (story.isHighlight) "Removed from highlights." else "Added to profile highlights!"
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update highlight." }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            plusRepo.deleteStory(storyId)
                .onSuccess { _actionBanner.value = "Story deleted." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete story." }
        }
    }

    fun sendStoryReply(story: StoryItem, text: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.sendStoryReply(story, me, text)
                .onSuccess { _actionBanner.value = "Reply sent!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send reply." }
        }
    }

    fun toggleCloseFriend(targetUserId: String, targetName: String) {
        val currentList = privateAccount.value?.closeFriendIds.orEmpty()
        val wasMember = targetUserId in currentList
        viewModelScope.launch {
            plusRepo.toggleCloseFriend(targetUserId, currentList)
                .onSuccess {
                    _actionBanner.value = if (wasMember) {
                        "Removed $targetName from Close Friends."
                    } else {
                        "Added $targetName to Close Friends!"
                    }
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update Close Friends." }
        }
    }

    fun updateProfileCustomization(
        profileTheme: String,
        favoriteQuote: String,
        featuredPostIds: List<String>,
        featuredBookIds: List<String>
    ) {
        viewModelScope.launch {
            plusRepo.updateProfileCustomization(profileTheme, favoriteQuote, featuredPostIds, featuredBookIds)
                .onSuccess { _actionBanner.value = "Profile customization saved!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not save customization." }
        }
    }

    fun recordProfileView(targetUserId: String) {
        if (targetUserId.isBlank() || targetUserId == currentUserId || !viewedProfilesThisSession.add(targetUserId)) return
        viewModelScope.launch { plusRepo.incrementProfileView(targetUserId) }
    }

    fun recordPostView(post: Post) {
        if (post.id.isBlank() || post.authorId == currentUserId || !viewedPostsThisSession.add(post.id)) return
        viewModelScope.launch { plusRepo.incrementPostView(post.id, post.authorId) }
    }

    fun saveCollection(col: PersonalCollection) {
        viewModelScope.launch {
            plusRepo.saveCollection(col)
                .onSuccess { _actionBanner.value = "Saved collection \"${col.name}\"!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not save collection." }
        }
    }

    fun togglePostInCollection(col: PersonalCollection, postId: String) {
        viewModelScope.launch {
            plusRepo.togglePostInCollection(col, postId)
                .onSuccess { added ->
                    _actionBanner.value = if (added) "Saved to \"${col.name}\"!" else "Removed from \"${col.name}\"."
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update collection." }
        }
    }

    fun deleteCollection(colId: String) {
        viewModelScope.launch {
            plusRepo.deleteCollection(colId)
                .onSuccess { _actionBanner.value = "Collection deleted." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete collection." }
        }
    }

    fun selectVoiceForComments(voiceId: String?) {
        _selectedVoiceId.value = voiceId
    }

    fun publishVoicePost(title: String, description: String, category: String, audioData: String, durationSec: Long) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.publishVoicePost(me, title, description, category, audioData, durationSec)
                .onSuccess { _actionBanner.value = "Published to ANGELRYN Voice!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not publish audio post." }
        }
    }

    fun toggleLikeVoicePost(post: VoicePost) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.toggleLikeVoicePost(post, me)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun deleteVoicePost(voiceId: String) {
        viewModelScope.launch {
            plusRepo.deleteVoicePost(voiceId)
                .onSuccess { _actionBanner.value = "Voice post deleted." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete voice post." }
        }
    }

    fun addVoiceComment(post: VoicePost, body: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.addVoiceComment(post, me, body)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not post comment." }
        }
    }

    fun createCollabProject(
        title: String,
        description: String,
        openingLines: String,
        invitedWriters: List<UserProfile>
    ) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.createCollabProject(me, title, description, openingLines, invitedWriters)
                .onSuccess { _actionBanner.value = "Collaboration project created!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not create project." }
        }
    }

    fun addCollabContribution(project: CollabProject, stanza: String) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.addCollabContribution(project, me, stanza)
                .onSuccess { _actionBanner.value = "Stanza added & collaborators notified!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not add stanza." }
        }
    }

    fun publishCollabProject(project: CollabProject) {
        val me = activeUserOrFallback()
        val credits = project.collaboratorNames.values.distinct().joinToString(", ")
        val finalBody = buildString {
            append(project.draftBody.trim())
            if (credits.isNotBlank()) {
                append("\n\n— Collaborative work by: $credits")
            }
        }
        viewModelScope.launch {
            socialRepo.createPost(
                author = me,
                postType = PostType.POEM,
                category = "Collaboration",
                title = project.title,
                body = finalBody,
                hashtags = listOf("#ANGELRYN", "#CollabStudio"),
                visibility = "PUBLIC"
            ).onSuccess { postId ->
                plusRepo.markCollabPublished(project, postId, me)
                _actionBanner.value = "Collaborative poem published to the feed!"
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not publish collaborative poem."
            }
        }
    }

    fun deleteCollabProject(projectId: String) {
        viewModelScope.launch {
            plusRepo.deleteCollabProject(projectId)
                .onSuccess { _actionBanner.value = "Project deleted." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete project." }
        }
    }

    fun adminSaveWeeklyAward(award: WeeklyAward) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.saveWeeklyAward(award, me)
                .onSuccess { _actionBanner.value = "Published ${award.category}: ${award.winnerName}!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not save award." }
        }
    }

    fun adminDeleteWeeklyAward(awardId: String) {
        viewModelScope.launch {
            plusRepo.deleteWeeklyAward(awardId)
                .onSuccess { _actionBanner.value = "Award removed." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not remove award." }
        }
    }

    fun createLiteraryEvent(
        title: String,
        description: String,
        eventType: String,
        dateLabel: String,
        dateMillis: Long,
        locationOrLink: String,
        announcement: String
    ) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.createLiteraryEvent(me, title, description, eventType, dateLabel, dateMillis, locationOrLink, announcement)
                .onSuccess { _actionBanner.value = "Literary event created!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not create event." }
        }
    }

    fun toggleEventRsvp(event: LiteraryEvent) {
        val me = activeUserOrFallback()
        viewModelScope.launch {
            plusRepo.toggleEventRsvp(event, me)
                .onSuccess { joined ->
                    _actionBanner.value = if (joined) "Registered for \"${event.title}\"! Reminder saved." else "Registration cancelled."
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update RSVP." }
        }
    }

    fun deleteLiteraryEvent(eventId: String) {
        viewModelScope.launch {
            plusRepo.deleteLiteraryEvent(eventId)
                .onSuccess { _actionBanner.value = "Event deleted." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete event." }
        }
    }

    fun translatePoem(poemText: String, targetLanguage: String) {
        if (poemText.isBlank()) {
            _translationState.value = AiUiState.Error("No poem text available to translate.")
            return
        }
        translationJob?.cancel()
        translationJob = viewModelScope.launch {
            _translationState.value = AiUiState.Loading
            try {
                var finalOutput = ""
                aiRepo.streamAssistance(AiTaskKind.TRANSLATE_POETRY, poemText, targetLanguage).collect { partial ->
                    finalOutput = partial
                    _translationState.value = AiUiState.Streaming(partial, AiTaskKind.TRANSLATE_POETRY)
                }
                if (finalOutput.isNotBlank()) {
                    _translationState.value = AiUiState.Success(finalOutput, AiTaskKind.TRANSLATE_POETRY)
                } else {
                    _translationState.value = AiUiState.Error("Translation returned empty. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _translationState.value = AiUiState.Error(e.localizedMessage ?: "Translation failed.")
            }
        }
    }

    fun resetTranslationState() {
        translationJob?.cancel()
        translationJob = null
        _translationState.value = AiUiState.Idle
    }

    // ==================== ANGEL AI NATIVE CHAT (ISOLATED FROM HUMAN CHATS) ====================

    private val _isAngelAiOpen = MutableStateFlow(false)
    val isAngelAiOpen: StateFlow<Boolean> = _isAngelAiOpen.asStateFlow()

    private val _isAngelAiGenerating = MutableStateFlow(false)
    val isAngelAiGenerating: StateFlow<Boolean> = _isAngelAiGenerating.asStateFlow()

    private val _angelAiStreamingText = MutableStateFlow("")
    val angelAiStreamingText: StateFlow<String> = _angelAiStreamingText.asStateFlow()

    private val _angelAiErrorMessage = MutableStateFlow<String?>(null)
    val angelAiErrorMessage: StateFlow<String?> = _angelAiErrorMessage.asStateFlow()

    private val _angelAiRetryTick = MutableStateFlow(0)
    private val _angelAiHiddenOverride = MutableStateFlow<Boolean?>(null)

    private var angelAiJob: Job? = null
    private var lastFailedUserPrompt: String? = null

    val angelAiConfig: StateFlow<AngelAiConfig> =
        _angelAiRetryTick
            .flatMapLatest { angelAiRepo.observeConfig() }
            .toSafeState(AngelAiConfig(), "angelAiConfig")

    val angelAiMeta: StateFlow<AngelAiChatMeta?> =
        _angelAiRetryTick
            .flatMapLatest { angelAiRepo.observeMeta() }
            .toSafeState(null, "angelAiMeta")

    val isAngelAiHiddenFromInbox: StateFlow<Boolean> =
        combine(_angelAiHiddenOverride, angelAiMeta) { override, meta ->
            override ?: (meta?.hiddenFromInbox == true)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val angelAiThreads: StateFlow<List<AngelAiThread>> =
        _angelAiRetryTick
            .flatMapLatest { angelAiRepo.observeThreads() }
            .toSafeState(emptyList(), "angelAiThreads")

    val angelAiMessages: StateFlow<List<AngelAiMessage>> =
        combine(
            _angelAiRetryTick,
            angelAiMeta
                .map { it?.activeThreadId?.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID } ?: ANGEL_AI_DEFAULT_THREAD_ID }
                .distinctUntilChanged()
        ) { _, threadId -> threadId }
            .flatMapLatest { threadId -> angelAiRepo.observeMessagesForThread(threadId) }
            .toSafeState(emptyList(), "angelAiMessages")

    val angelAiTodayUsage: StateFlow<AngelAiUsage?> =
        _angelAiRetryTick
            .flatMapLatest { angelAiRepo.observeTodayUsage() }
            .toSafeState(null, "angelAiTodayUsage")

    val founderAngelAiStats: StateFlow<List<AngelAiDailyStats>> =
        angelAiRepo.observeDailyStats(isAdmin).toSafeState(emptyList(), "founderAngelAiStats")

    val founderAngelAiErrors: StateFlow<List<AngelAiErrorLog>> =
        angelAiRepo.observeRecentErrors(isAdmin).toSafeState(emptyList(), "founderAngelAiErrors")

    fun retryAngelAiStreams() {
        _angelAiRetryTick.value += 1
    }

    fun openAngelAiChat() {
        _selectedConversationId.value = null
        _isAngelAiOpen.value = true
        _angelAiRetryTick.value += 1
        viewModelScope.launch {
            angelAiRepo.ensureConversationExists()
                .onFailure { err ->
                    _angelAiErrorMessage.value = err.localizedMessage ?: "Could not load ANGEL AI chat."
                }
            angelAiRepo.markRead()
        }
    }

    fun closeAngelAiChat() {
        _isAngelAiOpen.value = false
    }

    fun hideAngelAiFromInbox() {
        _angelAiHiddenOverride.value = true
        viewModelScope.launch {
            angelAiRepo.setHiddenFromInbox(true)
                .onSuccess {
                    _actionBanner.value = "Removed ANGEL AI from inbox. Tap the Angel button on the side anytime to chat."
                }
                .onFailure { err ->
                    _angelAiHiddenOverride.value = null
                    _actionBanner.value = err.localizedMessage ?: "Could not remove ANGEL AI from inbox."
                }
        }
    }

    fun markAngelAiRead() {
        viewModelScope.launch {
            angelAiRepo.markRead()
        }
    }

    fun sendAngelAiMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _isAngelAiGenerating.value) return
        val cfg = angelAiConfig.value
        if (!cfg.isAvailableForChat()) {
            _angelAiErrorMessage.value = cfg.availabilityNotice.ifBlank {
                "ANGEL AI is currently unavailable. Please check back soon!"
            }
            return
        }
        val used = angelAiTodayUsage.value?.messageCount ?: 0L
        if (cfg.dailyMessageLimit > 0L && used >= cfg.dailyMessageLimit) {
            _angelAiErrorMessage.value = "You reached today's limit (${cfg.dailyMessageLimit} messages). Please try again tomorrow!"
            return
        }

        val currentThreadId = angelAiMeta.value?.activeThreadId?.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID }
            ?: ANGEL_AI_DEFAULT_THREAD_ID
        val priorMessages = angelAiMessages.value.toList()
        val isFirst = priorMessages.isEmpty()
        _angelAiErrorMessage.value = null
        _angelAiHiddenOverride.value = false
        lastFailedUserPrompt = text

        angelAiJob?.cancel()
        angelAiJob = viewModelScope.launch {
            angelAiRepo.saveUserMessage(currentThreadId, text, isFirst)
                .onFailure { err ->
                    _angelAiErrorMessage.value = err.localizedMessage ?: "Could not send message."
                    return@launch
                }
            runAngelAiGeneration(
                threadId = currentThreadId,
                priorMessages = priorMessages,
                userPrompt = text,
                config = cfg,
                replaceMessageId = null,
                isRegeneration = false
            )
        }
    }

    fun regenerateAngelAiMessage(targetAiMsg: AngelAiMessage) {
        if (_isAngelAiGenerating.value) return
        val cfg = angelAiConfig.value
        if (!cfg.isAvailableForChat()) {
            _angelAiErrorMessage.value = "ANGEL AI is currently unavailable."
            return
        }
        val used = angelAiTodayUsage.value?.messageCount ?: 0L
        if (cfg.dailyMessageLimit > 0L && used >= cfg.dailyMessageLimit) {
            _angelAiErrorMessage.value = "Daily ANGEL AI limit reached."
            return
        }
        val allMsgs = angelAiMessages.value
        val targetIndex = allMsgs.indexOfFirst { it.id == targetAiMsg.id }
        if (targetIndex < 0) return
        val priorBeforeTarget = allMsgs.subList(0, targetIndex)
        val userTurnIndex = priorBeforeTarget.indexOfLast { !it.isFromAi() }
        if (userTurnIndex < 0) return
        val userPrompt = priorBeforeTarget[userTurnIndex].text
        val historyBeforeUser = priorBeforeTarget.subList(0, userTurnIndex)
        val threadId = targetAiMsg.threadId.ifBlank {
            angelAiMeta.value?.activeThreadId ?: ANGEL_AI_DEFAULT_THREAD_ID
        }
        _angelAiErrorMessage.value = null
        lastFailedUserPrompt = userPrompt

        angelAiJob?.cancel()
        angelAiJob = viewModelScope.launch {
            runAngelAiGeneration(
                threadId = threadId,
                priorMessages = historyBeforeUser,
                userPrompt = userPrompt,
                config = cfg,
                replaceMessageId = targetAiMsg.id,
                isRegeneration = true
            )
        }
    }

    fun retryLastAngelAiMessage() {
        val retryPrompt = lastFailedUserPrompt ?: angelAiMessages.value.lastOrNull { !it.isFromAi() }?.text ?: return
        if (_isAngelAiGenerating.value) return
        val cfg = angelAiConfig.value
        if (!cfg.isAvailableForChat()) return
        val allMsgs = angelAiMessages.value
        val lastUserIdx = allMsgs.indexOfLast { !it.isFromAi() && it.text.trim() == retryPrompt.trim() }
        val prior = if (lastUserIdx >= 0) allMsgs.subList(0, lastUserIdx) else allMsgs
        val threadId = angelAiMeta.value?.activeThreadId?.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID }
            ?: ANGEL_AI_DEFAULT_THREAD_ID
        _angelAiErrorMessage.value = null

        angelAiJob?.cancel()
        angelAiJob = viewModelScope.launch {
            runAngelAiGeneration(
                threadId = threadId,
                priorMessages = prior,
                userPrompt = retryPrompt,
                config = cfg,
                replaceMessageId = null,
                isRegeneration = false
            )
        }
    }

    private suspend fun runAngelAiGeneration(
        threadId: String,
        priorMessages: List<AngelAiMessage>,
        userPrompt: String,
        config: AngelAiConfig,
        replaceMessageId: String?,
        isRegeneration: Boolean
    ) {
        _isAngelAiGenerating.value = true
        _angelAiStreamingText.value = ""
        var finalModel = "gemini-4-hydrogen"
        var accumulated = ""
        try {
            angelAiRepo.streamChatReply(priorMessages, userPrompt, config).collect { event ->
                accumulated = event.accumulatedText
                finalModel = event.modelUsed
                _angelAiStreamingText.value = accumulated
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("Model returned an empty response.")
            }
            val markUnread = !_isAngelAiOpen.value
            angelAiRepo.saveAiMessage(
                threadId = threadId,
                text = accumulated,
                modelUsed = finalModel,
                markUnread = markUnread,
                replaceMessageId = replaceMessageId
            ).onFailure { err ->
                _angelAiErrorMessage.value = err.localizedMessage ?: "Reply could not be saved."
            }
            angelAiRepo.recordUsageAndStats(isRegeneration = isRegeneration, isError = false)
            lastFailedUserPrompt = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "ANGEL AI chat failed", e)
            val (errType, _) = sanitizeAiErrorForTelemetry(e)
            _angelAiErrorMessage.value = friendlyAngelAiErrorMessage(e)
            angelAiRepo.recordSanitizedError(e, finalModel)
            if (errType == "APP_CHECK_403") {
                _actionBanner.value = "ANGEL AI App Check verification failed (403)."
            }
        } finally {
            _isAngelAiGenerating.value = false
            _angelAiStreamingText.value = ""
        }
    }

    fun deleteAngelAiMessage(msg: AngelAiMessage) {
        viewModelScope.launch {
            val threadId = msg.threadId.ifBlank { angelAiMeta.value?.activeThreadId ?: ANGEL_AI_DEFAULT_THREAD_ID }
            val remaining = angelAiMessages.value.filter { it.id != msg.id }
            val preview = remaining.lastOrNull()?.text?.take(300).orEmpty()
            angelAiRepo.deleteMessage(threadId, msg.id, preview)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete message." }
        }
    }

    fun clearAngelAiConversation() {
        angelAiJob?.cancel()
        _isAngelAiGenerating.value = false
        _angelAiStreamingText.value = ""
        _angelAiErrorMessage.value = null
        val threadId = angelAiMeta.value?.activeThreadId?.ifBlank { ANGEL_AI_DEFAULT_THREAD_ID }
            ?: ANGEL_AI_DEFAULT_THREAD_ID
        viewModelScope.launch {
            angelAiRepo.clearThread(threadId)
                .onSuccess { _actionBanner.value = "ANGEL AI conversation cleared." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not clear conversation." }
        }
    }

    fun startNewAngelAiConversation() {
        angelAiJob?.cancel()
        _isAngelAiGenerating.value = false
        _angelAiStreamingText.value = ""
        _angelAiErrorMessage.value = null
        viewModelScope.launch {
            angelAiRepo.startNewThread()
                .onSuccess { _actionBanner.value = "Started a new chat with ANGEL AI." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not start a new chat." }
        }
    }

    fun switchAngelAiThread(thread: AngelAiThread) {
        angelAiJob?.cancel()
        _isAngelAiGenerating.value = false
        _angelAiStreamingText.value = ""
        _angelAiErrorMessage.value = null
        viewModelScope.launch {
            angelAiRepo.switchToThread(thread)
        }
    }

    fun deleteAngelAiThread(thread: AngelAiThread) {
        val others = angelAiThreads.value.filter { it.id != thread.id }
        val nextId = others.firstOrNull()?.id.orEmpty()
        viewModelScope.launch {
            angelAiRepo.deleteThread(thread.id, nextId)
                .onSuccess { _actionBanner.value = "Conversation removed from history." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete conversation." }
        }
    }

    fun adminSaveAngelAiConfig(config: AngelAiConfig) {
        if (!isAdmin) return
        viewModelScope.launch {
            angelAiRepo.adminSaveConfig(config)
                .onSuccess { _actionBanner.value = "ANGEL AI settings saved!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Failed to save ANGEL AI settings." }
        }
    }

    fun adminClearAngelAiErrors() {
        if (!isAdmin) return
        viewModelScope.launch {
            angelAiRepo.adminClearErrorLogs()
                .onSuccess { _actionBanner.value = "Error monitor cleared." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not clear error logs." }
        }
    }

    // --- 12-Seat Voice Pyramid ("Tatsulok") Competition Actions ---

    fun createPyramidRoom(
        title: String,
        category: String,
        roundDurationSec: Long,
        onCreated: (String) -> Unit
    ) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.createPyramidRoom(me, title, category, roundDurationSec)
                .onSuccess { roomId ->
                    _selectedPyramidRoomId.value = roomId
                    _actionBanner.value = "Voice Pyramid is LIVE! Seat #1 claimed."
                    onCreated(roomId)
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not create Voice Pyramid." }
        }
    }

    fun takePyramidSeat(roomId: String, seatNumber: Int, previousSeatNumber: Int? = null) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.takeSeat(roomId, seatNumber, me, previousSeatNumber)
                .onSuccess { _actionBanner.value = "You're now on Seat #$seatNumber!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Seat unavailable." }
        }
    }

    fun leavePyramidSeat(roomId: String, seatNumber: Int) {
        val repo = pyramidRepo ?: return
        viewModelScope.launch {
            repo.leaveSeat(roomId, seatNumber)
                .onSuccess { _actionBanner.value = "Left Seat #$seatNumber." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not leave seat." }
        }
    }

    fun updatePyramidMicState(roomId: String, seatNumber: Int, muted: Boolean, speaking: Boolean) {
        val repo = pyramidRepo ?: return
        viewModelScope.launch {
            repo.updateSeatMicState(roomId, seatNumber, muted, speaking)
        }
    }

    fun publishPyramidVoiceClip(roomId: String, seatNumber: Int, audioBase64: String, durationSec: Long) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.publishVoiceClip(roomId, seatNumber, me, audioBase64, durationSec)
                .onSuccess { _actionBanner.value = "Voice drop sent to Seat #$seatNumber!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send voice drop." }
        }
    }

    fun cheerPyramidSeat(room: PyramidRoom, seat: PyramidSeat, gift: PyramidCheerGift) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.cheerSeat(room, seat, me, gift)
                .onSuccess { _actionBanner.value = "Sent ${gift.emoji} +${gift.points} pts to ${seat.displayName}!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send cheer." }
        }
    }

    fun finishPyramidRound(room: PyramidRoom, seats: List<PyramidSeat>) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.finishRound(room, seats, me)
                .onSuccess { _actionBanner.value = "Round ${room.roundNumber} finished!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not finish round." }
        }
    }

    fun startNextPyramidRound(room: PyramidRoom, seats: List<PyramidSeat>) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.startNextRound(room, seats, me)
                .onSuccess { _actionBanner.value = "Round ${room.roundNumber + 1L} started!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not start next round." }
        }
    }

    fun adjustPyramidViewerCount(roomId: String, delta: Long) {
        val repo = pyramidRepo ?: return
        viewModelScope.launch { repo.adjustViewerCount(roomId, delta) }
    }

    fun setPyramidHostActive(roomId: String, active: Boolean) {
        val repo = pyramidRepo ?: return
        viewModelScope.launch { repo.setHostActive(roomId, active) }
    }

    fun endPyramidRoom(roomId: String) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.endPyramidRoom(roomId, me)
                .onSuccess { _actionBanner.value = "Voice Pyramid ended and removed from News Feed." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not end Voice Pyramid." }
        }
    }

    fun deletePyramidRoom(roomId: String) {
        val repo = pyramidRepo ?: return
        viewModelScope.launch {
            repo.deletePyramidRoom(roomId)
                .onSuccess { _actionBanner.value = "Voice Pyramid room deleted." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete room." }
        }
    }

    fun sendPyramidChat(roomId: String, text: String) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.sendChatMessage(roomId, me, text)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Message failed." }
        }
    }

    fun submitPyramidJoinRequest(roomId: String, preferredSeatNumber: Long = 0L) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.submitJoinRequest(roomId, me, preferredSeatNumber)
                .onSuccess { _actionBanner.value = "Join request sent! Waiting for Host / King approval." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send join request." }
        }
    }

    fun respondPyramidJoinRequest(
        roomId: String,
        request: PyramidJoinRequest,
        approved: Boolean,
        seats: List<PyramidSeat>
    ) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.respondJoinRequest(roomId, request, me, approved, seats)
                .onSuccess {
                    _actionBanner.value = if (approved) {
                        "${request.displayName} approved to enter the stage!"
                    } else {
                        "Request declined."
                    }
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update request." }
        }
    }

    fun inviteFriendToPyramid(room: PyramidRoom, friend: UserProfile) {
        val repo = pyramidRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.inviteFriendToPyramid(room, me, friend.userId)
                .onSuccess { _actionBanner.value = "Voice invite sent to ${friend.displayName}!" }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send invite." }
        }
    }

    // =========================================================================
    // Profile Pyramid Friends Connection (Customizable Pyramid + Group Chat)
    // =========================================================================
    val myProfilePyramidConfig: StateFlow<ProfilePyramidConfig> =
        (profilePyramidRepo?.observeConfig(currentUserId) ?: flowOf(ProfilePyramidConfig(ownerId = currentUserId)))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ProfilePyramidConfig(ownerId = currentUserId))

    // Placed after myProfilePyramidConfig, writersState, incomingFriendRequests, and sentFriendRequests
    // so every StateFlow passed to combine() is guaranteed non-null before launch executes.
    init {
        if (profilePyramidRepo != null && currentUserId.isNotBlank()) {
            viewModelScope.launch {
                val loadedFriendshipsFlow = friendsRepo.observeFriendships()
                    .map<List<Friendship>, List<Friendship>?> { it }
                    .catch { emit(null) }
                combine(
                    loadedFriendshipsFlow,
                    myProfilePyramidConfig,
                    writersState,
                    incomingFriendRequests,
                    sentFriendRequests
                ) { rawFriendships, cfg, writersUi, incomingReqs, sentReqs ->
                    if (rawFriendships == null || writersUi !is UiState.Success) return@combine null
                    val liveWriters = writersUi.data.associateBy { it.userId }
                    val augmentedWriters = LinkedHashMap<String, UserProfile>(liveWriters)
                    incomingReqs.forEach { r ->
                        if (r.fromUserId.isNotBlank() && r.fromUserId !in augmentedWriters) {
                            augmentedWriters[r.fromUserId] = UserProfile(
                                id = r.fromUserId,
                                userId = r.fromUserId,
                                username = r.fromUsername.ifBlank { "writer" },
                                displayName = r.fromName.ifBlank { "Writer" },
                                avatarKey = r.fromAvatarKey.ifBlank { "quill_navy" }
                            )
                        }
                    }
                    sentReqs.forEach { r ->
                        if (r.toUserId.isNotBlank() && r.toUserId !in augmentedWriters) {
                            augmentedWriters[r.toUserId] = UserProfile(
                                id = r.toUserId,
                                userId = r.toUserId,
                                username = r.toUsername.ifBlank { "writer" },
                                displayName = r.toName.ifBlank { "Writer" },
                                avatarKey = r.toAvatarKey.ifBlank { "quill_navy" }
                            )
                        }
                    }
                    rawFriendships.forEach { fr ->
                        val peerId = fr.userIds.firstOrNull { it != currentUserId }?.trim().orEmpty()
                        if (peerId.isNotBlank() && peerId !in augmentedWriters) {
                            val peerName = fr.userNames[peerId]?.trim().orEmpty().ifBlank { "ANGELRYN Friend" }
                            augmentedWriters[peerId] = UserProfile(
                                id = peerId,
                                userId = peerId,
                                username = peerName.lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "friend" },
                                displayName = peerName,
                                avatarKey = "quill_navy"
                            )
                        }
                    }
                    val actualIds = rawFriendships
                        .mapNotNull { fr -> fr.userIds.firstOrNull { it != currentUserId }?.trim() }
                        .filter { it.isNotBlank() && it != currentUserId }
                        .distinct()
                        .sorted()
                        .take(300)
                    val targetSummaries = buildConnectedFriendSummariesMap(
                        friendIds = actualIds,
                        writersById = augmentedWriters,
                        existingSummaries = cfg.connectedFriendSummaries,
                        excludeUserId = currentUserId,
                        maxCount = 200
                    )
                    if (cfg.ownerId == currentUserId &&
                        cfg.connectedFriendIds == actualIds &&
                        cfg.connectedFriendSummaries == targetSummaries
                    ) {
                        null
                    } else {
                        Triple(actualIds, augmentedWriters, cfg)
                    }
                }
                    .distinctUntilChanged()
                    .collect { syncPayload ->
                        if (syncPayload != null) {
                            val (actualIds, augmentedWriters, cfg) = syncPayload
                            profilePyramidRepo.syncConnectedFriends(
                                uid = currentUserId,
                                friendIds = actualIds,
                                writersById = augmentedWriters,
                                currentConfig = cfg
                            )
                        }
                    }
            }
        }
    }

    val myProfilePyramidMessages: StateFlow<List<ProfilePyramidMessage>> =
        combine(myProfilePyramidConfig, friendIds) { cfg, friends ->
            buildConnectedPyramidOwnerIds(
                primaryOwnerId = currentUserId,
                pinnedFriendIds = cfg.pinnedFriendIds,
                friendIds = friends,
                maxCount = 25
            )
        }
            .distinctUntilChanged()
            .flatMapLatest { targetOwnerIds ->
                if (targetOwnerIds.isEmpty() || profilePyramidRepo == null) flowOf(emptyList())
                else profilePyramidRepo.observeConnectionMessages(
                    primaryOwnerId = currentUserId,
                    connectedOwnerIds = targetOwnerIds.drop(1)
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _viewedPyramidOwnerId = MutableStateFlow<String?>(null)

    val viewedProfilePyramidConfig: StateFlow<ProfilePyramidConfig> =
        _viewedPyramidOwnerId.flatMapLatest { oid ->
            if (oid.isNullOrBlank() || profilePyramidRepo == null) flowOf(ProfilePyramidConfig(ownerId = oid.orEmpty()))
            else profilePyramidRepo.observeConfig(oid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ProfilePyramidConfig())

    val viewedProfilePyramidMessages: StateFlow<List<ProfilePyramidMessage>> =
        combine(_viewedPyramidOwnerId, viewedProfilePyramidConfig, friendIds) { oid, cfg, myFriends ->
            val targetOwner = oid?.trim().orEmpty()
            if (targetOwner.isBlank()) {
                emptyList()
            } else {
                val extraFriends = buildList {
                    addAll(cfg.connectedFriendIds)
                    if (targetOwner in myFriends && currentUserId.isNotBlank()) {
                        add(currentUserId)
                    }
                }
                buildConnectedPyramidOwnerIds(
                    primaryOwnerId = targetOwner,
                    pinnedFriendIds = cfg.pinnedFriendIds,
                    friendIds = extraFriends,
                    maxCount = 20
                )
            }
        }
            .distinctUntilChanged()
            .flatMapLatest { targetOwnerIds ->
                val primary = targetOwnerIds.firstOrNull().orEmpty()
                if (primary.isBlank() || profilePyramidRepo == null) flowOf(emptyList())
                else profilePyramidRepo.observeConnectionMessages(
                    primaryOwnerId = primary,
                    connectedOwnerIds = targetOwnerIds.drop(1)
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun selectProfilePyramidOwner(ownerId: String?) {
        _viewedPyramidOwnerId.value = ownerId?.takeIf { it.isNotBlank() }
    }

    fun saveMyProfilePyramidConfig(
        title: String,
        motto: String,
        ownerNote: String,
        layout: ProfilePyramidLayout,
        theme: ProfilePyramidTheme,
        pinnedFriendIds: List<String>,
        chatEnabled: Boolean
    ) {
        val repo = profilePyramidRepo ?: return
        viewModelScope.launch {
            val writersMap = (writersState.value as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
            val syncedIds = friendIds.value.filter { it.isNotBlank() && it != currentUserId }.sorted()
            val syncedSummaries = buildConnectedFriendSummariesMap(
                friendIds = syncedIds,
                writersById = writersMap,
                existingSummaries = myProfilePyramidConfig.value.connectedFriendSummaries,
                excludeUserId = currentUserId,
                maxCount = 200
            )
            repo.saveConfig(
                title = title,
                motto = motto,
                ownerNote = ownerNote,
                layout = layout,
                theme = theme,
                pinnedFriendIds = pinnedFriendIds,
                chatEnabled = chatEnabled,
                connectedFriendIds = syncedIds,
                connectedFriendSummaries = syncedSummaries
            )
                .onSuccess { _actionBanner.value = "Pyramid Connection saved!" }
                .onFailure { _actionBanner.value = friendlyAppErrorMessage(it, "Could not save Pyramid settings.") }
        }
    }

    fun sendProfilePyramidMessage(ownerId: String, text: String, replyToName: String = "") {
        val repo = profilePyramidRepo ?: return
        val me = (currentUserProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = currentUserEmail.substringBefore("@").ifBlank { "Writer" }
        )
        viewModelScope.launch {
            repo.sendMessage(ownerId, me, text, replyToName)
                .onFailure { _actionBanner.value = friendlyAppErrorMessage(it, "Could not send message.") }
        }
    }

    fun markProfilePyramidMessagesSeen(ownerId: String, messages: List<ProfilePyramidMessage>) {
        val repo = profilePyramidRepo ?: return
        if (messages.isEmpty()) return
        viewModelScope.launch {
            repo.markMessagesSeen(ownerId, messages)
        }
    }

    fun deleteProfilePyramidMessage(ownerId: String, message: ProfilePyramidMessage) {
        val repo = profilePyramidRepo ?: return
        viewModelScope.launch {
            repo.deleteMessage(ownerId, message)
                .onFailure { _actionBanner.value = friendlyAppErrorMessage(it, "Could not delete message.") }
        }
    }

    fun deleteProfilePyramidMessage(ownerId: String, messageId: String) {
        val repo = profilePyramidRepo ?: return
        viewModelScope.launch {
            repo.deleteMessage(ownerId, messageId)
                .onFailure { _actionBanner.value = friendlyAppErrorMessage(it, "Could not delete message.") }
        }
    }

    // =========================================================================
    // Shadow Cyber Command (Founder-Only Defensive Security Intelligence Center)
    // =========================================================================
    val cyberSecurityEvents: StateFlow<List<CyberSecurityEvent>> =
        (if (isAdmin && shadowCyberRepo != null) shadowCyberRepo.observeSecurityEvents() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cyberBlackBoxEntries: StateFlow<List<CyberBlackBoxEntry>> =
        (if (isAdmin && shadowCyberRepo != null) shadowCyberRepo.observeBlackBox() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cyberCommandHistory: StateFlow<List<CyberCommandLogEntry>> =
        (if (isAdmin && shadowCyberRepo != null) shadowCyberRepo.observeCommandHistory() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _cyberDiagnosticReport = MutableStateFlow<CyberDiagnosticReport?>(null)
    val cyberDiagnosticReport: StateFlow<CyberDiagnosticReport?> = _cyberDiagnosticReport.asStateFlow()

    private val _cyberDiagnosticRunning = MutableStateFlow(false)
    val cyberDiagnosticRunning: StateFlow<Boolean> = _cyberDiagnosticRunning.asStateFlow()

    fun runShadowCyberDiagnostics() {
        if (!isAdmin) return
        val repo = shadowCyberRepo ?: return
        if (_cyberDiagnosticRunning.value) return
        viewModelScope.launch {
            _cyberDiagnosticRunning.value = true
            try {
                _cyberDiagnosticReport.value = repo.runLiveDiagnostic(
                    users = adminAllUsers.value,
                    posts = adminAllPosts.value,
                    books = adminAllBooks.value,
                    angelAiErrors = founderAngelAiErrors.value
                )
            } finally {
                _cyberDiagnosticRunning.value = false
            }
        }
    }

    fun reviewShadowCyberEvent(eventId: String, newStatus: String, note: String) {
        if (!isAdmin) return
        val repo = shadowCyberRepo ?: return
        viewModelScope.launch {
            repo.reviewSecurityEvent(eventId, newStatus, note)
                .onSuccess { _actionBanner.value = "Security event marked $newStatus." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update event." }
        }
    }

    fun logShadowCyberEvent(
        title: String,
        eventType: String,
        service: String,
        risk: CyberRiskLevel,
        reason: String,
        targetUserRef: String = "",
        simulated: Boolean = false
    ) {
        if (!isAdmin) return
        val repo = shadowCyberRepo ?: return
        viewModelScope.launch {
            repo.logSecurityEvent(title, eventType, service, risk, reason, targetUserRef, simulated)
                .onSuccess {
                    _actionBanner.value = if (simulated) "[TEST MODE] Simulation logged." else "Flagged to Threat Timeline."
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not log security event." }
        }
    }

    fun recordShadowCyberCommand(
        action: String,
        target: String,
        result: String,
        simulated: Boolean = false
    ) {
        if (!isAdmin) return
        val repo = shadowCyberRepo ?: return
        viewModelScope.launch {
            repo.recordCommandAction(action, target, result, simulated)
        }
    }

    // =========================================================================
    // Merlita AI — "Guess the Impostor" inside Profile Pyramid Connection
    // =========================================================================
    private val _selectedImpostorGameId = MutableStateFlow<String?>(null)
    val selectedImpostorGameId: StateFlow<String?> = _selectedImpostorGameId.asStateFlow()

    val myImpostorGames: StateFlow<List<ImpostorGameRoom>> =
        (merlitaImpostorRepo?.observeActiveGames(currentUserId) ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val viewedImpostorGames: StateFlow<List<ImpostorGameRoom>> =
        _viewedPyramidOwnerId.flatMapLatest { oid ->
            if (oid.isNullOrBlank() || merlitaImpostorRepo == null) flowOf(emptyList())
            else merlitaImpostorRepo.observeActiveGames(oid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myImpostorMessages: StateFlow<List<ImpostorGameMessage>> =
        combine(_selectedImpostorGameId, myImpostorGames) { sel, games ->
            sel?.takeIf { id -> games.any { it.id == id } } ?: games.firstOrNull()?.id
        }.flatMapLatest { gid ->
            if (gid.isNullOrBlank() || merlitaImpostorRepo == null) flowOf(emptyList())
            else merlitaImpostorRepo.observeGameMessages(currentUserId, gid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val viewedImpostorMessages: StateFlow<List<ImpostorGameMessage>> =
        combine(_viewedPyramidOwnerId, _selectedImpostorGameId, viewedImpostorGames) { oid, sel, games ->
            val gid = sel?.takeIf { id -> games.any { it.id == id } } ?: games.firstOrNull()?.id
            oid to gid
        }.flatMapLatest { (oid, gid) ->
            if (oid.isNullOrBlank() || gid.isNullOrBlank() || merlitaImpostorRepo == null) flowOf(emptyList())
            else merlitaImpostorRepo.observeGameMessages(oid, gid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _impostorBusy = MutableStateFlow(false)
    val impostorBusy: StateFlow<Boolean> = _impostorBusy.asStateFlow()

    private val _impostorError = MutableStateFlow<String?>(null)
    val impostorError: StateFlow<String?> = _impostorError.asStateFlow()

    fun clearImpostorError() {
        _impostorError.value = null
    }

    fun selectImpostorGame(gameId: String?) {
        _selectedImpostorGameId.value = gameId
        _impostorError.value = null
    }

    fun startImpostorGame(
        ownerId: String,
        invitedFriends: List<UserProfile>,
        topicHint: String,
        durationMinutes: Int = com.example.data.DEFAULT_IMPOSTOR_DURATION_MIN
    ) {
        val repo = merlitaImpostorRepo ?: return
        val me = (currentUserProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = currentUserEmail.substringBefore("@").ifBlank { "Host" }
        )
        viewModelScope.launch {
            _impostorBusy.value = true
            _impostorError.value = null
            repo.createLobby(ownerId, me, invitedFriends, topicHint, durationMinutes)
                .onSuccess { newId ->
                    _selectedImpostorGameId.value = newId
                    _actionBanner.value = "Pyramid Impostor Lobby created (${com.example.data.clampImpostorDurationMinutes(durationMinutes)}m)! Waiting for friends to Accept (3+ players)."
                }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not create Impostor lobby."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
            _impostorBusy.value = false
        }
    }

    fun acceptImpostorInvite(ownerId: String, game: ImpostorGameRoom) {
        val repo = merlitaImpostorRepo ?: return
        viewModelScope.launch {
            _impostorBusy.value = true
            _impostorError.value = null
            repo.acceptInvite(ownerId, game)
                .onSuccess { _actionBanner.value = "You joined the Pyramid Impostor lobby!" }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not join lobby."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
            _impostorBusy.value = false
        }
    }

    fun startImpostorRound(
        ownerId: String,
        game: ImpostorGameRoom,
        topicHint: String = game.topic,
        durationMinutes: Int = game.clampedDurationMinutes()
    ) {
        val repo = merlitaImpostorRepo ?: return
        viewModelScope.launch {
            _impostorBusy.value = true
            _impostorError.value = null
            _actionBanner.value = "Merlita AI is preparing easy secret words..."
            repo.startRound(ownerId, game, topicHint, durationMinutes)
                .onSuccess { _actionBanner.value = "Round started (${com.example.data.clampImpostorDurationMinutes(durationMinutes)}m)! Write your Note Card clue." }
                .onFailure {
                    val msg = it.localizedMessage ?: "Merlita AI couldn't start the round. Please retry."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
            _impostorBusy.value = false
        }
    }

    fun submitImpostorNoteCard(ownerId: String, game: ImpostorGameRoom, noteText: String) {
        val repo = merlitaImpostorRepo ?: return
        viewModelScope.launch {
            _impostorBusy.value = true
            _impostorError.value = null
            repo.submitNoteCard(ownerId, game, noteText)
                .onSuccess { leaked ->
                    _actionBanner.value = if (leaked) {
                        "Note card placed — warning: you wrote your secret word directly! Merlita AI will notice."
                    } else {
                        "Note card placed! Tap Done when everyone is ready."
                    }
                }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not submit note card."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
            _impostorBusy.value = false
        }
    }

    fun finishImpostorCluePhase(ownerId: String, game: ImpostorGameRoom) {
        val repo = merlitaImpostorRepo ?: return
        viewModelScope.launch {
            _impostorBusy.value = true
            _impostorError.value = null
            _actionBanner.value = "Merlita AI is analyzing all submitted Note Cards..."
            repo.finishCluePhaseEarly(ownerId, game)
                .onSuccess { _actionBanner.value = "Cards revealed! Read Merlita AI's note & vote the Impostor." }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not finish Note Card phase."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
            _impostorBusy.value = false
        }
    }

    fun judgeImpostorWithMerlita(ownerId: String, game: ImpostorGameRoom) {
        val repo = merlitaImpostorRepo ?: return
        viewModelScope.launch {
            _impostorBusy.value = true
            _impostorError.value = null
            _actionBanner.value = "Merlita AI is deciding the official winner..."
            repo.judgeWithMerlitaNow(ownerId, game)
                .onSuccess { _actionBanner.value = "Merlita AI announced the winner!" }
                .onFailure {
                    val msg = it.localizedMessage ?: "Merlita AI couldn't finalize verdict right now."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
            _impostorBusy.value = false
        }
    }

    fun stopImpostorGame(ownerId: String, game: ImpostorGameRoom) {
        val repo = merlitaImpostorRepo ?: return
        viewModelScope.launch {
            _impostorBusy.value = true
            _impostorError.value = null
            repo.stopGame(ownerId, game)
                .onSuccess { _actionBanner.value = "Game stopped by host." }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not stop game."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
            _impostorBusy.value = false
        }
    }

    fun voteImpostor(ownerId: String, game: ImpostorGameRoom, suspectId: String) {
        val repo = merlitaImpostorRepo ?: return
        viewModelScope.launch {
            repo.castVote(ownerId, game, suspectId)
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not cast vote."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
        }
    }

    fun leaveImpostorGame(ownerId: String, game: ImpostorGameRoom) {
        val repo = merlitaImpostorRepo ?: return
        viewModelScope.launch {
            repo.leaveGame(ownerId, game)
                .onSuccess { _actionBanner.value = "You left the Impostor room." }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not leave game."
                    _impostorError.value = msg
                    _actionBanner.value = msg
                }
        }
    }

    fun sendImpostorClueMessage(ownerId: String, game: ImpostorGameRoom, text: String) {
        val repo = merlitaImpostorRepo ?: return
        val me = (currentUserProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = currentUserEmail.substringBefore("@").ifBlank { "Player" }
        )
        viewModelScope.launch {
            repo.sendClueMessage(ownerId, game, me, text)
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not send clue." }
        }
    }

    // =========================================================================
    // Pyramid 2D Kahoot Quiz Race (AI 50Q, File/Link->AI, Custom 100+, Ranking)
    // =========================================================================
    private val _deepLinkedQuizRoomId = MutableStateFlow<String?>(null)
    private val _selectedQuizRoomId = MutableStateFlow<String?>(null)
    val selectedQuizRoomId: StateFlow<String?> = _selectedQuizRoomId.asStateFlow()

    private val _quizAiDraftQuestions = MutableStateFlow<List<PyramidQuizQuestion>>(emptyList())
    val quizAiDraftQuestions: StateFlow<List<PyramidQuizQuestion>> = _quizAiDraftQuestions.asStateFlow()

    private val _quizBusy = MutableStateFlow(false)
    val quizBusy: StateFlow<Boolean> = _quizBusy.asStateFlow()

    private val _quizError = MutableStateFlow<String?>(null)
    val quizError: StateFlow<String?> = _quizError.asStateFlow()

    val pyramidQuizRooms: StateFlow<List<PyramidQuizRoom>> =
        _deepLinkedQuizRoomId.flatMapLatest { linkedId ->
            pyramidQuizRepo?.observeAccessibleQuizRooms(currentUserId, linkedId) ?: flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedQuizQuestions: StateFlow<List<PyramidQuizQuestion>> =
        _selectedQuizRoomId.flatMapLatest { rid ->
            if (rid.isNullOrBlank() || pyramidQuizRepo == null) flowOf(emptyList())
            else pyramidQuizRepo.observeQuestionSet(rid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val selectedQuizPlayers: StateFlow<List<PyramidQuizPlayer>> =
        _selectedQuizRoomId.flatMapLatest { rid ->
            if (rid.isNullOrBlank() || pyramidQuizRepo == null) flowOf(emptyList())
            else pyramidQuizRepo.observePlayers(rid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearQuizError() {
        _quizError.value = null
    }

    fun clearQuizDraftQuestions() {
        _quizAiDraftQuestions.value = emptyList()
    }

    fun selectQuizRoom(roomId: String?) {
        _selectedQuizRoomId.value = roomId
        _quizError.value = null
    }

    fun openDeepLinkedQuizRoom(roomId: String) {
        val clean = extractQuizRoomIdFromInput(roomId) ?: roomId.trim()
        if (clean.isBlank()) {
            _quizError.value = "Enter a valid Quiz Room ID or invite link."
            _actionBanner.value = "Enter a valid Quiz Room ID or invite link."
            return
        }
        _deepLinkedQuizRoomId.value = clean
        _selectedQuizRoomId.value = clean
        _quizError.value = null
        val repo = pyramidQuizRepo ?: return
        viewModelScope.launch {
            repo.fetchRoomById(clean).onSuccess { room ->
                if (room == null) {
                    val msg = "Quiz Room \"$clean\" was not found or has ended."
                    _quizError.value = msg
                    _actionBanner.value = msg
                }
            }.onFailure {
                val msg = it.localizedMessage ?: "Could not open Quiz Room \"$clean\"."
                _quizError.value = msg
                _actionBanner.value = msg
            }
        }
    }

    fun generateAiQuizQuestions(
        topic: String,
        count: Int,
        format: QuizGenerationFormat,
        sourceUrlOrNotes: String = "",
        pickedUri: Uri? = null,
        context: Context? = null
    ) {
        val repo = pyramidQuizRepo ?: return
        viewModelScope.launch {
            _quizBusy.value = true
            _quizError.value = null
            _actionBanner.value = "AI is generating quiz questions..."
            repo.generateAiQuiz(topic, count, format, sourceUrlOrNotes, pickedUri, context)
                .onSuccess { list ->
                    _quizAiDraftQuestions.value = list
                    _actionBanner.value = "AI built ${list.size} quiz questions!"
                }
                .onFailure {
                    val msg = it.localizedMessage ?: "AI could not generate the quiz right now."
                    _quizError.value = msg
                    _actionBanner.value = msg
                }
            _quizBusy.value = false
        }
    }

    fun launchQuizRoom(
        ownerId: String,
        hostNickname: String,
        hostAnimal: QuizAnimal,
        title: String,
        topic: String,
        sourceType: QuizSourceType,
        inviteAllFriends: Boolean,
        invitedFriends: List<UserProfile>,
        eliminateOnWrong: Boolean,
        secondsPerQuestion: Int,
        questions: List<PyramidQuizQuestion>
    ) {
        val repo = pyramidQuizRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            _quizBusy.value = true
            _quizError.value = null
            repo.createQuizRoom(
                ownerId = ownerId,
                host = me,
                hostNickname = hostNickname,
                hostAnimal = hostAnimal,
                title = title,
                topic = topic,
                sourceType = sourceType,
                inviteAllFriends = inviteAllFriends,
                invitedFriends = invitedFriends,
                eliminateOnWrong = eliminateOnWrong,
                secondsPerQuestion = secondsPerQuestion,
                questions = questions
            ).onSuccess { newId ->
                _selectedQuizRoomId.value = newId
                _quizAiDraftQuestions.value = emptyList()
                _actionBanner.value = "2D Quiz Room launched! Friends invited & invite link ready."
            }.onFailure {
                val msg = it.localizedMessage ?: "Could not launch quiz room."
                _quizError.value = msg
                _actionBanner.value = msg
            }
            _quizBusy.value = false
        }
    }

    fun joinOrUpdateQuizRacer(room: PyramidQuizRoom, nickname: String, animal: QuizAnimal) {
        val repo = pyramidQuizRepo ?: return
        val me = activeUserOrFallback()
        viewModelScope.launch {
            repo.joinOrUpdateRacer(room, me, nickname, animal)
                .onSuccess { _actionBanner.value = "${animal.badgeEmoji} ${nickname.ifBlank { me.displayName }} is on the 2D track!" }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not join quiz race."
                    _quizError.value = msg
                    _actionBanner.value = msg
                }
        }
    }

    fun startQuizRace(room: PyramidQuizRoom) {
        val repo = pyramidQuizRepo ?: return
        viewModelScope.launch {
            repo.startQuizRace(room)
                .onSuccess { _actionBanner.value = "Quiz Race Started! Answer fast for bonus points!" }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not start race."
                    _quizError.value = msg
                    _actionBanner.value = msg
                }
        }
    }

    fun submitQuizAnswer(
        room: PyramidQuizRoom,
        player: PyramidQuizPlayer,
        question: PyramidQuizQuestion,
        chosenOptionIndex: Int?,
        typedAnswer: String?
    ) {
        val repo = pyramidQuizRepo ?: return
        viewModelScope.launch {
            repo.submitPlayerAnswer(room, player, question, chosenOptionIndex, typedAnswer)
                .onSuccess { correct ->
                    _actionBanner.value = if (correct) "Correct answer! Your 2D racer surged ahead!"
                    else if (room.eliminateOnWrong) "Wrong answer — Eliminated! Your score remains visible on the dashboard."
                    else "Wrong answer! Get ready for the next question."
                }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not submit answer."
                    _quizError.value = msg
                    _actionBanner.value = msg
                }
        }
    }

    fun startQuestionRankingPhase(room: PyramidQuizRoom) {
        val repo = pyramidQuizRepo ?: return
        viewModelScope.launch {
            repo.startQuestionRankingPhase(room)
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not open round ranking."
                    _quizError.value = msg
                    _actionBanner.value = msg
                }
        }
    }

    fun advanceOrFinishQuiz(
        room: PyramidQuizRoom,
        rankedPlayers: List<PyramidQuizPlayer>,
        forceFinish: Boolean = false
    ) {
        val repo = pyramidQuizRepo ?: return
        viewModelScope.launch {
            repo.advanceOrFinishQuiz(room, rankedPlayers, forceFinish)
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not advance quiz."
                    _quizError.value = msg
                    _actionBanner.value = msg
                }
        }
    }

    fun shareQuizToGroupChat(conversation: Conversation, room: PyramidQuizRoom) {
        val msgText = formatQuizShareMessage(
            roomId = room.id,
            title = room.title,
            topic = room.topic,
            questionCount = room.questionCount.toInt()
        )
        sendMessage(conversation = conversation, text = msgText)
        _actionBanner.value = "Quiz Room ID & invite link shared to \"${conversation.groupName.ifBlank { "Chat" }}\"!"
    }

    fun shareQuizInviteToPublicFeed(room: PyramidQuizRoom) {
        val (postTitle, postBody, tags) = buildQuizInviteFeedPost(room)
        createPost(
            postType = PostType.THOUGHT,
            category = "General Knowledge",
            title = postTitle,
            body = postBody,
            hashtags = tags,
            visibility = "PUBLIC"
        )
        _actionBanner.value = "Quiz Room ID & invite posted to News Feed!"
    }

    fun shareQuizScoresToGroupChat(
        conversation: Conversation,
        room: PyramidQuizRoom,
        rankedPlayers: List<PyramidQuizPlayer>
    ) {
        val msgText = buildQuizGroupScoreShareMessage(room, rankedPlayers)
        sendMessage(conversation = conversation, text = msgText)
        _actionBanner.value = "Quiz scores shared to \"${conversation.groupName.ifBlank { "Group Chat" }}\"!"
    }

    fun shareQuizResultToPublicFeed(room: PyramidQuizRoom, rankedPlayers: List<PyramidQuizPlayer>) {
        val (postTitle, postBody) = buildQuizFeedSummaryPost(room, rankedPlayers)
        createPost(
            postType = PostType.THOUGHT,
            category = "General Knowledge",
            title = postTitle,
            body = postBody,
            hashtags = listOf("#PyramidQuiz", "#ANGELRYN", "#QuizRace"),
            visibility = "PUBLIC"
        )
        viewModelScope.launch {
            pyramidQuizRepo?.markFeedShared(room.id)
        }
        _actionBanner.value = "Quiz results shared publicly to News Feed!"
    }

    fun deleteQuizRoom(room: PyramidQuizRoom) {
        val repo = pyramidQuizRepo ?: return
        viewModelScope.launch {
            repo.deleteQuizRoom(room.id)
                .onSuccess {
                    if (_selectedQuizRoomId.value == room.id) _selectedQuizRoomId.value = null
                    _actionBanner.value = "Quiz room deleted."
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not delete quiz room." }
        }
    }

    // =========================================================================
    // Wilma AI — Calm, Non-Pushy Search Helper (`@Wilma AI` in Search bars)
    // =========================================================================
    private val _wilmaUiState = MutableStateFlow<WilmaSearchUiState>(WilmaSearchUiState.Idle)
    val wilmaUiState: StateFlow<WilmaSearchUiState> = _wilmaUiState.asStateFlow()
    private var wilmaJob: Job? = null

    fun askWilmaSearch(query: String, catalogSummary: String) {
        val repo = wilmaSearchRepo ?: return
        val displayQuery = com.example.data.stripWilmaMention(query).ifBlank { "Explore ANGELRYN" }
        wilmaJob?.cancel()
        wilmaJob = viewModelScope.launch {
            _wilmaUiState.value = WilmaSearchUiState.Loading(displayQuery)
            try {
                var finalText = ""
                repo.streamSearchHelp(query, catalogSummary).collect { streamed ->
                    finalText = streamed
                    _wilmaUiState.value = WilmaSearchUiState.Streaming(displayQuery, streamed)
                }
                _wilmaUiState.value = WilmaSearchUiState.Success(displayQuery, finalText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _wilmaUiState.value = WilmaSearchUiState.Error(
                    displayQuery,
                    friendlyAngelAiErrorMessage(e).ifBlank { "Wilma AI couldn't respond right now. Please try again." }
                )
            }
        }
    }

    fun dismissWilma() {
        wilmaJob?.cancel()
        _wilmaUiState.value = WilmaSearchUiState.Idle
    }

    // =========================================================================
    // Limited Staff Desk & Account Recovery / Deactivation
    // =========================================================================
    val myStaffRole: StateFlow<PanelStaffMember?> =
        (staffRecoveryRepo?.observeMyStaffStatus(currentUserId) ?: flowOf(null))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val panelStaffMembers: StateFlow<List<PanelStaffMember>> =
        (if (isAdmin && staffRecoveryRepo != null) staffRecoveryRepo.observeStaffMembers() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recoveryInquiries: StateFlow<List<AccountRecoveryInquiry>> =
        combine(myStaffRole, flowOf(isAdmin)) { staff, admin -> admin || (staff?.active == true) }
            .flatMapLatest { allowed ->
                if (allowed && staffRecoveryRepo != null) staffRecoveryRepo.observeAllInquiries()
                else flowOf(emptyList())
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myRecoveryInquiries: StateFlow<List<AccountRecoveryInquiry>> =
        (staffRecoveryRepo?.observeMyInquiries(currentUserId) ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun invitePanelStaff(targetUser: UserProfile) {
        if (!isAdmin) return
        val repo = staffRecoveryRepo ?: return
        viewModelScope.launch {
            repo.inviteStaff(targetUser)
                .onSuccess { _actionBanner.value = "${targetUser.displayName} invited as limited Staff." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not invite staff." }
        }
    }

    fun removePanelStaff(userId: String) {
        if (!isAdmin) return
        val repo = staffRecoveryRepo ?: return
        viewModelScope.launch {
            repo.removeStaff(userId)
                .onSuccess { _actionBanner.value = "Staff access removed." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not remove staff." }
        }
    }

    fun submitAccountInquiry(inquiryType: String, details: String, proofNote: String) {
        val repo = staffRecoveryRepo ?: return
        val me = (currentUserProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = currentUserEmail.substringBefore("@").ifBlank { "Writer" }
        )
        viewModelScope.launch {
            repo.submitUserInquiry(me, inquiryType, details, proofNote)
                .onSuccess { _actionBanner.value = "Inquiry submitted! Staff & Founder will review it." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not submit inquiry." }
        }
    }

    fun staffReplyInquiry(inquiryId: String, staffName: String, reply: String, escalate: Boolean) {
        val repo = staffRecoveryRepo ?: return
        viewModelScope.launch {
            repo.staffReplyAndEscalate(inquiryId, staffName, reply, escalate)
                .onSuccess {
                    _actionBanner.value = if (escalate) "Verified & forwarded to Founder!" else "Reply sent to user."
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not update inquiry." }
        }
    }

    fun founderRestoreUserAccount(inquiry: AccountRecoveryInquiry, note: String) {
        if (!isAdmin) return
        val repo = staffRecoveryRepo ?: return
        viewModelScope.launch {
            repo.founderRestoreAccount(inquiry, note)
                .onSuccess {
                    _actionBanner.value = "Account restored for ${inquiry.displayName}!"
                    shadowCyberRepo?.recordCommandAction("RESTORE_ACCOUNT", inquiry.userId, "RESTORED", false)
                }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not restore account." }
        }
    }

    fun founderCloseInquiry(inquiryId: String, note: String) {
        if (!isAdmin) return
        val repo = staffRecoveryRepo ?: return
        viewModelScope.launch {
            repo.founderCloseInquiry(inquiryId, note)
                .onSuccess { _actionBanner.value = "Inquiry closed." }
                .onFailure { _actionBanner.value = it.localizedMessage ?: "Could not close inquiry." }
        }
    }

    fun deactivateMyAccount(
        isDeleteRequest: Boolean,
        reason: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val repo = staffRecoveryRepo ?: run {
            onResult(Result.failure(IllegalStateException("Account service is not ready.")))
            return
        }
        val me = (currentUserProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = currentUserEmail.substringBefore("@").ifBlank { "Writer" }
        )
        viewModelScope.launch {
            val res = repo.deactivateMyAccount(me, isDeleteRequest, reason)
            res.onSuccess {
                _actionBanner.value = if (isDeleteRequest) {
                    "Deletion request verified & sent! Your account is hidden until Founder review."
                } else {
                    "Account deactivated & hidden. You can reactivate anytime from Settings after verifying."
                }
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not update account status."
            }
            onResult(res)
        }
    }

    fun reactivateMyAccount(onResult: (Result<Unit>) -> Unit = {}) {
        val repo = staffRecoveryRepo ?: run {
            onResult(Result.failure(IllegalStateException("Account service is not ready.")))
            return
        }
        val me = (currentUserProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = currentUserEmail.substringBefore("@").ifBlank { "Writer" }
        )
        viewModelScope.launch {
            val res = repo.reactivateMyAccount(me)
            res.onSuccess {
                _actionBanner.value = "Welcome back! Your account is active and visible again."
            }.onFailure {
                _actionBanner.value = it.localizedMessage ?: "Could not reactivate account."
            }
            onResult(res)
        }
    }

    private companion object {
        const val TAG = "AngelrynVM"
    }
}
