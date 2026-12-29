package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.APP_TAGLINE
import com.example.data.AiPoetryAssistantRepository
import com.example.data.AngelAiChatRepository
import com.example.data.Book
import com.example.data.Challenge
import com.example.data.Conversation
import com.example.data.FOUNDER_USERNAME
import com.example.data.FriendStatus
import com.example.data.FriendsRepository
import com.example.data.HelpSupportRepository
import com.example.data.LiteratureRepository
import com.example.data.LiveBattleRepository
import com.example.data.LiveRoomStatus
import com.example.data.MessengerRepository
import com.example.data.NglAndVerificationRepository
import com.example.data.NotificationType
import com.example.data.Post
import com.example.data.PostType
import com.example.data.SocialFeedRepository
import com.example.data.StoryGroup
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerifiedBadgeTier
import com.example.data.canUserView
import com.example.data.groupStoriesByAuthor
import com.example.data.isActiveNow
import com.example.data.isFounderAdminEmail
import com.example.firebase.configureAppCheck
import com.example.ui.components.BlueVerifiedInfoDialog
import com.example.ui.components.CircularMessengerIcon
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.FounderOfficialBadgeDialog
import com.example.ui.components.PostComposerSheet
import com.example.ui.components.PostReactionsBottomSheet
import com.example.ui.components.ReportDialog
import com.example.ui.components.RepostPostDialog
import com.example.ui.screens.AiPoetryStudioScreen
import com.example.ui.screens.AngelrynHubBottomSheet
import com.example.ui.screens.AngelrynLogoEmblem
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookshelfScreen
import com.example.ui.screens.ChallengesScreen
import com.example.ui.screens.DeveloperProfileScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FounderControlPanelScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GlobalSearchDialog
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.LiveBattleScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NeedHelpAndSupportScreen
import com.example.ui.screens.NglInboxScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PoemReaderDialog
import com.example.ui.screens.PoetryLibraryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.QuizGameScreen
import com.example.ui.screens.QuoteStudioScreen
import com.example.ui.screens.SendAnonymousMessageDialog
import com.example.ui.screens.VerificationCenterScreen
import com.example.ui.screens.VideoHubScreen
import com.example.ui.screens.WriterPortfolioDialog
import com.example.ui.theme.AngelrynTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.RosePoetry
import com.example.viewmodel.AngelrynViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ROUTE_HOME = "home"
const val ROUTE_DISCOVER = "discover"
const val ROUTE_POETRY = "poetry"
const val ROUTE_BOOKS = "books"
const val ROUTE_VIDEOS = "videos"
const val ROUTE_LIVE = "live"
const val ROUTE_CHALLENGES = "challenges"
const val ROUTE_QUOTE_STUDIO = "quote_studio"
const val ROUTE_FRIENDS = "friends"
const val ROUTE_NOTIFICATIONS = "notifications"
const val ROUTE_MESSAGES = "messages"
const val ROUTE_PROFILE = "profile"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_NEED_HELP = "need_help"
const val ROUTE_AI_STUDIO = "ai_studio"
const val ROUTE_QUIZ = "quiz"
const val ROUTE_ADMIN = "admin"
const val ROUTE_DEVELOPER_PROFILE = "developer_profile"
const val ROUTE_NGL = "ngl"
const val ROUTE_VERIFICATION = "verification"
const val ROUTE_VOICE = "voice"
const val ROUTE_EVENTS = "events"
const val ROUTE_COLLAB = "collab"
const val ROUTE_COLLECTIONS = "collections"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_MEMORIES = "memories"
const val ROUTE_STAFF_DESK = "staff_desk"
const val ROUTE_PRIVATE_NOTES = "private_notes"

private data class ReportTarget(
    val targetType: String,
    val targetId: String,
    val targetOwnerId: String,
    val label: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)
        setContent {
            AngelrynTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sessionUnlockedUid by rememberSaveable { mutableStateOf<String?>(null) }
    var highlightedSwitchUid by rememberSaveable { mutableStateOf<String?>(null) }
    var isSigningOut by remember { mutableStateOf(false) }

    val user = currentUser
    if (isSigningOut || user == null || sessionUnlockedUid != user.uid) {
        AuthScreen(
            currentFirebaseUser = if (isSigningOut) null else user,
            highlightedSwitchUid = highlightedSwitchUid,
            onAuthUnlocked = { unlockedUid ->
                highlightedSwitchUid = null
                sessionUnlockedUid = unlockedUid
            }
        )
        return
    }

    val uid = user.uid
    key(uid) {
        val vm: AngelrynViewModel = viewModel(
            key = uid,
            factory = viewModelFactory {
                initializer {
                    val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    AngelrynViewModel(
                        socialRepo = SocialFeedRepository(db),
                        litRepo = LiteratureRepository(db),
                        friendsRepo = FriendsRepository(db),
                        liveRepo = LiveBattleRepository(db),
                        nglRepo = NglAndVerificationRepository(db),
                        messengerRepo = MessengerRepository(db),
                        aiRepo = AiPoetryAssistantRepository(),
                        helpRepo = HelpSupportRepository(db),
                        plusRepo = com.example.data.SocialPlusRepository(db),
                        angelAiRepo = AngelAiChatRepository(db),
                        pyramidRepo = com.example.data.PyramidRepository(db),
                        profilePyramidRepo = com.example.data.ProfilePyramidRepository(db, Firebase.auth),
                        shadowCyberRepo = com.example.data.ShadowCyberRepository(db, Firebase.auth),
                        merlitaImpostorRepo = com.example.data.MerlitaImpostorRepository(db, Firebase.auth),
                        staffRecoveryRepo = com.example.data.StaffAndRecoveryRepository(db, Firebase.auth),
                        wilmaSearchRepo = com.example.data.WilmaSearchAssistantRepository(),
                        pyramidQuizRepo = com.example.data.PyramidQuizRepository(db, Firebase.auth),
                        notifPrefs = app.getSharedPreferences("angelryn_notif_prefs", android.content.Context.MODE_PRIVATE),
                        currentUserId = uid,
                        currentUserEmail = user.email.orEmpty(),
                        isEmailVerified = user.isEmailVerified
                    )
                }
            }
        )

        val notesVm: com.example.viewmodel.PrivateNotesViewModel = viewModel(
            key = "private_notes_$uid",
            factory = viewModelFactory {
                initializer {
                    val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    com.example.viewmodel.PrivateNotesViewModel(
                        repo = com.example.data.PrivateNotesRepository(db, Firebase.auth),
                        aiHelper = com.example.data.PrivateNotesAiHelper(),
                        currentUserId = uid
                    )
                }
            }
        )

        val profileUiState by vm.currentUserProfile.collectAsStateWithLifecycle()
        val privState by vm.privateAccount.collectAsStateWithLifecycle()
        val activeProfile = (profileUiState as? UiState.Success)?.data
        val activeEmail = user.email.orEmpty()

        val performSignOut: (Boolean, String?) -> Unit = { saveAccount, targetUid ->
            val snapshotProfile = activeProfile
            val snapshotSecurityMethod = privState?.securityMethod ?: com.example.auth.SecurityMethod.NONE.name
            val snapshotDisplayName = user.displayName.orEmpty()
            vm.setPresence(false)
            isSigningOut = true
            highlightedSwitchUid = targetUid
            scope.launch {
                withContext(Dispatchers.IO) {
                    if (saveAccount) {
                        val existingLock = com.example.auth.SavedAccountsStore.findById(context, uid)?.requireLockOnLogin ?: false
                        com.example.auth.SavedAccountsStore.save(
                            context,
                            com.example.auth.SavedAccountEntry(
                                userId = uid,
                                displayName = snapshotProfile?.displayName?.ifBlank { snapshotDisplayName }
                                    ?.ifBlank { "ANGELRYN Poet" } ?: "ANGELRYN Poet",
                                username = snapshotProfile?.username?.ifBlank { "poet" } ?: "poet",
                                email = activeEmail,
                                avatarKey = snapshotProfile?.avatarKey ?: "quill_navy",
                                avatarData = snapshotProfile?.avatarData,
                                securityMethod = snapshotSecurityMethod,
                                requireLockOnLogin = existingLock
                            )
                        )
                    } else {
                        com.example.auth.SavedAccountsStore.remove(context, uid)
                    }
                    com.example.auth.SavedAccountsStore.clearAccountScopedCache(context, uid)
                }
                signOut(
                    credentialManager = CredentialManager.create(context),
                    scope = scope,
                    clearCredentialState = !saveAccount,
                    onSignOutComplete = {
                        sessionUnlockedUid = null
                        isSigningOut = false
                    }
                )
            }
        }

        AngelrynAppShell(
            vm = vm,
            notesVm = notesVm,
            currentEmail = activeEmail,
            onSignOut = { performSignOut(true, null) },
            onSignOutWithOption = { save -> performSignOut(save, null) },
            onSwitchAccountTo = { targetUid, saveCurrent -> performSignOut(saveCurrent, targetUid) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AngelrynAppShell(
    vm: AngelrynViewModel,
    notesVm: com.example.viewmodel.PrivateNotesViewModel,
    currentEmail: String = "",
    onSignOut: () -> Unit,
    onSignOutWithOption: (saveAccount: Boolean) -> Unit = { onSignOut() },
    onSwitchAccountTo: (targetUid: String?, saveCurrentAccount: Boolean) -> Unit = { _, save -> onSignOutWithOption(save) }
) {
    val context = LocalContext.current

    var currentRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    var selectedBook by remember { mutableStateOf<Book?>(null) }
    var selectedConversation by remember { mutableStateOf<Conversation?>(null) }
    var pendingNoteFormId by remember { mutableStateOf<String?>(null) }
    var pendingQuizNoteId by remember { mutableStateOf<String?>(null) }
    var deepLinkQuizTriggerNonce by remember { mutableIntStateOf(0) }
    var selectedLiveRoomId by remember { mutableStateOf<String?>(null) }
    var selectedPyramidRoomId by remember { mutableStateOf<String?>(null) }

    var showComposer by remember { mutableStateOf(false) }
    var composerPostType by remember { mutableStateOf(PostType.POEM) }
    var composerDraftTitle by remember { mutableStateOf("") }
    var composerDraftBody by remember { mutableStateOf("") }
    var composerDraftAiAssisted by remember { mutableStateOf(false) }
    var composerChallenge by remember { mutableStateOf<Challenge?>(null) }
    var commentsPost by remember { mutableStateOf<Post?>(null) }
    var reactionsPost by remember { mutableStateOf<Post?>(null) }
    var repostTarget by remember { mutableStateOf<Post?>(null) }
    var reportTarget by remember { mutableStateOf<ReportTarget?>(null) }
    var inspectWriterId by remember { mutableStateOf<String?>(null) }
    var writerBackStack by remember { mutableStateOf<List<String>>(emptyList()) }
    var highlightedCommentId by remember { mutableStateOf<String?>(null) }
    var highlightedNglMessageId by remember { mutableStateOf<String?>(null) }
    var notificationPostOverlay by remember { mutableStateOf<Post?>(null) }
    var nglRecipientTarget by remember { mutableStateOf<UserProfile?>(null) }
    var showFounderBadgeCard by remember { mutableStateOf(false) }
    var blueBadgeInfoTarget by remember { mutableStateOf<UserProfile?>(null) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showHubSheet by remember { mutableStateOf(false) }
    var adminInitialTab by rememberSaveable { mutableStateOf("Analytics") }

    var showCreateStory by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<com.example.data.StoryItem?>(null) }
    var showCloseFriends by remember { mutableStateOf(false) }
    var showProfileCustomize by remember { mutableStateOf(false) }
    var translateTargetPost by remember { mutableStateOf<Post?>(null) }
    var saveCollectionTargetPost by remember { mutableStateOf<Post?>(null) }

    val actionBanner by vm.actionBanner.collectAsStateWithLifecycle()
    val feedRefreshSeed by vm.feedRefreshSeed.collectAsStateWithLifecycle()
    val isRefreshingFeed by vm.isRefreshingFeed.collectAsStateWithLifecycle()
    val currentUserProfileUi by vm.currentUserProfile.collectAsStateWithLifecycle()
    val privateAccount by vm.privateAccount.collectAsStateWithLifecycle()
    val postsState by vm.postsState.collectAsStateWithLifecycle()
    val myPosts by vm.myPosts.collectAsStateWithLifecycle()
    val myBooks by vm.myBooks.collectAsStateWithLifecycle()
    val writersState by vm.writersState.collectAsStateWithLifecycle()
    val booksState by vm.booksState.collectAsStateWithLifecycle()
    val challengesState by vm.challengesState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val liveRoomsState by vm.liveRoomsState.collectAsStateWithLifecycle()
    val liveRoomMessages by vm.selectedLiveRoomMessages.collectAsStateWithLifecycle()
    val likedPosts by vm.likedPostsMap.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarksList.collectAsStateWithLifecycle()
    val followingIds by vm.followingIds.collectAsStateWithLifecycle()
    val readingLists by vm.readingLists.collectAsStateWithLifecycle()
    val categories by vm.dynamicCategories.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val unreadNotifCount by vm.unreadNotificationCount.collectAsStateWithLifecycle()
    val unreadNormalNotifCount by vm.unreadNormalNotificationCount.collectAsStateWithLifecycle()
    val unreadHelpNotifCount by vm.unreadHelpNotificationCount.collectAsStateWithLifecycle()
    val rawUnreadMessagesCount by vm.unreadMessagesCount.collectAsStateWithLifecycle()
    val isAngelAiOpen by vm.isAngelAiOpen.collectAsStateWithLifecycle()
    val angelAiMeta by vm.angelAiMeta.collectAsStateWithLifecycle()
    val isAngelAiHiddenFromInbox by vm.isAngelAiHiddenFromInbox.collectAsStateWithLifecycle()
    val unreadMessagesCount = rawUnreadMessagesCount + (if (angelAiMeta?.hasUnread == true && !isAngelAiHiddenFromInbox) 1 else 0)
    val friendships by vm.friendships.collectAsStateWithLifecycle()
    val friendIds by vm.friendIds.collectAsStateWithLifecycle()
    val followerIds by vm.followerIds.collectAsStateWithLifecycle()
    val incomingFriendRequests by vm.incomingFriendRequests.collectAsStateWithLifecycle()
    val sentFriendRequests by vm.sentFriendRequests.collectAsStateWithLifecycle()
    val pendingFriendRequestCount by vm.pendingFriendRequestCount.collectAsStateWithLifecycle()
    val trendingHashtags by vm.trendingHashtags.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboardWriters.collectAsStateWithLifecycle()
    val onlineWriters by vm.onlineWriters.collectAsStateWithLifecycle()
    val appearOnline by vm.appearOnlinePreference.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val quizState by vm.quizState.collectAsStateWithLifecycle()
    val angelHelpState by vm.angelHelpState.collectAsStateWithLifecycle()
    val founderBriefingState by vm.founderBriefingState.collectAsStateWithLifecycle()
    val anonymousMessagesState by vm.anonymousMessagesState.collectAsStateWithLifecycle()
    val paymentConfig by vm.paymentConfig.collectAsStateWithLifecycle()
    val myVerificationRequests by vm.myVerificationRequests.collectAsStateWithLifecycle()
    val seasonalEvents by vm.seasonalEvents.collectAsStateWithLifecycle()
    val activeCelebration by vm.activeCelebration.collectAsStateWithLifecycle()
    val dismissedCelebrationKey by vm.dismissedCelebrationKey.collectAsStateWithLifecycle()
    val todayBirthdayWriters by vm.todayBirthdayWriters.collectAsStateWithLifecycle()
    val wishedBirthdayIds by vm.wishedBirthdayIds.collectAsStateWithLifecycle()
    val seasonalAnimationsEnabled by vm.seasonalAnimationsEnabled.collectAsStateWithLifecycle()
    val celebrationAlertsEnabled by vm.celebrationAlertsEnabled.collectAsStateWithLifecycle()

    val stories by vm.stories.collectAsStateWithLifecycle()
    val memoriesPosts by vm.memoriesPosts.collectAsStateWithLifecycle()
    val translationState by vm.translationState.collectAsStateWithLifecycle()
    val disabledNotifCategories by vm.disabledNotifCategories.collectAsStateWithLifecycle()

    val comments by vm.selectedPostComments.collectAsStateWithLifecycle()
    val postReactions by vm.selectedPostReactions.collectAsStateWithLifecycle()
    val pyramidRoomsState by vm.pyramidRoomsState.collectAsStateWithLifecycle()
    val pyramidSeats by vm.selectedPyramidSeats.collectAsStateWithLifecycle()
    val pyramidMessages by vm.selectedPyramidMessages.collectAsStateWithLifecycle()
    val pyramidJoinRequests by vm.selectedPyramidJoinRequests.collectAsStateWithLifecycle()
    val bookChapters by vm.selectedBookChapters.collectAsStateWithLifecycle()
    val bookReviews by vm.selectedBookReviews.collectAsStateWithLifecycle()
    val directMessages by vm.selectedMessages.collectAsStateWithLifecycle()
    val featuredGroups by vm.featuredGroups.collectAsStateWithLifecycle()
    val groupPolls by vm.selectedGroupPolls.collectAsStateWithLifecycle()
    val collabPoems by vm.selectedCollabPoems.collectAsStateWithLifecycle()
    val dailyQuestions by vm.selectedDailyQuestions.collectAsStateWithLifecycle()
    val readingRoomItems by vm.selectedReadingRoomItems.collectAsStateWithLifecycle()
    val groupEvents by vm.selectedGroupEvents.collectAsStateWithLifecycle()
    val poemRequests by vm.selectedPoemRequests.collectAsStateWithLifecycle()
    val writerPosts by vm.selectedWriterPosts.collectAsStateWithLifecycle()

    val myHelpTickets by vm.myHelpTickets.collectAsStateWithLifecycle()
    val adminHelpTickets by vm.adminHelpTickets.collectAsStateWithLifecycle()
    val selectedHelpTicketId by vm.selectedHelpTicketId.collectAsStateWithLifecycle()
    val selectedHelpMessages by vm.selectedHelpMessages.collectAsStateWithLifecycle()
    val reports by vm.reportsState.collectAsStateWithLifecycle()
    val developerProfile by vm.developerProfile.collectAsStateWithLifecycle()
    val developerPrivateDetails by vm.developerPrivateDetails.collectAsStateWithLifecycle()

    val currentUser = (currentUserProfileUi as? UiState.Success)?.data
    val writers = (writersState as? UiState.Success)?.data ?: emptyList()
    val allPosts = (postsState as? UiState.Success)?.data ?: emptyList()
    val allBooks = (booksState as? UiState.Success)?.data ?: emptyList()
    val allChallenges = (challengesState as? UiState.Success)?.data ?: emptyList()
    val activeLiveCount = remember(liveRoomsState) {
        ((liveRoomsState as? UiState.Success)?.data ?: emptyList())
            .count { it.status == LiveRoomStatus.LIVE.name || it.status == LiveRoomStatus.WAITING_OPPONENT.name }
    }
    val blockedIds = privateAccount?.blockedUserIds ?: emptyList()

    val pendingOutgoingIds = remember(sentFriendRequests) { sentFriendRequests.map { it.toUserId }.toSet() }
    val incomingRequestIds = remember(incomingFriendRequests) { incomingFriendRequests.map { it.fromUserId }.toSet() }
    val onlineWriterIds = remember(onlineWriters) { onlineWriters.map { it.userId }.toSet() }
    val writersById = remember(writers, currentUser, friendships, incomingFriendRequests, sentFriendRequests) {
        buildMap {
            friendships.forEach { fs ->
                val otherId = fs.userIds.firstOrNull { it.isNotBlank() && it != vm.currentUserId }
                if (!otherId.isNullOrBlank()) {
                    val fName = fs.userNames[otherId]?.ifBlank { null } ?: "ANGELRYN Friend"
                    put(
                        otherId,
                        UserProfile(
                            id = otherId,
                            userId = otherId,
                            username = fName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "friend" },
                            displayName = fName,
                            avatarKey = "quill_navy",
                            publicAccount = false
                        )
                    )
                }
            }
            incomingFriendRequests.forEach { req ->
                if (req.fromUserId.isNotBlank() && !containsKey(req.fromUserId)) {
                    put(
                        req.fromUserId,
                        UserProfile(
                            id = req.fromUserId,
                            userId = req.fromUserId,
                            username = req.fromUsername.ifBlank { "friend" },
                            displayName = req.fromName.ifBlank { "ANGELRYN Writer" },
                            avatarKey = req.fromAvatarKey.ifBlank { "quill_navy" },
                            publicAccount = false
                        )
                    )
                }
            }
            sentFriendRequests.forEach { req ->
                if (req.toUserId.isNotBlank() && !containsKey(req.toUserId)) {
                    put(
                        req.toUserId,
                        UserProfile(
                            id = req.toUserId,
                            userId = req.toUserId,
                            username = req.toUsername.ifBlank { "friend" },
                            displayName = req.toName.ifBlank { "ANGELRYN Writer" },
                            avatarKey = req.toAvatarKey.ifBlank { "quill_navy" },
                            publicAccount = false
                        )
                    )
                }
            }
            writers.forEach { put(it.userId, it) }
            currentUser?.let { put(it.userId, it) }
        }
    }
    val inviteCandidateProfiles = remember(writers, writersById, friendIds, vm.currentUserId) {
        val myFriends = friendIds
            .asSequence()
            .filter { it.isNotBlank() && it != vm.currentUserId }
            .mapNotNull { writersById[it] }
            .toList()
        if (myFriends.isNotEmpty()) myFriends else writers.filter { it.userId != vm.currentUserId }
    }
    val openQuizRoomFromLink: (String) -> Unit = { roomId ->
        vm.openDeepLinkedQuizRoom(roomId)
        deepLinkQuizTriggerNonce++
        writerBackStack = emptyList()
        inspectWriterId = null
        vm.selectWriter(null)
        vm.selectProfilePyramidOwner(null)
        currentRoute = ROUTE_PROFILE
    }
    val livePyramidRooms = remember(pyramidRoomsState) {
        (pyramidRoomsState as? UiState.Success)?.data.orEmpty()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasSyncedInitialStart by remember(vm.currentUserId) { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner, vm.currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (hasSyncedInitialStart) {
                        vm.setPresence(true)
                    } else {
                        hasSyncedInitialStart = true
                    }
                }
                Lifecycle.Event.ON_STOP -> vm.setPresence(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(vm.currentUserId) {
        while (true) {
            delay(45_000L)
            vm.setPresence(true)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionBanner) {
        actionBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    // Back handling for custom route switching and detail views
    BackHandler(
        enabled = (currentRoute == ROUTE_BOOKS && selectedBook != null) ||
            (currentRoute == ROUTE_MESSAGES && (isAngelAiOpen || selectedConversation != null)) ||
            currentRoute != ROUTE_HOME
    ) {
        when {
            currentRoute == ROUTE_BOOKS && selectedBook != null -> {
                selectedBook = null
                vm.selectBook(null)
            }
            currentRoute == ROUTE_MESSAGES && isAngelAiOpen -> {
                vm.closeAngelAiChat()
            }
            currentRoute == ROUTE_MESSAGES && selectedConversation != null -> {
                selectedConversation = null
                vm.selectConversation(null)
            }
            else -> currentRoute = ROUTE_HOME
        }
    }

    val openWriterProfile: (String) -> Unit = { writerId ->
        if (writerId == vm.currentUserId) {
            writerBackStack = emptyList()
            inspectWriterId = null
            vm.selectWriter(null)
            vm.selectProfilePyramidOwner(null)
            currentRoute = ROUTE_PROFILE
        } else {
            val current = inspectWriterId
            if (current != null && current != writerId) {
                writerBackStack = (writerBackStack + current).takeLast(12)
            }
            vm.selectWriter(writerId)
            inspectWriterId = writerId
        }
    }

    val openBookReader: (Book) -> Unit = { book ->
        selectedBook = book
        vm.selectBook(book.id)
        currentRoute = ROUTE_BOOKS
    }

    val handleBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit = { tier, owner ->
        when (tier) {
            VerifiedBadgeTier.GOLD -> showFounderBadgeCard = true
            VerifiedBadgeTier.BLUE -> blueBadgeInfoTarget = owner ?: currentUser
            VerifiedBadgeTier.NONE -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_HOME,
                        onClick = { currentRoute = ROUTE_HOME },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_DISCOVER,
                        onClick = { currentRoute = ROUTE_DISCOVER },
                        icon = { Icon(Icons.Default.Explore, contentDescription = "Discover") },
                        label = { Text("Discover") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_POETRY,
                        onClick = { currentRoute = ROUTE_POETRY },
                        icon = { Icon(Icons.Default.AutoStories, contentDescription = "Poetry") },
                        label = { Text("Poetry") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_BOOKS,
                        onClick = { currentRoute = ROUTE_BOOKS },
                        icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Books") },
                        label = { Text("Books") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_VIDEOS,
                        onClick = { currentRoute = ROUTE_VIDEOS },
                        icon = { Icon(Icons.Default.VideoLibrary, contentDescription = "Reels") },
                        label = { Text("Reels") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_LIVE,
                        onClick = { currentRoute = ROUTE_LIVE },
                        icon = {
                            BadgedBox(badge = {
                                if (activeLiveCount > 0) {
                                    Badge { Text("$activeLiveCount") }
                                }
                            }) {
                                Icon(Icons.Default.LiveTv, contentDescription = "Live PK", tint = RosePoetry)
                            }
                        },
                        label = { Text("Live PK") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_CHALLENGES,
                        onClick = { currentRoute = ROUTE_CHALLENGES },
                        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = "Challenges") },
                        label = { Text("Challenges") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_QUOTE_STUDIO,
                        onClick = { currentRoute = ROUTE_QUOTE_STUDIO },
                        icon = { Icon(Icons.Default.FormatQuote, contentDescription = "Quote Studio") },
                        label = { Text("Quotes") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_AI_STUDIO,
                        onClick = { currentRoute = ROUTE_AI_STUDIO },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "AI Assistant (Angel)") },
                        label = { Text("AI Angel") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_QUIZ,
                        onClick = { currentRoute = ROUTE_QUIZ },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = "AI Quiz") },
                        label = { Text("Quiz") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_FRIENDS,
                        onClick = { currentRoute = ROUTE_FRIENDS },
                        icon = {
                            BadgedBox(badge = {
                                if (pendingFriendRequestCount > 0) {
                                    Badge { Text("$pendingFriendRequestCount") }
                                }
                            }) {
                                Icon(Icons.Default.Group, contentDescription = "Friends")
                            }
                        },
                        label = { Text("Friends") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_NOTIFICATIONS,
                        onClick = { currentRoute = ROUTE_NOTIFICATIONS },
                        icon = {
                            BadgedBox(badge = {
                                if (unreadNotifCount > 0) {
                                    Badge { Text("$unreadNotifCount") }
                                }
                            }) {
                                Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                            }
                        },
                        label = { Text("Alerts") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_MESSAGES,
                        onClick = { currentRoute = ROUTE_MESSAGES },
                        icon = {
                            BadgedBox(badge = {
                                if (unreadMessagesCount > 0) {
                                    Badge { Text("$unreadMessagesCount") }
                                }
                            }) {
                                CircularMessengerIcon(
                                    tint = if (currentRoute == ROUTE_MESSAGES) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        },
                        label = { Text("Chat Sya Ohh") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_PROFILE,
                        onClick = { currentRoute = ROUTE_PROFILE },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_NGL,
                        onClick = { currentRoute = ROUTE_NGL },
                        icon = { Icon(Icons.Default.MarkEmailUnread, contentDescription = "NGL Whispers") },
                        label = { Text("NGL") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_VERIFICATION,
                        onClick = { currentRoute = ROUTE_VERIFICATION },
                        icon = { Icon(Icons.Default.Verified, contentDescription = "Verification") },
                        label = { Text("Verify") }
                    )
                    if (vm.isAdmin) {
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_ADMIN,
                            onClick = { currentRoute = ROUTE_ADMIN },
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin", tint = LiteraryGold) },
                            label = { Text("Admin") }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AngelrynLogoEmblem(sizeDp = 32)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "ANGELRYN",
                                        fontFamily = PlayfairDisplayFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (onlineWriters.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { currentRoute = ROUTE_DISCOVER }
                                                .testTag("topbar_online_pill"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(EmeraldSuccess)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "${onlineWriters.size} online",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldSuccess,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search names, poems, or books",
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            if (!isWideScreen) {
                                IconButton(
                                    onClick = { currentRoute = ROUTE_MESSAGES },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_messenger_button")
                                ) {
                                    BadgedBox(badge = {
                                        if (unreadMessagesCount > 0) {
                                            Badge { Text("$unreadMessagesCount") }
                                        }
                                    }) {
                                        CircularMessengerIcon(
                                            tint = if (currentRoute == ROUTE_MESSAGES) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { currentRoute = ROUTE_NOTIFICATIONS },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_notifications_button")
                                ) {
                                    BadgedBox(badge = {
                                        if (unreadNotifCount > 0) {
                                            Badge { Text("$unreadNotifCount") }
                                        }
                                    }) {
                                        Icon(
                                            Icons.Default.Notifications,
                                            contentDescription = "Notifications",
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showHubSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_hub_button")
                                ) {
                                    val helpAlertCount = if (vm.isAdmin) unreadHelpNotifCount else myHelpTickets.count { it.unreadByUser }
                                    val hubAlerts = pendingFriendRequestCount + activeLiveCount + helpAlertCount
                                    BadgedBox(badge = {
                                        if (hubAlerts > 0) {
                                            Badge { Text("$hubAlerts") }
                                        }
                                    }) {
                                        Icon(
                                            Icons.Default.GridView,
                                            contentDescription = "Open ANGELRYN Hub Menu",
                                            tint = if (vm.isAdmin) LiteraryGold else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_HOME,
                                onClick = { currentRoute = ROUTE_HOME },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Home", modifier = Modifier.size(21.dp)) },
                                label = { Text("Home", maxLines = 1) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("nav_home")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_DISCOVER,
                                onClick = { currentRoute = ROUTE_DISCOVER },
                                icon = { Icon(Icons.Default.Explore, contentDescription = "Discover", modifier = Modifier.size(21.dp)) },
                                label = { Text("Discover", maxLines = 1) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("nav_discover")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_POETRY,
                                onClick = { currentRoute = ROUTE_POETRY },
                                icon = { Icon(Icons.Default.AutoStories, contentDescription = "Poetry", modifier = Modifier.size(21.dp)) },
                                label = { Text("Poetry", maxLines = 1) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("nav_poetry")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_BOOKS,
                                onClick = { currentRoute = ROUTE_BOOKS },
                                icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Books", modifier = Modifier.size(21.dp)) },
                                label = { Text("Books", maxLines = 1) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("nav_books")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_PROFILE,
                                onClick = { currentRoute = ROUTE_PROFILE },
                                icon = { Icon(Icons.Default.Person, contentDescription = "Profile", modifier = Modifier.size(21.dp)) },
                                label = { Text("Profile", maxLines = 1) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("nav_profile")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 780.dp)
                    ) {
                        val currentCelebration = activeCelebration
                        LaunchedEffect(
                            (currentUserProfileUi as? UiState.Success)?.data?.userId,
                            (currentUserProfileUi as? UiState.Success)?.data?.birthMonth,
                            (currentUserProfileUi as? UiState.Success)?.data?.birthDay,
                            currentCelebration?.key
                        ) {
                            if ((currentUserProfileUi as? UiState.Success)?.data != null) {
                                vm.runCelebrationCheckOnce(context)
                            }
                        }
                        when (currentRoute) {
                            ROUTE_HOME -> HomeTabRoute(
                                vm = vm,
                                currentUser = currentUser,
                                blockedIds = blockedIds,
                                writersById = writersById,
                                onlineWriterIds = onlineWriterIds,
                                activeLiveCount = activeLiveCount,
                                openWriterProfile = openWriterProfile,
                                handleBadgeClick = handleBadgeClick,
                                onOpenHubSheet = { showHubSheet = true },
                                onOpenGlobalSearch = { showGlobalSearch = true },
                                onOpenComposer = { type ->
                                    composerChallenge = null
                                    composerPostType = type
                                    showComposer = true
                                },
                                onNavigate = { currentRoute = it },
                                onOpenReactions = { post ->
                                    vm.selectPostForReactions(post.id)
                                    reactionsPost = post
                                },
                                onOpenComments = { post ->
                                    highlightedCommentId = null
                                    vm.selectPostForComments(post.id)
                                    commentsPost = post
                                },
                                onOpenRepost = { repostTarget = it },
                                onOpenReport = { reportTarget = it },
                                onOpenCreateStory = { showCreateStory = true },
                                onOpenStory = { s ->
                                    vm.selectStoryForReplies(s.id)
                                    activeStory = s
                                },
                                onOpenCloseFriends = { showCloseFriends = true },
                                onOpenTranslate = { post ->
                                    vm.resetTranslationState()
                                    translateTargetPost = post
                                },
                                onOpenSaveCollection = { saveCollectionTargetPost = it },
                                onEnterPyramidRoom = { roomId ->
                                    selectedPyramidRoomId = roomId
                                    vm.selectPyramidRoom(roomId)
                                    currentRoute = ROUTE_LIVE
                                },
                                onRequestJoinPyramid = { roomId ->
                                    selectedPyramidRoomId = roomId
                                    vm.selectPyramidRoom(roomId)
                                    vm.submitPyramidJoinRequest(roomId, 0L)
                                    currentRoute = ROUTE_LIVE
                                },
                                onOpenQuizRoom = openQuizRoomFromLink
                            )

                            ROUTE_DISCOVER -> DiscoverTabRoute(
                                vm = vm,
                                currentUser = currentUser,
                                blockedIds = blockedIds,
                                onlineWriterIds = onlineWriterIds,
                                onNavigate = { currentRoute = it },
                                onSelectConversation = { selectedConversation = it },
                                onAuthorClick = openWriterProfile,
                                onBookClick = openBookReader,
                                onBadgeClick = handleBadgeClick
                            )

                            ROUTE_POETRY -> PoetryLibraryScreen(
                                currentUserId = vm.currentUserId,
                                categories = categories,
                                postsState = postsState,
                                likedPosts = likedPosts,
                                bookmarks = bookmarks,
                                followingIds = followingIds,
                                blockedUserIds = blockedIds,
                                onlineWriterIds = onlineWriterIds,
                                writersById = writersById,
                                feedRefreshSeed = feedRefreshSeed,
                                isRefreshing = isRefreshingFeed,
                                onRefreshFeed = vm::refreshFeed,
                                onComposePoem = {
                                    composerChallenge = null
                                    composerPostType = PostType.POEM
                                    showComposer = true
                                },
                                onCopyFeedback = { vm.showBanner("Verse copied to clipboard.") },
                                onAuthorClick = openWriterProfile,
                                onReact = vm::toggleReaction,
                                onCommentClick = { post ->
                                    highlightedCommentId = null
                                    vm.selectPostForComments(post.id)
                                    commentsPost = post
                                },
                                onBookmarkClick = vm::toggleBookmark,
                                onShareClick = { post -> vm.sharePost(post.id) },
                                onRepostClick = { post -> repostTarget = post },
                                onReportClick = { post ->
                                    reportTarget = ReportTarget(
                                        targetType = "POST",
                                        targetId = post.id,
                                        targetOwnerId = post.authorId,
                                        label = post.title.ifBlank { "this poem" }
                                    )
                                },
                                onEditPost = { post, title, body, category, tags ->
                                    vm.updatePost(post.id, title, body, category, tags)
                                },
                                onChangeVisibility = { post, vis ->
                                    vm.updatePostVisibility(post.id, vis)
                                },
                                onDeletePost = { post -> vm.deletePost(post.id) },
                                onBadgeClick = handleBadgeClick
                            )

                            ROUTE_BOOKS -> BookshelfScreen(
                                currentUserId = vm.currentUserId,
                                categories = categories,
                                booksState = booksState,
                                readingLists = readingLists,
                                selectedBook = selectedBook,
                                chapters = bookChapters,
                                reviews = bookReviews,
                                blockedUserIds = blockedIds,
                                onSelectBook = { book ->
                                    selectedBook = book
                                    vm.selectBook(book?.id)
                                },
                                onPublishBook = vm::publishBook,
                                onAddChapter = vm::addChapter,
                                onSubmitReview = vm::submitReview,
                                onSaveProgress = vm::saveReadingProgress,
                                onAuthorClick = openWriterProfile,
                                onRetry = vm::retryAllStreams
                            )

                            ROUTE_VIDEOS -> VideoHubScreen(
                                currentUserId = vm.currentUserId,
                                categories = categories,
                                postsState = postsState,
                                likedPosts = likedPosts,
                                bookmarks = bookmarks,
                                followingIds = followingIds,
                                blockedUserIds = blockedIds,
                                writersById = writersById,
                                onReact = vm::toggleReaction,
                                onBookmarkClick = vm::toggleBookmark,
                                onCommentClick = { post ->
                                    highlightedCommentId = null
                                    vm.selectPostForComments(post.id)
                                    commentsPost = post
                                },
                                onShareClick = { post -> vm.sharePost(post.id) },
                                onAuthorClick = openWriterProfile,
                                onFollowAuthor = vm::toggleFollow,
                                onOpenLiveBattle = { currentRoute = ROUTE_LIVE },
                                onUploadReel = { title, spokenText, category, mediaType, mediaData, mediaUri, durationSec ->
                                    val validMediaType = when (mediaType) {
                                        "IMAGE", "VIDEO", "NONE" -> mediaType
                                        else -> "NONE"
                                    }
                                    vm.createPost(
                                        postType = PostType.VIDEO,
                                        category = category,
                                        title = title,
                                        body = spokenText,
                                        mediaType = validMediaType,
                                        mediaData = mediaData,
                                        mediaUri = mediaUri,
                                        videoDurationSec = durationSec,
                                        hashtags = listOf("#Reels", "#SpokenWord", "#ANGELRYN")
                                    )
                                }
                            )

                            ROUTE_LIVE -> LiveBattleScreen(
                                currentUserId = vm.currentUserId,
                                categories = categories,
                                roomsState = liveRoomsState,
                                selectedRoomId = selectedLiveRoomId,
                                roomMessages = liveRoomMessages,
                                writersById = writersById,
                                onSelectRoom = { roomId ->
                                    selectedLiveRoomId = roomId
                                    vm.selectLiveRoom(roomId)
                                },
                                onCreateRoom = { title, cat, roomType, initialVerse, durationSec ->
                                    vm.createLiveRoom(
                                        title = title,
                                        category = cat,
                                        roomType = roomType,
                                        initialVerse = initialVerse,
                                        roundDurationSec = durationSec,
                                        onCreated = { roomId ->
                                            selectedLiveRoomId = roomId
                                        }
                                    )
                                },
                                onJoinBattle = vm::joinLiveBattle,
                                onUpdateVerse = vm::updateLiveVerse,
                                onSendGift = vm::sendLiveGift,
                                onFinalizeBattle = vm::finalizeLiveBattle,
                                onStartRematch = vm::startLiveRematch,
                                onEndLive = vm::endLiveRoom,
                                onSendChat = vm::sendLiveChatMessage,
                                onAdjustViewerCount = vm::adjustLiveViewerCount,
                                onAuthorClick = openWriterProfile,
                                onRetry = vm::retryAllStreams,
                                pyramidRoomsState = pyramidRoomsState,
                                selectedPyramidRoomId = selectedPyramidRoomId,
                                pyramidSeats = pyramidSeats,
                                pyramidMessages = pyramidMessages,
                                onSelectPyramidRoom = { roomId ->
                                    selectedPyramidRoomId = roomId
                                    vm.selectPyramidRoom(roomId)
                                },
                                onCreatePyramidRoom = { title, cat, dur ->
                                    vm.createPyramidRoom(title, cat, dur) { roomId ->
                                        selectedPyramidRoomId = roomId
                                    }
                                },
                                onTakePyramidSeat = vm::takePyramidSeat,
                                onLeavePyramidSeat = vm::leavePyramidSeat,
                                onUpdatePyramidMicState = vm::updatePyramidMicState,
                                onPublishPyramidVoiceClip = vm::publishPyramidVoiceClip,
                                onCheerPyramidSeat = vm::cheerPyramidSeat,
                                onFinishPyramidRound = vm::finishPyramidRound,
                                onStartNextPyramidRound = vm::startNextPyramidRound,
                                onSendPyramidChat = vm::sendPyramidChat,
                                onAdjustPyramidViewerCount = vm::adjustPyramidViewerCount,
                                pyramidJoinRequests = pyramidJoinRequests,
                                pyramidInviteCandidates = inviteCandidateProfiles,
                                onSubmitPyramidJoinRequest = vm::submitPyramidJoinRequest,
                                onRespondPyramidJoinRequest = vm::respondPyramidJoinRequest,
                                onInviteFriendToPyramid = vm::inviteFriendToPyramid,
                                onEndPyramidRoom = vm::endPyramidRoom,
                                onSetPyramidHostActive = vm::setPyramidHostActive,
                                onDeletePyramidRoom = vm::deletePyramidRoom
                            )

                            ROUTE_CHALLENGES -> ChallengesScreen(
                                currentUserId = vm.currentUserId,
                                challengesState = challengesState,
                                postsState = postsState,
                                likedPosts = likedPosts,
                                bookmarks = bookmarks,
                                followingIds = followingIds,
                                blockedUserIds = blockedIds,
                                onlineWriterIds = onlineWriterIds,
                                writersById = writersById,
                                onCopyFeedback = { vm.showBanner("Verse copied to clipboard.") },
                                onSubmitEntry = { ch ->
                                    composerChallenge = ch
                                    composerPostType = PostType.CHALLENGE_ENTRY
                                    showComposer = true
                                },
                                onCreateChallenge = vm::createChallenge,
                                onAuthorClick = openWriterProfile,
                                onReact = vm::toggleReaction,
                                onCommentClick = { post ->
                                    highlightedCommentId = null
                                    vm.selectPostForComments(post.id)
                                    commentsPost = post
                                },
                                onBookmarkClick = vm::toggleBookmark,
                                onShareClick = { post -> vm.sharePost(post.id) },
                                onRepostClick = { post -> repostTarget = post },
                                onReportClick = { post ->
                                    reportTarget = ReportTarget(
                                        targetType = "POST",
                                        targetId = post.id,
                                        targetOwnerId = post.authorId,
                                        label = post.title.ifBlank { "this challenge entry" }
                                    )
                                },
                                onChangeVisibility = { post, vis ->
                                    vm.updatePostVisibility(post.id, vis)
                                },
                                onDeletePost = { post -> vm.deletePost(post.id) },
                                onOpenQuizGame = { currentRoute = ROUTE_QUIZ },
                                onBadgeClick = handleBadgeClick
                            )

                            ROUTE_QUOTE_STUDIO -> QuoteStudioScreen(
                                currentUser = currentUser,
                                categories = categories,
                                onDownloadQuoteImage = { quoteText, authorName, bgKey, fontKey ->
                                    vm.downloadQuoteCard(context, quoteText, authorName, bgKey, fontKey)
                                },
                                onPublishQuoteCard = { quoteText, category, bgKey, fontKey ->
                                    vm.createPost(
                                        postType = PostType.QUOTE_CARD,
                                        category = category,
                                        title = "",
                                        body = quoteText,
                                        quoteBackground = bgKey,
                                        quoteFontStyle = fontKey,
                                        hashtags = listOf("#QuoteStudio", "#ANGELRYN")
                                    )
                                    currentRoute = ROUTE_HOME
                                }
                            )

                            ROUTE_FRIENDS -> FriendsTabRoute(
                                vm = vm,
                                currentUser = currentUser,
                                blockedIds = blockedIds,
                                writersById = writersById,
                                onlineWriterIds = onlineWriterIds,
                                onSelectConversation = { selectedConversation = it },
                                onNavigate = { currentRoute = it },
                                onAuthorClick = openWriterProfile
                            )

                            ROUTE_NOTIFICATIONS -> NotificationsTabRoute(
                                vm = vm,
                                writersById = writersById,
                                onBadgeClick = handleBadgeClick,
                                openWriterProfile = openWriterProfile,
                                openBookReader = openBookReader,
                                onNavigate = { currentRoute = it },
                                onSelectConversation = { selectedConversation = it },
                                onOpenPostOverlay = { notificationPostOverlay = it },
                                onOpenComments = { post, commentId ->
                                    highlightedCommentId = commentId
                                    vm.selectPostForComments(post.id)
                                    commentsPost = post
                                },
                                onPendingNoteFormIdChange = { pendingNoteFormId = it },
                                onHighlightedNglIdChange = { highlightedNglMessageId = it },
                                onAdminInitialTabChange = { adminInitialTab = it },
                                onOpenStory = { s ->
                                    vm.selectStoryForReplies(s.id)
                                    activeStory = s
                                },
                                onOpenQuizRoom = openQuizRoomFromLink
                            )

                            ROUTE_MESSAGES -> MessagesTabRoute(
                                vm = vm,
                                currentUser = currentUser,
                                blockedIds = blockedIds,
                                selectedConversation = selectedConversation,
                                onSelectedConversationChange = { selectedConversation = it },
                                onOpenFriendsHub = { currentRoute = ROUTE_FRIENDS },
                                onAuthorClick = openWriterProfile,
                                onOpenPoemComposer = { title, body ->
                                    composerChallenge = null
                                    composerPostType = PostType.POEM
                                    composerDraftTitle = title
                                    composerDraftBody = body
                                    composerDraftAiAssisted = false
                                    showComposer = true
                                },
                                onOpenNoteForm = { formId ->
                                    pendingNoteFormId = formId
                                    currentRoute = ROUTE_PRIVATE_NOTES
                                },
                                onOpenQuizRoom = { roomId ->
                                    vm.openDeepLinkedQuizRoom(roomId)
                                    deepLinkQuizTriggerNonce++
                                    inspectWriterId = null
                                    vm.selectWriter(null)
                                    currentRoute = ROUTE_PROFILE
                                },
                                onReportTarget = { reportTarget = it }
                            )

                            ROUTE_PROFILE -> {
                                val userHelpAlerts = myHelpTickets.count { it.unreadByUser }
                                val founderHelpAlerts = if (vm.isAdmin) {
                                    adminHelpTickets.count { it.unreadByFounder || it.status == "VERIFIED_FOR_FOUNDER" }
                                } else 0
                                val myPyramidConfig by vm.myProfilePyramidConfig.collectAsStateWithLifecycle()
                                val myPyramidMessages by vm.myProfilePyramidMessages.collectAsStateWithLifecycle()
                                val myImpostorGames by vm.myImpostorGames.collectAsStateWithLifecycle()
                                val myImpostorMessages by vm.myImpostorMessages.collectAsStateWithLifecycle()
                                val selImpostorId by vm.selectedImpostorGameId.collectAsStateWithLifecycle()
                                val quizRooms by vm.pyramidQuizRooms.collectAsStateWithLifecycle()
                                val selQuizRoomId by vm.selectedQuizRoomId.collectAsStateWithLifecycle()
                                val quizQuestions by vm.selectedQuizQuestions.collectAsStateWithLifecycle()
                                val quizPlayers by vm.selectedQuizPlayers.collectAsStateWithLifecycle()
                                val quizAiDrafts by vm.quizAiDraftQuestions.collectAsStateWithLifecycle()
                                val isQuizBusy by vm.quizBusy.collectAsStateWithLifecycle()
                                val quizErr by vm.quizError.collectAsStateWithLifecycle()
                                val groupConversations = remember(conversationsState) {
                                    (conversationsState as? UiState.Success)?.data?.filter { it.conversationType == "GROUP" }.orEmpty()
                                }
                                ProfileScreen(
                                    currentUser = currentUser,
                                    userPosts = myPosts,
                                    userBooks = myBooks,
                                    bookmarks = bookmarks,
                                    leaderboard = leaderboard,
                                    categories = categories,
                                    likedPosts = likedPosts,
                                    allPostsById = remember(allPosts) { allPosts.associateBy { it.id } },
                                    liveFollowersCount = followerIds.size.toLong(),
                                    liveFollowingCount = followingIds.size.toLong(),
                                    settingsAlertCount = pendingFriendRequestCount + userHelpAlerts + founderHelpAlerts,
                                    appearOnline = appearOnline,
                                    onToggleAppearOnline = vm::toggleAppearOnline,
                                    onUpdateActivityMood = vm::updateActivityMood,
                                    onUpdateAvatar = vm::updateAvatarOnly,
                                    onUpdateCover = vm::updateCoverOnly,
                                    onCopyFeedback = { vm.showBanner("Verse copied to clipboard.") },
                                    onReact = vm::toggleReaction,
                                    onReactionsClick = { post ->
                                        vm.selectPostForReactions(post.id)
                                        reactionsPost = post
                                    },
                                    onCommentClick = { post ->
                                        highlightedCommentId = null
                                        vm.selectPostForComments(post.id)
                                        commentsPost = post
                                    },
                                    onBookmarkClick = vm::toggleBookmark,
                                    onShareClick = { post -> vm.sharePost(post.id) },
                                    onRepostClick = { post -> repostTarget = post },
                                    onEditPost = { post, title, body, category, tags ->
                                        vm.updatePost(post.id, title, body, category, tags)
                                    },
                                    onChangeVisibility = { post, vis ->
                                        vm.updatePostVisibility(post.id, vis)
                                    },
                                    onDeletePost = { post -> vm.deletePost(post.id) },
                                    onWatchReelClick = { currentRoute = ROUTE_VIDEOS },
                                    onOpenBook = openBookReader,
                                    onEditBook = { book, title, synopsis, category, coverKey, coverData, language, genre, readingCategory, visibility ->
                                        vm.updateBook(
                                            bookId = book.id,
                                            title = title,
                                            synopsis = synopsis,
                                            category = category,
                                            coverKey = coverKey,
                                            coverData = coverData,
                                            language = language,
                                            genre = genre,
                                            readingCategory = readingCategory,
                                            visibility = visibility
                                        )
                                    },
                                    onDeleteBook = { book -> vm.deleteBook(book.id) },
                                    onBadgeClick = { tier -> handleBadgeClick(tier, currentUser) },
                                    onOpenSettings = { currentRoute = ROUTE_SETTINGS },
                                    onOpenPrivateNotes = { currentRoute = ROUTE_PRIVATE_NOTES },
                                    highlights = stories.filter { it.authorId == vm.currentUserId && it.isHighlight },
                                    onHighlightClick = { s ->
                                        vm.selectStoryForReplies(s.id)
                                        activeStory = s
                                    },
                                    onOpenCustomize = { showProfileCustomize = true },
                                    onOpenAnalytics = { currentRoute = ROUTE_ANALYTICS },
                                    onOpenMemories = { currentRoute = ROUTE_MEMORIES },
                                    onOpenCollections = { currentRoute = ROUTE_COLLECTIONS },
                                    onUpdateProfileMusic = vm::updateProfileMusic,
                                    pyramidConfig = myPyramidConfig,
                                    pyramidMessages = myPyramidMessages,
                                    writersById = writersById,
                                    friendIds = friendIds,
                                    onOpenFriendProfile = openWriterProfile,
                                    onMessageFriend = { friend ->
                                        vm.startConversationWith(friend) { convId ->
                                            val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                                            selectedConversation = existing ?: Conversation(
                                                id = convId,
                                                participantIds = listOf(vm.currentUserId, friend.userId).sorted(),
                                                participantNames = mapOf(
                                                    vm.currentUserId to (currentUser?.displayName ?: "Me"),
                                                    friend.userId to friend.displayName
                                                )
                                            )
                                            currentRoute = ROUTE_MESSAGES
                                        }
                                    },
                                    onUnfriendFromPyramid = vm::unfriend,
                                    onBlockFromPyramid = { u -> vm.toggleBlockUser(u.userId) },
                                    onSavePyramidConfig = vm::saveMyProfilePyramidConfig,
                                    onSendPyramidMessage = { text, replyTo ->
                                        vm.sendProfilePyramidMessage(vm.currentUserId, text, replyTo)
                                    },
                                    onMarkPyramidMessagesSeen = { msgs ->
                                        vm.markProfilePyramidMessagesSeen(vm.currentUserId, msgs)
                                    },
                                    onDeletePyramidMessage = { msg ->
                                        vm.deleteProfilePyramidMessage(vm.currentUserId, msg)
                                    },
                                    impostorGames = myImpostorGames,
                                    selectedImpostorGameId = selImpostorId,
                                    impostorMessages = myImpostorMessages,
                                    isImpostorBusy = vm.impostorBusy.collectAsStateWithLifecycle().value,
                                    impostorError = vm.impostorError.collectAsStateWithLifecycle().value,
                                    onSelectImpostorGame = vm::selectImpostorGame,
                                    onStartImpostorGame = { invited, topic, mins ->
                                        vm.startImpostorGame(vm.currentUserId, invited, topic, mins)
                                    },
                                    onAcceptImpostorInvite = { game ->
                                        vm.acceptImpostorInvite(vm.currentUserId, game)
                                    },
                                    onStartImpostorRound = { game, topic, mins ->
                                        vm.startImpostorRound(vm.currentUserId, game, topic, mins)
                                    },
                                    onSubmitImpostorNoteCard = { game, note ->
                                        vm.submitImpostorNoteCard(vm.currentUserId, game, note)
                                    },
                                    onFinishImpostorCluePhase = { game ->
                                        vm.finishImpostorCluePhase(vm.currentUserId, game)
                                    },
                                    onJudgeImpostorWithMerlita = { game ->
                                        vm.judgeImpostorWithMerlita(vm.currentUserId, game)
                                    },
                                    onStopImpostorGame = { game ->
                                        vm.stopImpostorGame(vm.currentUserId, game)
                                    },
                                    onVoteImpostor = { game, suspectId ->
                                        vm.voteImpostor(vm.currentUserId, game, suspectId)
                                    },
                                    onLeaveImpostorGame = { game ->
                                        vm.leaveImpostorGame(vm.currentUserId, game)
                                    },
                                    onSendImpostorMessage = { game, text ->
                                        vm.sendImpostorClueMessage(vm.currentUserId, game, text)
                                    },
                                    onClearImpostorError = vm::clearImpostorError,
                                    groupConversations = groupConversations,
                                    quizRooms = quizRooms,
                                    selectedQuizRoomId = selQuizRoomId,
                                    quizQuestions = quizQuestions,
                                    quizPlayers = quizPlayers,
                                    quizAiDraftQuestions = quizAiDrafts,
                                    isQuizBusy = isQuizBusy,
                                    quizError = quizErr,
                                    onSelectQuizRoom = vm::selectQuizRoom,
                                    onOpenDeepLinkedQuizRoom = vm::openDeepLinkedQuizRoom,
                                    onGenerateAiQuizQuestions = vm::generateAiQuizQuestions,
                                    onClearQuizDraftQuestions = vm::clearQuizDraftQuestions,
                                    onLaunchQuizRoom = { nick, animal, title, topic, src, allF, picked, elim, sec, qs ->
                                        vm.launchQuizRoom(vm.currentUserId, nick, animal, title, topic, src, allF, picked, elim, sec, qs)
                                    },
                                    onJoinOrUpdateQuizRacer = vm::joinOrUpdateQuizRacer,
                                    onStartQuizRace = vm::startQuizRace,
                                    onSubmitQuizAnswer = vm::submitQuizAnswer,
                                    onAdvanceOrFinishQuiz = vm::advanceOrFinishQuiz,
                                    onShareQuizToGroupChat = vm::shareQuizToGroupChat,
                                    onShareQuizResultToFeed = vm::shareQuizResultToPublicFeed,
                                    onDeleteQuizRoom = vm::deleteQuizRoom,
                                    onQuizCopyFeedback = { msg -> vm.showBanner(msg) },
                                    onClearQuizError = vm::clearQuizError,
                                    deepLinkQuizTriggerNonce = deepLinkQuizTriggerNonce,
                                    onOpenFriends = { currentRoute = ROUTE_FRIENDS },
                                    onOpenQuizRoom = openQuizRoomFromLink,
                                    onStartQuestionRanking = vm::startQuestionRankingPhase,
                                    onShareQuizInviteToFeed = vm::shareQuizInviteToPublicFeed,
                                    onShareQuizScoresToGroupChat = vm::shareQuizScoresToGroupChat,
                                    onAutoSaveQuizResultToPrivateNote = { room, ranked ->
                                        notesVm.saveQuizResultNote(room, ranked, showBannerOnSaved = false)
                                    },
                                    onOpenQuizResultInPrivateNotes = { room, ranked ->
                                        notesVm.saveQuizResultNote(room, ranked, showBannerOnSaved = true)
                                        pendingQuizNoteId = "note_quiz_${room.id}"
                                        currentRoute = ROUTE_PRIVATE_NOTES
                                    }
                                )
                            }

                            ROUTE_VOICE -> {
                                val voicePosts by vm.voicePosts.collectAsStateWithLifecycle()
                                val selectedVoiceComments by vm.selectedVoiceComments.collectAsStateWithLifecycle()
                                com.example.ui.screens.VoiceScreen(
                                    voicePosts = voicePosts,
                                    comments = selectedVoiceComments,
                                    currentUserId = vm.currentUserId,
                                    followingIds = followingIds,
                                    isAdmin = vm.isAdmin,
                                    onSelectVoiceComments = vm::selectVoiceForComments,
                                    onPublishVoice = vm::publishVoicePost,
                                    onToggleLike = vm::toggleLikeVoicePost,
                                    onAddComment = vm::addVoiceComment,
                                    onDeleteVoice = vm::deleteVoicePost,
                                    onFollowAuthor = { uid ->
                                        writersById[uid]?.let { vm.toggleFollow(it) }
                                    },
                                    onAuthorClick = openWriterProfile,
                                    onBack = { currentRoute = ROUTE_HOME }
                                )
                            }

                            ROUTE_EVENTS -> {
                                val literaryEvents by vm.literaryEvents.collectAsStateWithLifecycle()
                                com.example.ui.screens.EventsScreen(
                                    events = literaryEvents,
                                    currentUserId = vm.currentUserId,
                                    isAdmin = vm.isAdmin,
                                    onCreateEvent = vm::createLiteraryEvent,
                                    onToggleRsvp = vm::toggleEventRsvp,
                                    onDeleteEvent = vm::deleteLiteraryEvent,
                                    onBack = { currentRoute = ROUTE_HOME }
                                )
                            }

                            ROUTE_COLLAB -> {
                                val collabProjects by vm.collabProjects.collectAsStateWithLifecycle()
                                com.example.ui.screens.CollabStudioScreen(
                                    projects = collabProjects,
                                    writers = writers,
                                    currentUserId = vm.currentUserId,
                                    onCreateProject = vm::createCollabProject,
                                    onAddContribution = vm::addCollabContribution,
                                    onPublishProject = vm::publishCollabProject,
                                    onDeleteProject = vm::deleteCollabProject,
                                    onBack = { currentRoute = ROUTE_HOME }
                                )
                            }

                            ROUTE_COLLECTIONS -> {
                                val collections by vm.collections.collectAsStateWithLifecycle()
                                com.example.ui.screens.CollectionsScreen(
                                    collections = collections,
                                    allPosts = allPosts,
                                    currentUserId = vm.currentUserId,
                                    onSaveCollection = vm::saveCollection,
                                    onTogglePostInCollection = vm::togglePostInCollection,
                                    onDeleteCollection = vm::deleteCollection,
                                    onOpenPost = { post -> notificationPostOverlay = post },
                                    onBack = { currentRoute = ROUTE_PROFILE }
                                )
                            }

                            ROUTE_ANALYTICS -> {
                                val creatorAnalytics by vm.creatorAnalytics.collectAsStateWithLifecycle()
                                val profileUiState by vm.currentUserProfile.collectAsStateWithLifecycle()
                                val followerProfiles = remember(followerIds, writersById) {
                                    followerIds.mapNotNull { writersById[it] }
                                        .sortedBy { it.displayName.lowercase() }
                                }
                                com.example.ui.screens.CreatorAnalyticsScreen(
                                    analytics = creatorAnalytics,
                                    followerProfiles = followerProfiles,
                                    isLoading = profileUiState is UiState.Loading || postsState is UiState.Loading,
                                    errorMessage = (profileUiState as? UiState.Error)?.message
                                        ?: (postsState as? UiState.Error)?.message,
                                    onOpenPost = { post -> notificationPostOverlay = post },
                                    onAuthorClick = openWriterProfile,
                                    onBack = { currentRoute = ROUTE_PROFILE }
                                )
                            }

                            ROUTE_MEMORIES -> com.example.ui.screens.MemoriesScreen(
                                memories = memoriesPosts,
                                onShareMemoryAgain = { post -> repostTarget = post },
                                onOpenPost = { post -> notificationPostOverlay = post },
                                onBack = { currentRoute = ROUTE_HOME }
                            )

                            ROUTE_PRIVATE_NOTES -> {
                                val activeUser = currentUser ?: UserProfile(userId = vm.currentUserId, displayName = "ANGELRYN User")
                                val friendProfiles = remember(writersById, friendIds, vm.currentUserId) {
                                    friendIds
                                        .asSequence()
                                        .filter { it.isNotBlank() && it != vm.currentUserId }
                                        .mapNotNull { writersById[it] }
                                        .toList()
                                }
                                val groupConversations = remember(conversationsState) {
                                    (conversationsState as? UiState.Success)?.data.orEmpty().filter { it.conversationType == "GROUP" }
                                }
                                com.example.ui.screens.PrivateNotesDashboardScreen(
                                    notesVm = notesVm,
                                    currentUser = activeUser,
                                    friends = friendProfiles,
                                    groupConversations = groupConversations,
                                    initialFormId = pendingNoteFormId,
                                    onConsumeInitialFormId = { pendingNoteFormId = null },
                                    initialNoteId = pendingQuizNoteId,
                                    onConsumeInitialNoteId = { pendingQuizNoteId = null },
                                    onSendFormToGroup = { convo, form ->
                                        vm.sendMessage(
                                            conversation = convo,
                                            text = com.example.data.formatNoteFormShareMessage(form.id, form.title)
                                        )
                                    },
                                    onPublishNoteToFeed = { note, colorKey, fontStyle, audience, caption, hashtags, onPostCreated ->
                                        val noteText = buildString {
                                            if (note.emoji.isNotBlank()) append("${note.emoji} ")
                                            if (note.title.isNotBlank()) appendLine(note.title)
                                            append(note.body)
                                            if (caption.isNotBlank()) {
                                                appendLine()
                                                appendLine()
                                                append(caption.trim())
                                            }
                                        }.trim()
                                        val quoteFontKey = when (fontStyle) {
                                            "SCRIPT" -> "CALLIGRAPHY"
                                            "LORA" -> "LITERARY"
                                            "SANS", "MONO" -> "MODERN"
                                            else -> "SERIF"
                                        }
                                        vm.createPost(
                                            postType = PostType.QUOTE_CARD,
                                            category = "Sticky Note",
                                            title = note.title.ifBlank { "Sticky Note" },
                                            body = noteText,
                                            quoteBackground = "sticky_$colorKey",
                                            quoteFontStyle = quoteFontKey,
                                            hashtags = hashtags,
                                            visibility = audience
                                        ) { res ->
                                            res.onSuccess { postId -> onPostCreated(postId) }
                                        }
                                    },
                                    onPublishNoteToStory = { note, colorKey, audience, musicTitle, musicArtist, musicVideoId ->
                                        val storyText = buildString {
                                            if (note.emoji.isNotBlank()) append("${note.emoji} ")
                                            if (note.title.isNotBlank()) appendLine(note.title)
                                            append(note.body)
                                        }.trim().take(800)
                                        vm.createStory(
                                            com.example.ui.screens.StoryDraftPayload(
                                                mediaType = "QUOTE",
                                                text = storyText,
                                                mediaData = note.imageData,
                                                mediaUri = null,
                                                extraMediaData = emptyList(),
                                                videoDurationSec = 0L,
                                                trimStartSec = 0L,
                                                trimEndSec = 0L,
                                                musicVideoId = musicVideoId,
                                                musicTitle = musicTitle,
                                                musicArtist = musicArtist,
                                                musicStartSec = 0L,
                                                stickers = note.stickers,
                                                subtitleText = note.noteDateLabel,
                                                bgTheme = "sticky_$colorKey",
                                                visibility = audience,
                                                hiddenFromUserIds = emptyList(),
                                                isHighlight = false,
                                                highlightTitle = ""
                                            )
                                        )
                                    },
                                    onBack = { currentRoute = ROUTE_PROFILE }
                                )
                            }

                            ROUTE_SETTINGS -> {
                                val myStaffRole by vm.myStaffRole.collectAsStateWithLifecycle()
                                val myRecoveryInquiries by vm.myRecoveryInquiries.collectAsStateWithLifecycle()
                                ProfileSettingsScreen(
                                    currentUser = currentUser,
                                    categories = categories,
                                    friendsCount = friendIds.size,
                                    pendingFriendRequests = pendingFriendRequestCount,
                                    unreadUserHelpCount = myHelpTickets.count { it.unreadByUser },
                                    pendingFounderHelpCount = if (vm.isAdmin) {
                                        adminHelpTickets.count { it.unreadByFounder || it.status == "VERIFIED_FOR_FOUNDER" }
                                    } else 0,
                                    isAdmin = vm.isAdmin,
                                    isPanelStaff = myStaffRole != null,
                                    myRecoveryInquiries = myRecoveryInquiries,
                                    paymentConfig = paymentConfig,
                                    privateBirthYear = privateAccount?.birthYear ?: 0L,
                                    seasonalAnimationsEnabled = seasonalAnimationsEnabled,
                                    celebrationAlertsEnabled = celebrationAlertsEnabled,
                                    onToggleSeasonalAnimations = { enabled -> vm.setSeasonalAnimationsEnabled(context, enabled) },
                                    onToggleCelebrationAlerts = { enabled -> vm.setCelebrationAlertsEnabled(context, enabled) },
                                    onUpdateBirthdaySettings = vm::updateBirthdaySettings,
                                    onUpdateProfileDetails = vm::updateProfileDetails,
                                    onOpenFriends = { currentRoute = ROUTE_FRIENDS },
                                    onOpenNglInbox = { currentRoute = ROUTE_NGL },
                                    onOpenVerificationCenter = { currentRoute = ROUTE_VERIFICATION },
                                    onOpenAiStudio = { currentRoute = ROUTE_AI_STUDIO },
                                    onOpenQuizGame = { currentRoute = ROUTE_QUIZ },
                                    onOpenNeedHelp = {
                                        vm.selectHelpTicket(null, isAdminViewer = false)
                                        vm.resetAngelHelpState()
                                        currentRoute = ROUTE_NEED_HELP
                                    },
                                    onOpenDeveloperProfile = { currentRoute = ROUTE_DEVELOPER_PROFILE },
                                    onOpenAdminDashboard = {
                                        adminInitialTab = "Analytics"
                                        currentRoute = ROUTE_ADMIN
                                    },
                                    onOpenStaffDesk = { currentRoute = ROUTE_STAFF_DESK },
                                    onDeactivateAccount = vm::deactivateMyAccount,
                                    onReactivateAccount = vm::reactivateMyAccount,
                                    onSubmitRecoveryInquiry = vm::submitAccountInquiry,
                                    securityMethodRaw = privateAccount?.securityMethod ?: "NONE",
                                    currentEmail = currentEmail,
                                    onSignOutWithOption = onSignOutWithOption,
                                    onSwitchAccountTo = onSwitchAccountTo,
                                    onSignOut = onSignOut,
                                    onBack = { currentRoute = ROUTE_PROFILE }
                                )
                            }

                            ROUTE_STAFF_DESK -> {
                                val myStaffRole by vm.myStaffRole.collectAsStateWithLifecycle()
                                val staffInquiries by vm.recoveryInquiries.collectAsStateWithLifecycle()
                                com.example.ui.screens.LimitedStaffDeskScreen(
                                    staffName = myStaffRole?.displayName ?: currentUser?.displayName ?: "Staff",
                                    usersCount = writers.size,
                                    postsCount = allPosts.size,
                                    onlineCount = onlineWriterIds.size,
                                    inquiries = staffInquiries,
                                    onStaffReply = vm::staffReplyInquiry,
                                    onBack = { currentRoute = ROUTE_SETTINGS }
                                )
                            }

                            ROUTE_NEED_HELP -> NeedHelpAndSupportScreen(
                                currentUser = currentUser,
                                tickets = myHelpTickets,
                                selectedTicketId = selectedHelpTicketId,
                                messages = selectedHelpMessages,
                                angelHelpState = angelHelpState,
                                onVerifyAndSubmitHelp = { concern ->
                                    vm.submitHelpRequestWithAngel(concern)
                                },
                                onResetAngelState = vm::resetAngelHelpState,
                                onSelectTicket = { ticketId ->
                                    vm.selectHelpTicket(ticketId, isAdminViewer = false)
                                },
                                onSendMessage = { ticket, text ->
                                    vm.sendHelpChatMessage(ticket, text, asFounder = false)
                                },
                                onBack = {
                                    vm.selectHelpTicket(null, isAdminViewer = false)
                                    currentRoute = ROUTE_SETTINGS
                                }
                            )

                            ROUTE_NGL -> NglInboxScreen(
                                currentUser = currentUser,
                                writers = writers,
                                blockedUserIds = blockedIds,
                                messagesState = anonymousMessagesState,
                                highlightedMessageId = highlightedNglMessageId,
                                onClearHighlight = { highlightedNglMessageId = null },
                                onSendAnonymousMessage = vm::sendAnonymousMessage,
                                onReplyMessage = vm::replyAnonymousMessage,
                                onShareToFeed = vm::shareAnonymousMessageAsPost,
                                onToggleBlockMessage = vm::toggleBlockAnonymousMessage,
                                onReportMessage = { msg ->
                                    reportTarget = ReportTarget(
                                        targetType = "ANON_MESSAGE",
                                        targetId = msg.id,
                                        targetOwnerId = msg.recipientId,
                                        label = "anonymous message"
                                    )
                                },
                                onDeleteMessage = vm::deleteAnonymousMessage,
                                onRevealSender = vm::revealAnonymousSender,
                                onUpdateNglSettings = vm::updateNglSettings,
                                onOpenVerificationCenter = { currentRoute = ROUTE_VERIFICATION },
                                onOpenAuthorProfile = openWriterProfile,
                                onCopyLinkFeedback = { vm.showBanner("Personal NGL link copied! Share it anywhere.") },
                                onBack = { currentRoute = ROUTE_SETTINGS },
                                onRetry = vm::retryAllStreams
                            )

                            ROUTE_VERIFICATION -> VerificationCenterScreen(
                                currentUser = currentUser,
                                paymentConfig = paymentConfig,
                                myRequests = myVerificationRequests,
                                onSubmitRequest = vm::submitVerificationRequest,
                                onOpenFounderBadgeInfo = { showFounderBadgeCard = true },
                                onBack = { currentRoute = ROUTE_SETTINGS }
                            )

                            ROUTE_DEVELOPER_PROFILE -> DeveloperProfileScreen(
                                developerProfile = developerProfile,
                                privateDetails = developerPrivateDetails,
                                isDeveloperOwner = vm.isAdmin,
                                onSaveDeveloperProfile = vm::saveDeveloperProfile,
                                onBack = { currentRoute = ROUTE_SETTINGS }
                            )

                            ROUTE_AI_STUDIO -> AiPoetryStudioScreen(
                                aiState = aiState,
                                onRunAi = vm::runAiAssistant,
                                onResetAi = vm::resetAiState,
                                onUseInComposer = { suggestedTitle, suggestedBody ->
                                    composerChallenge = null
                                    composerPostType = PostType.POEM
                                    composerDraftTitle = suggestedTitle
                                    composerDraftBody = suggestedBody
                                    composerDraftAiAssisted = true
                                    vm.resetAiState()
                                    showComposer = true
                                },
                                onBack = { currentRoute = ROUTE_HOME }
                            )

                            ROUTE_QUIZ -> QuizGameScreen(
                                quizState = quizState,
                                onGenerateQuiz = vm::generateAiQuiz,
                                onResetQuiz = vm::resetQuizState,
                                onBack = { currentRoute = ROUTE_HOME }
                            )

                            ROUTE_ADMIN -> if (vm.isAdmin) {
                                FounderPanelRoute(
                                    vm = vm,
                                    adminInitialTab = adminInitialTab,
                                    onAdminInitialTabChange = { adminInitialTab = it },
                                    onBack = {
                                        adminInitialTab = "Analytics"
                                        vm.selectHelpTicket(null, isAdminViewer = true)
                                        currentRoute = ROUTE_SETTINGS
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) {
                                    currentRoute = ROUTE_HOME
                                }
                            }
                            else -> LaunchedEffect(Unit) {
                                currentRoute = ROUTE_HOME
                            }
                        }
                    }
                }
            }
        }
    }

    var pyramidFriendHints by remember { mutableStateOf<Map<String, com.example.data.UserProfile>>(emptyMap()) }
    inspectWriterId?.let { writerId ->
        LaunchedEffect(writerId) {
            vm.recordProfileView(writerId)
        }
        val viewedPyramidConfig by vm.viewedProfilePyramidConfig.collectAsStateWithLifecycle()
        LaunchedEffect(viewedPyramidConfig.connectedFriendSummaries) {
            if (viewedPyramidConfig.connectedFriendSummaries.isNotEmpty()) {
                val decoded = viewedPyramidConfig.connectedFriendSummaries.mapNotNull { (uid, enc) ->
                    com.example.data.decodePyramidFriendSummary(uid, enc)?.let { uid to it }
                }.toMap()
                if (decoded.isNotEmpty()) {
                    pyramidFriendHints = pyramidFriendHints + decoded
                }
            }
        }
        val viewedPyramidMessages by vm.viewedProfilePyramidMessages.collectAsStateWithLifecycle()
        val viewedImpostorGames by vm.viewedImpostorGames.collectAsStateWithLifecycle()
        val viewedImpostorMessages by vm.viewedImpostorMessages.collectAsStateWithLifecycle()
        val selImpostorId by vm.selectedImpostorGameId.collectAsStateWithLifecycle()
        val writer = writersById[writerId] ?: run {
            val fromPost = allPosts.firstOrNull { it.authorId == writerId }
            val fromBook = allBooks.firstOrNull { it.authorId == writerId }
            val fromIncoming = incomingFriendRequests.firstOrNull { it.fromUserId == writerId }
            val fromOutgoing = sentFriendRequests.firstOrNull { it.toUserId == writerId }
            val fromPyramidSummary = viewedPyramidConfig.connectedFriendSummaries[writerId]?.let { encoded ->
                com.example.data.decodePyramidFriendSummary(writerId, encoded)
            } ?: pyramidFriendHints[writerId]
            val fallbackName = fromPost?.authorName
                ?: fromBook?.authorName
                ?: fromIncoming?.fromName
                ?: fromOutgoing?.toName
                ?: fromPyramidSummary?.displayName
                ?: "ANGELRYN Writer"
            val fallbackUsername = fromPost?.authorUsername
                ?: fromBook?.authorUsername
                ?: fromIncoming?.fromUsername
                ?: fromOutgoing?.toUsername
                ?: fromPyramidSummary?.username
                ?: "writer"
            val fallbackAvatar = fromPost?.authorAvatarKey
                ?: fromIncoming?.fromAvatarKey
                ?: fromOutgoing?.toAvatarKey
                ?: fromPyramidSummary?.avatarKey
                ?: "quill_navy"
            com.example.data.UserProfile(
                id = writerId,
                userId = writerId,
                username = fallbackUsername,
                displayName = fallbackName,
                bio = "Private portfolio or syncing writer details.",
                avatarKey = fallbackAvatar,
                publicAccount = false
            )
        }
        val outgoingReq = sentFriendRequests.firstOrNull { it.toUserId == writer.userId }
        val incomingReq = incomingFriendRequests.firstOrNull { it.fromUserId == writer.userId }
        val friendStatus = when {
            writer.userId in friendIds -> FriendStatus.FRIENDS
            incomingReq != null -> FriendStatus.INCOMING_PENDING
            outgoingReq != null -> FriendStatus.OUTGOING_PENDING
            else -> FriendStatus.NONE
        }
        LaunchedEffect(writer.userId) {
            vm.selectProfilePyramidOwner(writer.userId)
        }
        key(writerId) {
        WriterPortfolioDialog(
            writer = writer,
            currentUserId = vm.currentUserId,
            writerPosts = writerPosts,
            writerBooks = allBooks.filter { it.authorId == writer.userId },
            allPostsById = remember(allPosts) { allPosts.associateBy { it.id } },
            likedPosts = likedPosts,
            bookmarks = bookmarks,
            isFollowing = writer.userId in followingIds,
            isBlocked = writer.userId in blockedIds,
            isOnline = writer.userId in onlineWriterIds,
            friendStatus = friendStatus,
            onDismiss = {
                val previous = writerBackStack.lastOrNull()
                if (previous != null) {
                    writerBackStack = writerBackStack.dropLast(1)
                    inspectWriterId = previous
                    vm.selectWriter(previous)
                    vm.selectProfilePyramidOwner(previous)
                } else {
                    inspectWriterId = null
                    vm.selectWriter(null)
                    vm.selectProfilePyramidOwner(null)
                }
            },
            onToggleFollow = { vm.toggleFollow(writer) },
            onFriendAction = {
                when (friendStatus) {
                    FriendStatus.FRIENDS -> vm.unfriend(writer)
                    FriendStatus.INCOMING_PENDING -> incomingReq?.let { vm.acceptFriendRequest(it) }
                    FriendStatus.OUTGOING_PENDING -> outgoingReq?.let { vm.cancelFriendRequest(it.id) }
                    FriendStatus.NONE -> vm.sendFriendRequest(writer)
                }
            },
            onMessageClick = {
                writerBackStack = emptyList()
                inspectWriterId = null
                vm.selectWriter(null)
                vm.selectProfilePyramidOwner(null)
                vm.startConversationWith(writer) { convId ->
                    val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                    selectedConversation = existing ?: Conversation(
                        id = convId,
                        participantIds = listOf(vm.currentUserId, writer.userId).sorted(),
                        participantNames = mapOf(
                            vm.currentUserId to (currentUser?.displayName ?: "Me"),
                            writer.userId to writer.displayName
                        )
                    )
                    currentRoute = ROUTE_MESSAGES
                }
            },
            onOpenBook = { book ->
                writerBackStack = emptyList()
                inspectWriterId = null
                vm.selectWriter(null)
                vm.selectProfilePyramidOwner(null)
                openBookReader(book)
            },
            onToggleBlock = { vm.toggleBlockUser(writer.userId) },
            onReportUser = {
                writerBackStack = emptyList()
                inspectWriterId = null
                vm.selectWriter(null)
                vm.selectProfilePyramidOwner(null)
                reportTarget = ReportTarget(
                    targetType = "USER",
                    targetId = writer.userId,
                    targetOwnerId = writer.userId,
                    label = writer.displayName
                )
            },
            onReact = vm::toggleReaction,
            onReactionsClick = { post ->
                vm.selectPostForReactions(post.id)
                reactionsPost = post
            },
            onCommentClick = { post ->
                highlightedCommentId = null
                vm.selectPostForComments(post.id)
                commentsPost = post
            },
            pyramidConfig = viewedPyramidConfig,
            pyramidMessages = viewedPyramidMessages,
            writersById = writersById,
            friendIds = friendIds,
            onOpenFriendProfile = { uid ->
                if (uid == vm.currentUserId) {
                    writerBackStack = emptyList()
                    inspectWriterId = null
                    vm.selectWriter(null)
                    vm.selectProfilePyramidOwner(null)
                    currentRoute = ROUTE_PROFILE
                } else {
                    if (uid != writerId) {
                        writerBackStack = (writerBackStack + writerId).takeLast(12)
                    }
                    inspectWriterId = uid
                    vm.selectWriter(uid)
                    vm.selectProfilePyramidOwner(uid)
                }
            },
            onSendFriendRequest = vm::sendFriendRequest,
            onMessageFriend = { friend ->
                writerBackStack = emptyList()
                inspectWriterId = null
                vm.selectWriter(null)
                vm.selectProfilePyramidOwner(null)
                vm.startConversationWith(friend) { convId ->
                    val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                    selectedConversation = existing ?: Conversation(
                        id = convId,
                        participantIds = listOf(vm.currentUserId, friend.userId).sorted(),
                        participantNames = mapOf(
                            vm.currentUserId to (currentUser?.displayName ?: "Me"),
                            friend.userId to friend.displayName
                        )
                    )
                    currentRoute = ROUTE_MESSAGES
                }
            },
            onBlockFromPyramid = { u -> vm.toggleBlockUser(u.userId) },
            onSendPyramidMessage = { text, replyTo ->
                vm.sendProfilePyramidMessage(writer.userId, text, replyTo)
            },
            onMarkPyramidMessagesSeen = { msgs ->
                vm.markProfilePyramidMessagesSeen(writer.userId, msgs)
            },
            onDeletePyramidMessage = { msg ->
                vm.deleteProfilePyramidMessage(writer.userId, msg)
            },
            impostorGames = viewedImpostorGames,
            selectedImpostorGameId = selImpostorId,
            impostorMessages = viewedImpostorMessages,
            isImpostorBusy = vm.impostorBusy.collectAsStateWithLifecycle().value,
            impostorError = vm.impostorError.collectAsStateWithLifecycle().value,
            onSelectImpostorGame = vm::selectImpostorGame,
            onStartImpostorGame = { invited, topic, mins ->
                vm.startImpostorGame(writer.userId, invited, topic, mins)
            },
            onAcceptImpostorInvite = { game ->
                vm.acceptImpostorInvite(writer.userId, game)
            },
            onStartImpostorRound = { game, topic, mins ->
                vm.startImpostorRound(writer.userId, game, topic, mins)
            },
            onSubmitImpostorNoteCard = { game, note ->
                vm.submitImpostorNoteCard(writer.userId, game, note)
            },
            onFinishImpostorCluePhase = { game ->
                vm.finishImpostorCluePhase(writer.userId, game)
            },
            onJudgeImpostorWithMerlita = { game ->
                vm.judgeImpostorWithMerlita(writer.userId, game)
            },
            onStopImpostorGame = { game ->
                vm.stopImpostorGame(writer.userId, game)
            },
            onVoteImpostor = { game, suspectId ->
                vm.voteImpostor(writer.userId, game, suspectId)
            },
            onLeaveImpostorGame = { game ->
                vm.leaveImpostorGame(writer.userId, game)
            },
            onSendImpostorMessage = { game, text ->
                vm.sendImpostorClueMessage(writer.userId, game, text)
            },
            onClearImpostorError = vm::clearImpostorError,
            currentUserDisplayName = currentUser?.displayName?.ifBlank { "Racer" } ?: "Racer",
            groupConversations = remember(conversationsState) {
                (conversationsState as? UiState.Success)?.data?.filter { it.conversationType == "GROUP" }.orEmpty()
            },
            quizRooms = vm.pyramidQuizRooms.collectAsStateWithLifecycle().value,
            selectedQuizRoomId = vm.selectedQuizRoomId.collectAsStateWithLifecycle().value,
            quizQuestions = vm.selectedQuizQuestions.collectAsStateWithLifecycle().value,
            quizPlayers = vm.selectedQuizPlayers.collectAsStateWithLifecycle().value,
            quizAiDraftQuestions = vm.quizAiDraftQuestions.collectAsStateWithLifecycle().value,
            isQuizBusy = vm.quizBusy.collectAsStateWithLifecycle().value,
            quizError = vm.quizError.collectAsStateWithLifecycle().value,
            onSelectQuizRoom = vm::selectQuizRoom,
            onOpenDeepLinkedQuizRoom = vm::openDeepLinkedQuizRoom,
            onGenerateAiQuizQuestions = vm::generateAiQuizQuestions,
            onClearQuizDraftQuestions = vm::clearQuizDraftQuestions,
            onLaunchQuizRoom = { nick, animal, title, topic, src, allF, picked, elim, sec, qs ->
                vm.launchQuizRoom(writer.userId, nick, animal, title, topic, src, allF, picked, elim, sec, qs)
            },
            onJoinOrUpdateQuizRacer = vm::joinOrUpdateQuizRacer,
            onStartQuizRace = vm::startQuizRace,
            onSubmitQuizAnswer = vm::submitQuizAnswer,
            onAdvanceOrFinishQuiz = vm::advanceOrFinishQuiz,
            onShareQuizToGroupChat = vm::shareQuizToGroupChat,
            onShareQuizResultToFeed = vm::shareQuizResultToPublicFeed,
            onDeleteQuizRoom = vm::deleteQuizRoom,
            onQuizCopyFeedback = { msg -> vm.showBanner(msg) },
            onClearQuizError = vm::clearQuizError,
            deepLinkQuizTriggerNonce = deepLinkQuizTriggerNonce,
            onOpenQuizRoom = openQuizRoomFromLink,
            onStartQuestionRanking = vm::startQuestionRankingPhase,
            onShareQuizInviteToFeed = vm::shareQuizInviteToPublicFeed,
            onShareQuizScoresToGroupChat = vm::shareQuizScoresToGroupChat,
            onAutoSaveQuizResultToPrivateNote = { room, ranked ->
                notesVm.saveQuizResultNote(room, ranked, showBannerOnSaved = false)
            },
            onOpenQuizResultInPrivateNotes = { room, ranked ->
                notesVm.saveQuizResultNote(room, ranked, showBannerOnSaved = true)
                pendingQuizNoteId = "note_quiz_${room.id}"
                writerBackStack = emptyList()
                inspectWriterId = null
                vm.selectWriter(null)
                vm.selectProfilePyramidOwner(null)
                currentRoute = ROUTE_PRIVATE_NOTES
            },
            onBookmarkClick = vm::toggleBookmark,
            onSharePost = { post -> vm.sharePost(post.id) },
            onRepostPost = { post -> repostTarget = post },
            onReportPost = { post ->
                reportTarget = ReportTarget(
                    targetType = "POST",
                    targetId = post.id,
                    targetOwnerId = post.authorId,
                    label = post.title.ifBlank { "this post" }
                )
            },
            onCopyFeedback = { vm.showBanner("Verse copied to clipboard.") },
            onWatchReel = {
                writerBackStack = emptyList()
                inspectWriterId = null
                vm.selectWriter(null)
                vm.selectProfilePyramidOwner(null)
                currentRoute = ROUTE_VIDEOS
            },
            onBadgeClick = { tier, owner -> handleBadgeClick(tier, owner) },
            onSendAnonymousWhisper = { target ->
                nglRecipientTarget = target
            }
        )
        }
    }

    if (showComposer) {
        PostComposerSheet(
            categories = categories,
            aiState = aiState,
            currentUserId = currentUser?.userId.orEmpty(),
            initialPostType = composerPostType,
            initialTitle = composerDraftTitle,
            initialBody = composerDraftBody,
            initialAiAssisted = composerDraftAiAssisted,
            initialChallengeId = composerChallenge?.id,
            initialChallengeTitle = composerChallenge?.title,
            onRunAi = vm::runAiAssistant,
            onResetAi = vm::resetAiState,
            onDismiss = {
                showComposer = false
                composerDraftTitle = ""
                composerDraftBody = ""
                composerDraftAiAssisted = false
            },
            onPublish = { type, category, title, body, hashtags, quoteBackground, quoteFontStyle, mediaType, mediaData, mediaUri, videoDurationSec, bookTitle, aiAssisted, visibility, onResult ->
                vm.createPost(
                    postType = type,
                    category = category,
                    title = title,
                    body = body,
                    quoteBackground = quoteBackground,
                    quoteFontStyle = quoteFontStyle,
                    mediaType = mediaType,
                    mediaData = mediaData,
                    mediaUri = mediaUri,
                    videoDurationSec = videoDurationSec,
                    hashtags = hashtags,
                    challengeId = composerChallenge?.id,
                    bookTitle = bookTitle,
                    aiAssisted = aiAssisted,
                    visibility = visibility,
                    onResult = { res ->
                        onResult(res)
                        if (res.isSuccess) {
                            showComposer = false
                            composerChallenge = null
                            composerDraftTitle = ""
                            composerDraftBody = ""
                            composerDraftAiAssisted = false
                        }
                    }
                )
            }
        )
    }

    reactionsPost?.let { post ->
        val livePost = allPosts.firstOrNull { it.id == post.id } ?: post
        PostReactionsBottomSheet(
            post = livePost,
            reactions = postReactions,
            writersById = writersById,
            onDismiss = {
                reactionsPost = null
                vm.selectPostForReactions(null)
            },
            onUserClick = openWriterProfile
        )
    }

    commentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            comments = comments,
            highlightedCommentId = highlightedCommentId,
            writersById = writersById,
            currentUserId = vm.currentUserId,
            onAuthorClick = openWriterProfile,
            onDeleteComment = { comment -> vm.deleteComment(post.id, comment.id) },
            onDismiss = {
                commentsPost = null
                highlightedCommentId = null
                vm.selectPostForComments(null)
            },
            onSendComment = { text, parentId, replyToAuthorId ->
                vm.addComment(post, text, parentId, replyToAuthorId)
            }
        )
    }

    notificationPostOverlay?.let { post ->
        PoemReaderDialog(
            post = post,
            onDismiss = { notificationPostOverlay = null }
        )
    }

    repostTarget?.let { post ->
        RepostPostDialog(
            post = post,
            onDismiss = { repostTarget = null },
            onConfirmRepost = { commentary, visibility ->
                vm.repostPost(post, commentary, visibility)
                repostTarget = null
            }
        )
    }

    nglRecipientTarget?.let { target ->
        SendAnonymousMessageDialog(
            recipient = target,
            onDismiss = { nglRecipientTarget = null },
            onSend = { text, consented, needsHelp ->
                vm.sendAnonymousMessage(target, text, consented, needsHelp) {
                    nglRecipientTarget = null
                }
            }
        )
    }

    if (showFounderBadgeCard) {
        val founderUserAvatar = writers.firstOrNull {
            it.verifiedBadgeTier == VerifiedBadgeTier.GOLD.name ||
                it.username.equals(FOUNDER_USERNAME, ignoreCase = true)
        }?.avatarData ?: currentUser?.takeIf { isFounderAdminEmail(vm.currentUserEmail) }?.avatarData
        FounderOfficialBadgeDialog(
            developerProfile = developerProfile,
            founderAvatarData = founderUserAvatar,
            onOpenFullDeveloperProfile = { currentRoute = ROUTE_DEVELOPER_PROFILE },
            onDismiss = { showFounderBadgeCard = false }
        )
    }

    blueBadgeInfoTarget?.let { target ->
        BlueVerifiedInfoDialog(
            displayName = target.displayName,
            username = target.username,
            onOpenVerificationCenter = { currentRoute = ROUTE_VERIFICATION },
            onDismiss = { blueBadgeInfoTarget = null }
        )
    }

    reportTarget?.let { target ->
        ReportDialog(
            targetLabel = target.label,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                vm.submitReport(target.targetType, target.targetId, target.targetOwnerId, reason)
                reportTarget = null
            }
        )
    }

    if (showGlobalSearch) {
        val allConversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
        val searchVoicePosts by vm.voicePosts.collectAsStateWithLifecycle()
        val searchEvents by vm.literaryEvents.collectAsStateWithLifecycle()
        val wilmaState by vm.wilmaUiState.collectAsStateWithLifecycle()
        GlobalSearchDialog(
            currentUserId = vm.currentUserId,
            writers = writers,
            posts = allPosts,
            books = allBooks,
            groups = (allConversations + featuredGroups).distinctBy { it.id },
            followingIds = followingIds,
            friendIds = friendIds,
            pendingOutgoingIds = pendingOutgoingIds,
            blockedUserIds = blockedIds,
            onlineWriterIds = onlineWriterIds,
            onDismiss = { showGlobalSearch = false },
            onAuthorClick = openWriterProfile,
            onFollowClick = vm::toggleFollow,
            onAddFriend = vm::sendFriendRequest,
            onMessageWriter = { targetWriter ->
                vm.startConversationWith(targetWriter) { convId ->
                    val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                    selectedConversation = existing ?: Conversation(
                        id = convId,
                        participantIds = listOf(vm.currentUserId, targetWriter.userId).sorted(),
                        participantNames = mapOf(
                            vm.currentUserId to (currentUser?.displayName ?: "Me"),
                            targetWriter.userId to targetWriter.displayName
                        )
                    )
                    currentRoute = ROUTE_MESSAGES
                }
            },
            onOpenBook = openBookReader,
            onOpenGroup = { fg ->
                if (vm.currentUserId in fg.participantIds) {
                    selectedConversation = fg
                    vm.selectConversation(fg.id)
                    currentRoute = ROUTE_MESSAGES
                } else {
                    vm.joinFeaturedGroup(fg) { joined ->
                        selectedConversation = joined
                        currentRoute = ROUTE_MESSAGES
                    }
                }
            },
            onOpenReel = { currentRoute = ROUTE_VIDEOS },
            onBadgeClick = { tier, owner -> handleBadgeClick(tier, owner) },
            voicePosts = searchVoicePosts,
            events = searchEvents,
            onOpenVoice = { currentRoute = ROUTE_VOICE },
            onOpenEvents = { currentRoute = ROUTE_EVENTS },
            wilmaUiState = wilmaState,
            onAskWilma = vm::askWilmaSearch,
            onDismissWilma = vm::dismissWilma,
            onOpenAngelAi = { currentRoute = ROUTE_AI_STUDIO },
            onOpenMerlitaPyramid = { currentRoute = ROUTE_PROFILE }
        )
    }

    if (showHubSheet) {
        AngelrynHubBottomSheet(
            isAdmin = vm.isAdmin,
            pendingFriendRequestCount = pendingFriendRequestCount,
            activeLiveCount = activeLiveCount,
            onDismiss = { showHubSheet = false },
            onOpenFriends = { currentRoute = ROUTE_FRIENDS },
            onOpenLiveBattle = { currentRoute = ROUTE_LIVE },
            onOpenVideos = { currentRoute = ROUTE_VIDEOS },
            onOpenNgl = { currentRoute = ROUTE_NGL },
            onOpenQuoteStudio = { currentRoute = ROUTE_QUOTE_STUDIO },
            onOpenAiStudio = { currentRoute = ROUTE_AI_STUDIO },
            onOpenQuiz = { currentRoute = ROUTE_QUIZ },
            onOpenChallenges = { currentRoute = ROUTE_CHALLENGES },
            onOpenVerification = { currentRoute = ROUTE_VERIFICATION },
            onOpenFounderStory = { currentRoute = ROUTE_DEVELOPER_PROFILE },
            onOpenAdminPanel = { currentRoute = ROUTE_ADMIN },
            onOpenVoice = { currentRoute = ROUTE_VOICE },
            onOpenCollab = { currentRoute = ROUTE_COLLAB },
            onOpenEvents = { currentRoute = ROUTE_EVENTS },
            onOpenCollections = { currentRoute = ROUTE_COLLECTIONS },
            onOpenAnalytics = { currentRoute = ROUTE_ANALYTICS },
            onOpenMemories = { currentRoute = ROUTE_MEMORIES },
            onOpenCloseFriends = { showCloseFriends = true }
        )
    }

    if (showCreateStory) {
        com.example.ui.screens.CreateStoryDialog(
            closeFriendsCount = privateAccount?.closeFriendIds?.size ?: 0,
            onDismiss = { showCreateStory = false },
            onShare = vm::createStory
        )
    }

    activeStory?.let { raw ->
        val viewerHandle = currentUser?.username.orEmpty()
        val activeGroups = remember(stories, vm.currentUserId, followingIds, viewerHandle, raw.isHighlight, raw.id) {
            val visibleActiveStories = stories.filter {
                it.isActiveNow() && it.canUserView(vm.currentUserId, followingIds, viewerUsername = viewerHandle)
            }
            val baseGroups = groupStoriesByAuthor(visibleActiveStories, vm.currentUserId)
            if (baseGroups.any { g -> g.stories.any { it.id == raw.id } }) {
                baseGroups
            } else {
                val highlightsForAuthor = stories
                    .filter { it.authorId == raw.authorId && (it.isHighlight || it.id == raw.id) }
                    .sortedBy { it.createdAt?.seconds ?: 0L }
                    .ifEmpty { listOf(raw) }
                listOf(
                    StoryGroup(
                        authorId = raw.authorId,
                        authorName = raw.authorName,
                        authorAvatarKey = raw.authorAvatarKey,
                        authorAvatarData = raw.authorAvatarData,
                        stories = highlightsForAuthor
                    )
                )
            }
        }
        val selectedStoryReplies by vm.selectedStoryReplies.collectAsStateWithLifecycle()
        com.example.ui.screens.StoryViewerDialog(
            storyGroups = activeGroups,
            initialAuthorId = raw.authorId,
            initialStoryId = raw.id,
            replies = selectedStoryReplies,
            currentUserId = vm.currentUserId,
            writersById = writersById,
            onActiveStoryChanged = { current -> vm.selectStoryForReplies(current.id) },
            onDismiss = {
                activeStory = null
                vm.selectStoryForReplies(null)
            },
            onMarkViewed = vm::markStoryViewed,
            onReactBatch = vm::reactToStoryBatch,
            onSendReply = vm::sendStoryReply,
            onToggleHighlight = vm::toggleStoryHighlight,
            onDelete = vm::deleteStory
        )
    }

    if (showCloseFriends) {
        com.example.ui.screens.CloseFriendsDialog(
            writers = writers,
            currentUserId = vm.currentUserId,
            closeFriendIds = privateAccount?.closeFriendIds.orEmpty(),
            onToggleCloseFriend = vm::toggleCloseFriend,
            onDismiss = { showCloseFriends = false }
        )
    }

    if (showProfileCustomize && currentUser != null) {
        com.example.ui.screens.ProfileCustomizationDialog(
            profile = currentUser,
            myPosts = myPosts,
            myBooks = myBooks,
            onSave = vm::updateProfileCustomization,
            onDismiss = { showProfileCustomize = false }
        )
    }

    translateTargetPost?.let { post ->
        com.example.ui.screens.PoemTranslationDialog(
            post = post,
            translationState = translationState,
            onTranslate = vm::translatePoem,
            onDismiss = {
                translateTargetPost = null
                vm.resetTranslationState()
            }
        )
    }

    saveCollectionTargetPost?.let { post ->
        val collections by vm.collections.collectAsStateWithLifecycle()
        com.example.ui.screens.SaveToCollectionDialog(
            post = post,
            collections = collections,
            currentUserId = vm.currentUserId,
            onTogglePost = vm::togglePostInCollection,
            onCreateCollection = vm::saveCollection,
            onDismiss = { saveCollectionTargetPost = null }
        )
    }
    }
}

@Composable
private fun MessagesTabRoute(
    vm: AngelrynViewModel,
    currentUser: UserProfile?,
    blockedIds: List<String>,
    selectedConversation: Conversation?,
    onSelectedConversationChange: (Conversation?) -> Unit,
    onOpenFriendsHub: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onOpenPoemComposer: (title: String, body: String) -> Unit,
    onOpenNoteForm: (String) -> Unit = {},
    onOpenQuizRoom: (String) -> Unit = {},
    onReportTarget: (ReportTarget) -> Unit
) {
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val featuredGroups by vm.featuredGroups.collectAsStateWithLifecycle()
    val writersState by vm.writersState.collectAsStateWithLifecycle()
    val postsState by vm.postsState.collectAsStateWithLifecycle()
    val booksState by vm.booksState.collectAsStateWithLifecycle()
    val friendIds by vm.friendIds.collectAsStateWithLifecycle()
    val onlineWriters by vm.onlineWriters.collectAsStateWithLifecycle()
    val incomingFriendRequests by vm.incomingFriendRequests.collectAsStateWithLifecycle()
    val sentFriendRequests by vm.sentFriendRequests.collectAsStateWithLifecycle()
    val directMessages by vm.selectedMessages.collectAsStateWithLifecycle()
    val groupPolls by vm.selectedGroupPolls.collectAsStateWithLifecycle()
    val collabPoems by vm.selectedCollabPoems.collectAsStateWithLifecycle()
    val dailyQuestions by vm.selectedDailyQuestions.collectAsStateWithLifecycle()
    val readingRoomItems by vm.selectedReadingRoomItems.collectAsStateWithLifecycle()
    val groupEvents by vm.selectedGroupEvents.collectAsStateWithLifecycle()
    val poemRequests by vm.selectedPoemRequests.collectAsStateWithLifecycle()

    val isAngelAiOpen by vm.isAngelAiOpen.collectAsStateWithLifecycle()
    val angelAiConfig by vm.angelAiConfig.collectAsStateWithLifecycle()
    val angelAiMeta by vm.angelAiMeta.collectAsStateWithLifecycle()
    val angelAiThreads by vm.angelAiThreads.collectAsStateWithLifecycle()
    val angelAiMessages by vm.angelAiMessages.collectAsStateWithLifecycle()
    val angelAiTodayUsage by vm.angelAiTodayUsage.collectAsStateWithLifecycle()
    val isAngelAiGenerating by vm.isAngelAiGenerating.collectAsStateWithLifecycle()
    val angelAiStreamingText by vm.angelAiStreamingText.collectAsStateWithLifecycle()
    val angelAiErrorMessage by vm.angelAiErrorMessage.collectAsStateWithLifecycle()
    val angelAiGroupTypingConvId by vm.angelAiGroupTypingConvId.collectAsStateWithLifecycle()
    val isAngelAiHiddenFromInbox by vm.isAngelAiHiddenFromInbox.collectAsStateWithLifecycle()

    val writers = (writersState as? UiState.Success)?.data.orEmpty()
    val writersById = remember(writers, currentUser) {
        buildMap {
            writers.forEach { put(it.userId, it) }
            currentUser?.let { put(it.userId, it) }
        }
    }
    val onlineWriterIds = remember(onlineWriters) { onlineWriters.map { it.userId }.toSet() }
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val allBooks = (booksState as? UiState.Success)?.data.orEmpty()
    val pendingOutgoingIds = remember(sentFriendRequests) { sentFriendRequests.map { it.toUserId }.toSet() }
    val incomingRequestIds = remember(incomingFriendRequests) { incomingFriendRequests.map { it.fromUserId }.toSet() }

    MessagesScreen(
        currentUserId = vm.currentUserId,
        conversationsState = conversationsState,
        featuredGroups = featuredGroups,
        writers = writers,
        friendIds = friendIds,
        onlineWriters = onlineWriters,
        onlineWriterIds = onlineWriterIds,
        writersById = writersById,
        shareablePosts = allPosts.filter { it.authorId !in blockedIds },
        shareableBooks = allBooks.filter { it.authorId !in blockedIds },
        selectedConversation = selectedConversation,
        messages = directMessages,
        groupPolls = groupPolls,
        collabPoems = collabPoems,
        dailyQuestions = dailyQuestions,
        readingRoomItems = readingRoomItems,
        groupEvents = groupEvents,
        poemRequests = poemRequests,
        pendingOutgoingIds = pendingOutgoingIds,
        incomingRequestIds = incomingRequestIds,
        onSelectConversation = { conv ->
            if (conv != null) vm.closeAngelAiChat()
            onSelectedConversationChange(conv)
            vm.selectConversation(conv?.id)
        },
        onStartChatWith = { targetWriter ->
            vm.startConversationWith(targetWriter) { convId ->
                val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                onSelectedConversationChange(
                    existing ?: Conversation(
                        id = convId,
                        participantIds = listOf(vm.currentUserId, targetWriter.userId).sorted(),
                        participantNames = mapOf(
                            vm.currentUserId to (currentUser?.displayName ?: "Me"),
                            targetWriter.userId to targetWriter.displayName
                        )
                    )
                )
            }
        },
        onCreateGroupChat = { name, desc, avatarData, members ->
            vm.createGroupChat(name, desc, avatarData, members) { convId ->
                val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                onSelectedConversationChange(
                    existing ?: Conversation(
                        id = convId,
                        conversationType = "GROUP",
                        groupName = name,
                        groupDescription = desc,
                        groupAvatarData = avatarData,
                        participantIds = (members.map { it.userId } + vm.currentUserId).distinct(),
                        createdBy = vm.currentUserId,
                        adminIds = listOf(vm.currentUserId)
                    )
                )
            }
        },
        onJoinGroupByCode = { code ->
            vm.joinGroupByInviteCode(code) { joined ->
                onSelectedConversationChange(joined)
            }
        },
        onJoinFeaturedGroup = { fg ->
            vm.joinFeaturedGroup(fg) { joined ->
                onSelectedConversationChange(joined)
            }
        },
        onOpenFriendsHub = onOpenFriendsHub,
        onAddFriend = vm::sendFriendRequest,
        onAuthorClick = onAuthorClick,
        onSendMessage = vm::sendMessage,
        onToggleReaction = vm::toggleMessageReaction,
        onTogglePinMessage = vm::togglePinMessage,
        onMarkMessagesSeen = vm::markMessagesSeen,
        onEditMessage = vm::editMessage,
        onMarkConversationRead = vm::markConversationRead,
        onSetTypingStatus = vm::setTypingStatus,
        onDeleteMessage = vm::deleteMessage,
        onToggleBlock = vm::toggleBlockConversation,
        onTogglePinConversation = vm::togglePinConversation,
        onToggleArchiveConversation = vm::toggleArchiveConversation,
        onToggleMuteConversation = vm::toggleMuteConversation,
        onUpdateGroupDetails = vm::updateGroupDetails,
        onUpdateGroupAvatar = vm::updateGroupAvatarOnly,
        onUpdateMemberNickname = vm::updateMemberNickname,
        onAddMemberToGroup = vm::addMemberToGroup,
        onRemoveMemberFromGroup = vm::removeMemberFromGroup,
        onSetGroupMemberRole = vm::setGroupMemberRole,
        onLeaveGroup = { conv ->
            vm.leaveGroup(conv) {
                onSelectedConversationChange(null)
            }
        },
        onCreateGroupPoll = vm::createGroupPoll,
        onVotePoll = vm::voteInPoll,
        onClosePoll = vm::closeGroupPoll,
        onStartCollabPoem = vm::createCollaborativePoem,
        onAddStanza = vm::addStanzaToPoem,
        onPostDailyQuestion = vm::postDailyQuestion,
        onAnswerDailyQuestion = vm::answerDailyQuestion,
        onShareToReadingRoom = vm::shareToReadingRoom,
        onCreateGroupEvent = vm::createGroupEvent,
        onToggleEventRsvp = vm::toggleEventRsvp,
        onRequestMessageToPoem = { conv, msg ->
            vm.requestMessageToPoem(conv, msg) { approvedText ->
                onOpenPoemComposer("Inspired by a Whisper", approvedText)
            }
        },
        onRespondPoemRequest = vm::respondPoemPermissionRequest,
        onOpenPoemDraftFromMessage = { msgText ->
            onOpenPoemComposer("Inspired by Circle", msgText)
        },
        onOpenNoteForm = onOpenNoteForm,
        onOpenQuizRoom = onOpenQuizRoom,
        onReportUser = { userId ->
            onReportTarget(
                ReportTarget(
                    targetType = "USER",
                    targetId = userId,
                    targetOwnerId = userId,
                    label = "this user"
                )
            )
        },
        onReportGroup = { grp ->
            onReportTarget(
                ReportTarget(
                    targetType = "GROUP",
                    targetId = grp.id,
                    targetOwnerId = grp.createdBy,
                    label = grp.groupName.ifBlank { "this group" }
                )
            )
        },
        onCopyFeedback = { vm.showBanner("Group invite link copied to clipboard.") },
        onRetry = vm::retryAllStreams,
        isAngelAiOpen = isAngelAiOpen,
        angelAiConfig = angelAiConfig,
        angelAiMeta = angelAiMeta,
        angelAiThreads = angelAiThreads,
        angelAiMessages = angelAiMessages,
        angelAiTodayUsage = angelAiTodayUsage,
        isAngelAiGenerating = isAngelAiGenerating,
        angelAiStreamingText = angelAiStreamingText,
        angelAiErrorMessage = angelAiErrorMessage,
        onOpenAngelAi = {
            onSelectedConversationChange(null)
            vm.openAngelAiChat()
        },
        onCloseAngelAi = vm::closeAngelAiChat,
        onMarkAngelAiRead = vm::markAngelAiRead,
        onSendAngelAiMessage = vm::sendAngelAiMessage,
        onRegenerateAngelAiMessage = vm::regenerateAngelAiMessage,
        onRetryAngelAiMessage = vm::retryLastAngelAiMessage,
        onDeleteAngelAiMessage = vm::deleteAngelAiMessage,
        onClearAngelAiConversation = vm::clearAngelAiConversation,
        onStartNewAngelAiConversation = vm::startNewAngelAiConversation,
        isAngelAiHiddenFromInbox = isAngelAiHiddenFromInbox,
        onSwitchAngelAiThread = vm::switchAngelAiThread,
        onDeleteAngelAiThread = vm::deleteAngelAiThread,
        onHideAngelAiFromInbox = vm::hideAngelAiFromInbox,
        onRefreshAngelAiHistory = vm::retryAngelAiStreams,
        onAngelAiCopyFeedback = { msg -> vm.showBanner(msg) },
        angelAiGroupTypingConvId = angelAiGroupTypingConvId
    )
}

@Composable
private fun FounderPanelRoute(
    vm: AngelrynViewModel,
    adminInitialTab: String,
    onAdminInitialTabChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val adminUsers by vm.adminAllUsers.collectAsStateWithLifecycle()
    val adminPosts by vm.adminAllPosts.collectAsStateWithLifecycle()
    val adminBooks by vm.adminAllBooks.collectAsStateWithLifecycle()
    val adminGroups by vm.adminAllGroups.collectAsStateWithLifecycle()
    val reports by vm.reportsState.collectAsStateWithLifecycle()
    val challengesState by vm.challengesState.collectAsStateWithLifecycle()
    val allChallenges = (challengesState as? UiState.Success)?.data ?: emptyList()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val adminAnonMessages by vm.adminAnonymousMessages.collectAsStateWithLifecycle()
    val adminAnonSafetyMap by vm.adminAnonSafetyMap.collectAsStateWithLifecycle()
    val adminHelpTickets by vm.adminHelpTickets.collectAsStateWithLifecycle()
    val selectedHelpTicketId by vm.selectedHelpTicketId.collectAsStateWithLifecycle()
    val selectedHelpMessages by vm.selectedHelpMessages.collectAsStateWithLifecycle()
    val paymentConfig by vm.paymentConfig.collectAsStateWithLifecycle()
    val adminVerificationRequests by vm.adminVerificationRequests.collectAsStateWithLifecycle()
    val founderBriefingState by vm.founderBriefingState.collectAsStateWithLifecycle()
    val seasonalEvents by vm.seasonalEvents.collectAsStateWithLifecycle()
    val weeklyAwards by vm.weeklyAwards.collectAsStateWithLifecycle()
    val angelAiConfig by vm.angelAiConfig.collectAsStateWithLifecycle()
    val founderAngelAiStats by vm.founderAngelAiStats.collectAsStateWithLifecycle()
    val founderAngelAiErrors by vm.founderAngelAiErrors.collectAsStateWithLifecycle()
    val cyberSecurityEvents by vm.cyberSecurityEvents.collectAsStateWithLifecycle()
    val cyberBlackBoxEntries by vm.cyberBlackBoxEntries.collectAsStateWithLifecycle()
    val cyberCommandHistory by vm.cyberCommandHistory.collectAsStateWithLifecycle()
    val cyberDiagnosticReport by vm.cyberDiagnosticReport.collectAsStateWithLifecycle()
    val cyberDiagnosticRunning by vm.cyberDiagnosticRunning.collectAsStateWithLifecycle()
    val panelStaffMembers by vm.panelStaffMembers.collectAsStateWithLifecycle()
    val recoveryInquiries by vm.recoveryInquiries.collectAsStateWithLifecycle()

    FounderControlPanelScreen(
        users = adminUsers,
        posts = adminPosts,
        books = adminBooks,
        groups = adminGroups,
        reports = reports,
        challenges = allChallenges,
        announcements = announcements,
        anonymousMessages = adminAnonMessages,
        safetyAuditMap = adminAnonSafetyMap,
        helpTickets = adminHelpTickets,
        selectedHelpTicketId = selectedHelpTicketId,
        helpMessages = selectedHelpMessages,
        initialSection = adminInitialTab,
        rawPaymentConfig = paymentConfig,
        verificationRequests = adminVerificationRequests,
        founderBriefingState = founderBriefingState,
        onGenerateBriefing = vm::generateFounderBriefing,
        onResetBriefing = vm::resetFounderBriefing,
        onSavePaymentConfig = vm::adminSavePaymentConfig,
        onReviewVerificationRequest = vm::adminReviewVerificationRequest,
        onGrantFreeBlueBadge = vm::adminGrantFreeBlueBadge,
        onRevokeBadge = vm::adminRevokeVerificationBadge,
        onToggleBlueBadgeAccess = vm::adminToggleBlueBadgeAccess,
        onNominateUser = vm::adminNominateUser,
        onAwardWriter = vm::adminAwardWriter,
        onToggleFeatureUser = vm::adminToggleUserFeatured,
        onToggleRestrictUser = vm::adminToggleUserRestricted,
        onToggleSuspendUser = vm::adminToggleUserSuspended,
        onToggleFeaturePost = vm::adminToggleFeaturedPost,
        onToggleHidePost = vm::adminToggleHidePost,
        onDeletePost = vm::adminDeletePost,
        onToggleFeatureBook = vm::adminToggleFeaturedBook,
        onToggleHideBook = vm::adminToggleHideBook,
        onDeleteBook = vm::adminDeleteBook,
        onToggleFeatureGroup = vm::adminToggleFeaturedGroup,
        onModerateAnonymousMessage = vm::adminModerateAnonymousMessage,
        onHelpAnonymousUser = { msg, audit ->
            vm.adminOpenHelpForAnonymousSender(msg, audit) {
                onAdminInitialTabChange("HelpInbox")
            }
        },
        onSelectHelpTicket = { ticketId ->
            vm.selectHelpTicket(ticketId, isAdminViewer = true)
        },
        onSendHelpReply = { ticket, text ->
            vm.sendHelpChatMessage(ticket, text, asFounder = true)
        },
        onUpdateHelpTicketStatus = vm::adminUpdateHelpTicketStatus,
        onResolveReport = vm::adminResolveReport,
        onDeleteReport = vm::adminDeleteReport,
        onCreateChallenge = vm::createChallenge,
        onSetChallengeStatus = vm::adminSetChallengeStatus,
        onDeleteChallenge = vm::adminDeleteChallenge,
        onCreateCategory = vm::adminAddCategory,
        onPublishAnnouncement = vm::adminPublishAnnouncement,
        onToggleAnnouncementActive = vm::adminToggleAnnouncementActive,
        onDeleteAnnouncement = vm::adminDeleteAnnouncement,
        seasonalEvents = seasonalEvents,
        onSaveSeasonalEvent = vm::saveSeasonalEvent,
        onDeleteSeasonalEvent = vm::deleteSeasonalEvent,
        weeklyAwards = weeklyAwards,
        onSaveWeeklyAward = vm::adminSaveWeeklyAward,
        onDeleteWeeklyAward = vm::adminDeleteWeeklyAward,
        angelAiConfig = angelAiConfig,
        angelAiDailyStats = founderAngelAiStats,
        angelAiErrors = founderAngelAiErrors,
        onSaveAngelAiConfig = vm::adminSaveAngelAiConfig,
        onClearAngelAiErrors = vm::adminClearAngelAiErrors,
        cyberSecurityEvents = cyberSecurityEvents,
        cyberBlackBoxEntries = cyberBlackBoxEntries,
        cyberCommandHistory = cyberCommandHistory,
        cyberDiagnosticReport = cyberDiagnosticReport,
        cyberDiagnosticRunning = cyberDiagnosticRunning,
        onRunShadowDiagnostics = vm::runShadowCyberDiagnostics,
        onReviewShadowEvent = vm::reviewShadowCyberEvent,
        onLogShadowEvent = vm::logShadowCyberEvent,
        onRecordShadowCommand = vm::recordShadowCyberCommand,
        panelStaffMembers = panelStaffMembers,
        recoveryInquiries = recoveryInquiries,
        onInviteStaff = vm::invitePanelStaff,
        onRemoveStaff = vm::removePanelStaff,
        onStaffReplyInquiry = vm::staffReplyInquiry,
        onFounderRestoreAccount = vm::founderRestoreUserAccount,
        onFounderCloseInquiry = vm::founderCloseInquiry,
        onBack = onBack
    )
}

@Composable
private fun HomeTabRoute(
    vm: AngelrynViewModel,
    currentUser: UserProfile?,
    blockedIds: List<String>,
    writersById: Map<String, UserProfile>,
    onlineWriterIds: Set<String>,
    activeLiveCount: Int,
    openWriterProfile: (String) -> Unit,
    handleBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit,
    onOpenHubSheet: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenComposer: (PostType) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenReactions: (Post) -> Unit,
    onOpenComments: (Post) -> Unit,
    onOpenRepost: (Post) -> Unit,
    onOpenReport: (ReportTarget) -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenStory: (com.example.data.StoryItem) -> Unit,
    onOpenCloseFriends: () -> Unit,
    onOpenTranslate: (Post) -> Unit,
    onOpenSaveCollection: (Post) -> Unit,
    onEnterPyramidRoom: (String) -> Unit,
    onRequestJoinPyramid: (String) -> Unit,
    onOpenQuizRoom: (String) -> Unit
) {
    val postsState by vm.postsState.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val categories by vm.dynamicCategories.collectAsStateWithLifecycle()
    val onlineWriters by vm.onlineWriters.collectAsStateWithLifecycle()
    val likedPosts by vm.likedPostsMap.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarksList.collectAsStateWithLifecycle()
    val followingIds by vm.followingIds.collectAsStateWithLifecycle()
    val friendIds by vm.friendIds.collectAsStateWithLifecycle()
    val pendingFriendRequestCount by vm.pendingFriendRequestCount.collectAsStateWithLifecycle()
    val activeCelebration by vm.activeCelebration.collectAsStateWithLifecycle()
    val dismissedCelebrationKey by vm.dismissedCelebrationKey.collectAsStateWithLifecycle()
    val todayBirthdayWriters by vm.todayBirthdayWriters.collectAsStateWithLifecycle()
    val wishedBirthdayIds by vm.wishedBirthdayIds.collectAsStateWithLifecycle()
    val feedRefreshSeed by vm.feedRefreshSeed.collectAsStateWithLifecycle()
    val isRefreshingFeed by vm.isRefreshingFeed.collectAsStateWithLifecycle()
    val stories by vm.stories.collectAsStateWithLifecycle()
    val memoriesPosts by vm.memoriesPosts.collectAsStateWithLifecycle()
    val seasonalAnimationsEnabled by vm.seasonalAnimationsEnabled.collectAsStateWithLifecycle()
    val pyramidRoomsState by vm.pyramidRoomsState.collectAsStateWithLifecycle()
    val livePyramidRooms = remember(pyramidRoomsState) {
        (pyramidRoomsState as? UiState.Success)?.data.orEmpty()
    }

    HomeFeedScreen(
        currentUser = currentUser,
        postsState = postsState,
        announcements = announcements,
        categories = categories,
        onlineWriters = onlineWriters,
        onlineWriterIds = onlineWriterIds,
        writersById = writersById,
        likedPosts = likedPosts,
        bookmarks = bookmarks,
        followingIds = followingIds,
        friendIds = friendIds,
        blockedUserIds = blockedIds,
        activeLiveCount = activeLiveCount,
        pendingFriendRequestCount = pendingFriendRequestCount,
        activeCelebration = activeCelebration,
        dismissedCelebrationKey = dismissedCelebrationKey,
        onDismissCelebrationBanner = vm::dismissCelebrationBanner,
        todayBirthdayWriters = todayBirthdayWriters,
        wishedBirthdayIds = wishedBirthdayIds,
        onSendBirthdayWish = { writer -> vm.sendBirthdayWish(writer) },
        feedRefreshSeed = feedRefreshSeed,
        isRefreshing = isRefreshingFeed,
        onRefreshFeed = vm::refreshFeed,
        onOpenSearch = onOpenGlobalSearch,
        onOpenHubMenu = onOpenHubSheet,
        onOpenComposer = onOpenComposer,
        onOpenQuoteStudio = { onNavigate(ROUTE_QUOTE_STUDIO) },
        onOpenVideos = { onNavigate(ROUTE_VIDEOS) },
        onOpenLiveBattle = { onNavigate(ROUTE_LIVE) },
        onOpenChallenges = { onNavigate(ROUTE_CHALLENGES) },
        onOpenAiStudio = { onNavigate(ROUTE_AI_STUDIO) },
        onOpenQuizGame = { onNavigate(ROUTE_QUIZ) },
        onOpenFriends = { onNavigate(ROUTE_FRIENDS) },
        onOpenMessages = { onNavigate(ROUTE_MESSAGES) },
        onOpenNglInbox = { onNavigate(ROUTE_NGL) },
        onOpenVerificationCenter = { onNavigate(ROUTE_VERIFICATION) },
        onBadgeClick = handleBadgeClick,
        onUpdateActivityMood = vm::updateActivityMood,
        onFollowWriter = vm::toggleFollow,
        onCopyFeedback = { vm.showBanner("Verse copied to clipboard.") },
        onAuthorClick = openWriterProfile,
        onReact = vm::toggleReaction,
        onReactionsClick = onOpenReactions,
        onCommentClick = onOpenComments,
        onBookmarkClick = vm::toggleBookmark,
        onShareClick = { post -> vm.sharePost(post.id) },
        onRepostClick = onOpenRepost,
        onReportClick = { post ->
            onOpenReport(
                ReportTarget(
                    targetType = "POST",
                    targetId = post.id,
                    targetOwnerId = post.authorId,
                    label = post.title.ifBlank { "this post" }
                )
            )
        },
        onEditPost = { post, title, body, category, tags ->
            vm.updatePost(post.id, title, body, category, tags)
        },
        onChangeVisibility = { post, vis ->
            vm.updatePostVisibility(post.id, vis)
        },
        onDeletePost = { post -> vm.deletePost(post.id) },
        stories = stories,
        memoriesCount = memoriesPosts.size,
        onAddStoryClick = onOpenCreateStory,
        onStoryClick = onOpenStory,
        onOpenCloseFriends = onOpenCloseFriends,
        onOpenMemories = { onNavigate(ROUTE_MEMORIES) },
        onTranslatePost = onOpenTranslate,
        onSaveToCollection = onOpenSaveCollection,
        seasonalAnimationsEnabled = seasonalAnimationsEnabled,
        livePyramidRooms = livePyramidRooms,
        onEnterPyramidRoom = onEnterPyramidRoom,
        onRequestJoinPyramid = onRequestJoinPyramid,
        onOpenQuizRoom = onOpenQuizRoom
    )
}

@Composable
private fun DiscoverTabRoute(
    vm: AngelrynViewModel,
    currentUser: UserProfile?,
    blockedIds: List<String>,
    onlineWriterIds: Set<String>,
    onNavigate: (String) -> Unit,
    onSelectConversation: (Conversation?) -> Unit,
    onAuthorClick: (String) -> Unit,
    onBookClick: (Book) -> Unit,
    onBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit
) {
    val postsState by vm.postsState.collectAsStateWithLifecycle()
    val writersState by vm.writersState.collectAsStateWithLifecycle()
    val booksState by vm.booksState.collectAsStateWithLifecycle()
    val challengesState by vm.challengesState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val trendingHashtags by vm.trendingHashtags.collectAsStateWithLifecycle()
    val followingIds by vm.followingIds.collectAsStateWithLifecycle()
    val friendIds by vm.friendIds.collectAsStateWithLifecycle()
    val sentFriendRequests by vm.sentFriendRequests.collectAsStateWithLifecycle()
    val incomingFriendRequests by vm.incomingFriendRequests.collectAsStateWithLifecycle()
    val onlineWriters by vm.onlineWriters.collectAsStateWithLifecycle()
    val featuredGroups by vm.featuredGroups.collectAsStateWithLifecycle()
    val discoverWeeklyAwards by vm.weeklyAwards.collectAsStateWithLifecycle()
    val discoverEvents by vm.literaryEvents.collectAsStateWithLifecycle()
    val discoverVoicePosts by vm.voicePosts.collectAsStateWithLifecycle()
    val wilmaState by vm.wilmaUiState.collectAsStateWithLifecycle()

    val pendingOutgoingIds = remember(sentFriendRequests) { sentFriendRequests.map { it.toUserId }.toSet() }
    val incomingRequestIds = remember(incomingFriendRequests) { incomingFriendRequests.map { it.fromUserId }.toSet() }

    DiscoverScreen(
        currentUser = currentUser,
        postsState = postsState,
        writersState = writersState,
        booksState = booksState,
        challengesState = challengesState,
        trendingHashtags = trendingHashtags,
        followingIds = followingIds,
        blockedUserIds = blockedIds,
        friendIds = friendIds,
        pendingOutgoingIds = pendingOutgoingIds,
        incomingRequestIds = incomingRequestIds,
        onlineWriters = onlineWriters,
        onlineWriterIds = onlineWriterIds,
        featuredGroups = featuredGroups,
        onFollowClick = vm::toggleFollow,
        onAddFriend = vm::sendFriendRequest,
        onAcceptFriend = { writer ->
            val req = incomingFriendRequests.firstOrNull { it.fromUserId == writer.userId }
            if (req != null) vm.acceptFriendRequest(req) else vm.sendFriendRequest(writer)
        },
        onOpenFriends = { onNavigate(ROUTE_FRIENDS) },
        onMessageWriter = { targetWriter ->
            vm.startConversationWith(targetWriter) { convId ->
                val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                onSelectConversation(
                    existing ?: Conversation(
                        id = convId,
                        participantIds = listOf(vm.currentUserId, targetWriter.userId).sorted(),
                        participantNames = mapOf(
                            vm.currentUserId to (currentUser?.displayName ?: "Me"),
                            targetWriter.userId to targetWriter.displayName
                        )
                    )
                )
                onNavigate(ROUTE_MESSAGES)
            }
        },
        onJoinGroup = { fg ->
            if (vm.currentUserId in fg.participantIds) {
                onSelectConversation(fg)
                vm.selectConversation(fg.id)
                onNavigate(ROUTE_MESSAGES)
            } else {
                vm.joinFeaturedGroup(fg) { joined ->
                    onSelectConversation(joined)
                    onNavigate(ROUTE_MESSAGES)
                }
            }
        },
        onAuthorClick = onAuthorClick,
        onBookClick = onBookClick,
        onOpenChallenges = { onNavigate(ROUTE_CHALLENGES) },
        onOpenQuoteStudio = { onNavigate(ROUTE_QUOTE_STUDIO) },
        onBadgeClick = onBadgeClick,
        weeklyAwards = discoverWeeklyAwards,
        upcomingEventsCount = discoverEvents.size,
        voicePostsCount = discoverVoicePosts.size,
        onOpenEvents = { onNavigate(ROUTE_EVENTS) },
        onOpenVoice = { onNavigate(ROUTE_VOICE) },
        onOpenCollab = { onNavigate(ROUTE_COLLAB) },
        wilmaUiState = wilmaState,
        onAskWilma = vm::askWilmaSearch,
        onDismissWilma = vm::dismissWilma,
        onOpenAngelAi = { onNavigate(ROUTE_AI_STUDIO) },
        onOpenMerlitaPyramid = { onNavigate(ROUTE_PROFILE) }
    )
}

@Composable
private fun FriendsTabRoute(
    vm: AngelrynViewModel,
    currentUser: UserProfile?,
    blockedIds: List<String>,
    writersById: Map<String, UserProfile>,
    onlineWriterIds: Set<String>,
    onSelectConversation: (Conversation?) -> Unit,
    onNavigate: (String) -> Unit,
    onAuthorClick: (String) -> Unit
) {
    val writersState by vm.writersState.collectAsStateWithLifecycle()
    val friendIds by vm.friendIds.collectAsStateWithLifecycle()
    val incomingFriendRequests by vm.incomingFriendRequests.collectAsStateWithLifecycle()
    val sentFriendRequests by vm.sentFriendRequests.collectAsStateWithLifecycle()
    val pendingFriendRequestCount by vm.pendingFriendRequestCount.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val isRefreshingFriends by vm.isRefreshingFriends.collectAsStateWithLifecycle()
    val friendsSyncError by vm.friendsSyncError.collectAsStateWithLifecycle()

    FriendsScreen(
        currentUserId = vm.currentUserId,
        writersState = writersState,
        friendIds = friendIds,
        incomingRequests = incomingFriendRequests,
        sentRequests = sentFriendRequests,
        onlineWriterIds = onlineWriterIds,
        blockedUserIds = blockedIds,
        onSendFriendRequest = vm::sendFriendRequest,
        onAcceptFriendRequest = vm::acceptFriendRequest,
        onDeclineFriendRequest = vm::declineFriendRequest,
        onCancelFriendRequest = vm::cancelFriendRequest,
        onUnfriend = vm::unfriend,
        onMessageWriter = { targetWriter ->
            vm.startConversationWith(targetWriter) { convId ->
                val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                onSelectConversation(
                    existing ?: Conversation(
                        id = convId,
                        participantIds = listOf(vm.currentUserId, targetWriter.userId).sorted(),
                        participantNames = mapOf(
                            vm.currentUserId to (currentUser?.displayName ?: "Me"),
                            targetWriter.userId to targetWriter.displayName
                        )
                    )
                )
                onNavigate(ROUTE_MESSAGES)
            }
        },
        onAuthorClick = onAuthorClick,
        unseenIncomingCount = pendingFriendRequestCount,
        onMarkRequestsSeen = vm::markIncomingRequestsSeen,
        writersByIdOverride = writersById,
        isRefreshing = isRefreshingFriends,
        syncError = friendsSyncError,
        onRefresh = vm::refreshFriends
    )
}

@Composable
private fun NotificationsTabRoute(
    vm: AngelrynViewModel,
    writersById: Map<String, UserProfile>,
    onBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit,
    openWriterProfile: (String) -> Unit,
    openBookReader: (Book) -> Unit,
    onNavigate: (String) -> Unit,
    onSelectConversation: (Conversation?) -> Unit,
    onOpenPostOverlay: (Post) -> Unit,
    onOpenComments: (Post, String?) -> Unit,
    onPendingNoteFormIdChange: (String?) -> Unit,
    onHighlightedNglIdChange: (String?) -> Unit,
    onAdminInitialTabChange: (String) -> Unit,
    onOpenStory: (com.example.data.StoryItem) -> Unit,
    onOpenQuizRoom: (String) -> Unit
) {
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val disabledNotifCategories by vm.disabledNotifCategories.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val adminHelpTickets by vm.adminHelpTickets.collectAsStateWithLifecycle()
    val booksState by vm.booksState.collectAsStateWithLifecycle()
    val stories by vm.stories.collectAsStateWithLifecycle()
    val allBooks = (booksState as? UiState.Success)?.data.orEmpty()

    NotificationsScreen(
        notificationsState = notificationsState,
        writersById = writersById,
        isAdmin = vm.isAdmin,
        onMarkRead = vm::markNotificationRead,
        onMarkAllRead = vm::markAllNotificationsRead,
        onDeleteNotification = vm::deleteNotification,
        onClearAllNotifications = vm::clearAllNotifications,
        onBadgeClick = onBadgeClick,
        onRetry = vm::retryAllStreams,
        disabledCategories = disabledNotifCategories,
        onToggleCategoryPref = vm::toggleNotifCategoryPref,
        onNotificationClick = { notif ->
            val type = NotificationType.fromRaw(notif.type)
            when (type) {
                NotificationType.LIKE, NotificationType.REPOST -> {
                    if (notif.targetId.isNotBlank()) {
                        vm.fetchPostForNotification(notif.targetId) { post ->
                            if (post != null) {
                                onOpenPostOverlay(post)
                            } else {
                                vm.showBanner("This post is no longer available.")
                            }
                        }
                    }
                }
                NotificationType.COMMENT, NotificationType.REPLY, NotificationType.MENTION -> {
                    if (notif.targetId.isNotBlank()) {
                        vm.fetchPostForNotification(notif.targetId) { post ->
                            if (post != null) {
                                onOpenComments(post, notif.secondaryTargetId.takeIf { it.isNotBlank() })
                            } else {
                                vm.showBanner("This post is no longer available.")
                            }
                        }
                    }
                }
                NotificationType.FOLLOW, NotificationType.FRIEND_REQUEST, NotificationType.FRIEND_ACCEPT -> {
                    val targetUid = notif.targetId.ifBlank { notif.actorId }
                    if (targetUid.isNotBlank() && targetUid != "anonymous") {
                        openWriterProfile(targetUid)
                    } else if (type == NotificationType.FRIEND_REQUEST) {
                        onNavigate(ROUTE_FRIENDS)
                    }
                }
                NotificationType.MESSAGE -> {
                    val convId = notif.targetId
                    if (convId.startsWith("sn_")) {
                        onNavigate(ROUTE_PRIVATE_NOTES)
                    } else if (convId.startsWith("nf_")) {
                        onPendingNoteFormIdChange(convId)
                        onNavigate(ROUTE_PRIVATE_NOTES)
                    } else {
                        val existing = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                        if (existing != null) {
                            onSelectConversation(existing)
                            vm.selectConversation(convId)
                        } else {
                            onSelectConversation(null)
                            vm.selectConversation(null)
                        }
                        onNavigate(ROUTE_MESSAGES)
                    }
                }
                NotificationType.NOTE_SHARE -> onNavigate(ROUTE_PRIVATE_NOTES)
                NotificationType.NOTE_FORM -> {
                    onPendingNoteFormIdChange(notif.targetId.takeIf { it.isNotBlank() })
                    onNavigate(ROUTE_PRIVATE_NOTES)
                }
                NotificationType.ANONYMOUS_MESSAGE -> {
                    onHighlightedNglIdChange(notif.targetId.takeIf { it.isNotBlank() })
                    onNavigate(ROUTE_NGL)
                }
                NotificationType.HELP_SUPPORT -> {
                    val ticketId = notif.targetId
                    val isFounderAlert = vm.isAdmin && (
                        notif.actorId == "angel_assistant" ||
                            adminHelpTickets.any { it.id == ticketId && it.requesterId != vm.currentUserId }
                        )
                    if (isFounderAlert) {
                        vm.selectHelpTicket(ticketId.takeIf { it.isNotBlank() }, isAdminViewer = true)
                        onAdminInitialTabChange("HelpInbox")
                        onNavigate(ROUTE_ADMIN)
                    } else {
                        vm.selectHelpTicket(ticketId.takeIf { it.isNotBlank() }, isAdminViewer = false)
                        onNavigate(ROUTE_NEED_HELP)
                    }
                }
                NotificationType.BOOK_REVIEW -> {
                    val book = allBooks.firstOrNull { it.id == notif.targetId }
                    if (book != null) {
                        openBookReader(book)
                    } else {
                        onNavigate(ROUTE_BOOKS)
                    }
                }
                NotificationType.VERIFICATION -> onNavigate(ROUTE_VERIFICATION)
                NotificationType.CHALLENGE -> onNavigate(ROUTE_CHALLENGES)
                NotificationType.GROUP_INVITE,
                NotificationType.GROUP_EVENT,
                NotificationType.POEM_PERMISSION -> {
                    val convId = notif.targetId
                    val existing = if (convId.isNotBlank()) {
                        (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == convId }
                    } else null
                    if (existing != null) {
                        onSelectConversation(existing)
                        vm.selectConversation(convId)
                    } else {
                        onSelectConversation(null)
                        vm.selectConversation(null)
                    }
                    onNavigate(ROUTE_MESSAGES)
                }
                NotificationType.ADMIN_NOTICE -> onNavigate(ROUTE_PROFILE)
                NotificationType.BIRTHDAY -> {
                    val targetUid = notif.targetId.ifBlank { notif.actorId }
                    if (targetUid == vm.currentUserId || targetUid.isBlank()) {
                        onNavigate(ROUTE_PROFILE)
                    } else {
                        openWriterProfile(targetUid)
                    }
                }
                NotificationType.STORY -> {
                    val found = stories.firstOrNull { it.id == notif.targetId }
                    if (found != null) {
                        onOpenStory(found)
                    } else {
                        onNavigate(ROUTE_HOME)
                    }
                }
                NotificationType.COMMUNITY -> onNavigate(ROUTE_MESSAGES)
                NotificationType.EVENT -> onNavigate(ROUTE_EVENTS)
                NotificationType.COLLAB -> onNavigate(ROUTE_COLLAB)
                NotificationType.VOICE -> onNavigate(ROUTE_VOICE)
                NotificationType.WEEKLY_AWARD -> onNavigate(ROUTE_DISCOVER)
                NotificationType.QUIZ_INVITE -> {
                    val rid = notif.targetId
                    if (rid.isNotBlank()) {
                        onOpenQuizRoom(rid)
                    } else {
                        onNavigate(ROUTE_PROFILE)
                    }
                }
            }
        }
    )
}


