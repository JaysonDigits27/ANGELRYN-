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
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import com.example.data.Book
import com.example.data.Challenge
import com.example.data.Conversation
import com.example.data.FriendStatus
import com.example.data.FriendsRepository
import com.example.data.LiteratureRepository
import com.example.data.LiveBattleRepository
import com.example.data.LiveRoomStatus
import com.example.data.Post
import com.example.data.PostType
import com.example.data.SocialFeedRepository
import com.example.data.UiState
import com.example.firebase.configureAppCheck
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.PostComposerSheet
import com.example.ui.components.ReportDialog
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiPoetryStudioScreen
import com.example.ui.screens.AngelrynLogoEmblem
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookshelfScreen
import com.example.ui.screens.ChallengesScreen
import com.example.ui.screens.DeveloperProfileScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.LiveBattleScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PoetryLibraryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuoteStudioScreen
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
import kotlinx.coroutines.delay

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
const val ROUTE_AI_STUDIO = "ai_studio"
const val ROUTE_ADMIN = "admin"
const val ROUTE_DEVELOPER_PROFILE = "developer_profile"

private data class ReportTarget(
    val targetType: String,
    val targetId: String,
    val targetOwnerId: String,
    val label: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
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
    val credentialManager = remember { CredentialManager.create(context) }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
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
                        aiRepo = AiPoetryAssistantRepository(),
                        currentUserId = uid,
                        currentUserEmail = user.email.orEmpty(),
                        isEmailVerified = user.isEmailVerified
                    )
                }
            }
        )

        AngelrynAppShell(
            vm = vm,
            onSignOut = {
                vm.setPresence(false)
                signOut(
                    credentialManager = credentialManager,
                    scope = scope
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AngelrynAppShell(
    vm: AngelrynViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current

    var currentRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    var selectedBook by remember { mutableStateOf<Book?>(null) }
    var selectedConversation by remember { mutableStateOf<Conversation?>(null) }
    var selectedLiveRoomId by remember { mutableStateOf<String?>(null) }

    var showComposer by remember { mutableStateOf(false) }
    var composerPostType by remember { mutableStateOf(PostType.POEM) }
    var composerChallenge by remember { mutableStateOf<Challenge?>(null) }
    var commentsPost by remember { mutableStateOf<Post?>(null) }
    var reportTarget by remember { mutableStateOf<ReportTarget?>(null) }
    var inspectWriterId by remember { mutableStateOf<String?>(null) }

    val actionBanner by vm.actionBanner.collectAsStateWithLifecycle()
    val currentUserProfileUi by vm.currentUserProfile.collectAsStateWithLifecycle()
    val privateAccount by vm.privateAccount.collectAsStateWithLifecycle()
    val postsState by vm.postsState.collectAsStateWithLifecycle()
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
    val unreadMessagesCount by vm.unreadMessagesCount.collectAsStateWithLifecycle()
    val friendIds by vm.friendIds.collectAsStateWithLifecycle()
    val incomingFriendRequests by vm.incomingFriendRequests.collectAsStateWithLifecycle()
    val sentFriendRequests by vm.sentFriendRequests.collectAsStateWithLifecycle()
    val pendingFriendRequestCount by vm.pendingFriendRequestCount.collectAsStateWithLifecycle()
    val trendingHashtags by vm.trendingHashtags.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboardWriters.collectAsStateWithLifecycle()
    val onlineWriters by vm.onlineWriters.collectAsStateWithLifecycle()
    val appearOnline by vm.appearOnlinePreference.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()

    val comments by vm.selectedPostComments.collectAsStateWithLifecycle()
    val bookChapters by vm.selectedBookChapters.collectAsStateWithLifecycle()
    val bookReviews by vm.selectedBookReviews.collectAsStateWithLifecycle()
    val directMessages by vm.selectedMessages.collectAsStateWithLifecycle()
    val writerPosts by vm.selectedWriterPosts.collectAsStateWithLifecycle()

    val adminUsers by vm.adminAllUsers.collectAsStateWithLifecycle()
    val adminPosts by vm.adminAllPosts.collectAsStateWithLifecycle()
    val adminBooks by vm.adminAllBooks.collectAsStateWithLifecycle()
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
    val writersById = remember(writers, currentUser) {
        buildMap {
            writers.forEach { put(it.userId, it) }
            currentUser?.let { put(it.userId, it) }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm.currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.setPresence(true)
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
            vm.setPresence(true)
            delay(45_000L)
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
            (currentRoute == ROUTE_MESSAGES && selectedConversation != null) ||
            currentRoute != ROUTE_HOME
    ) {
        when {
            currentRoute == ROUTE_BOOKS && selectedBook != null -> {
                selectedBook = null
                vm.selectBook(null)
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
            currentRoute = ROUTE_PROFILE
        } else {
            vm.selectWriter(writerId)
            inspectWriterId = writerId
        }
    }

    val openBookReader: (Book) -> Unit = { book ->
        selectedBook = book
        vm.selectBook(book.id)
        currentRoute = ROUTE_BOOKS
    }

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
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "AI Muse") },
                        label = { Text("AI Muse") }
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
                                Icon(Icons.Default.MailOutline, contentDescription = "Messenger")
                            }
                        },
                        label = { Text("Messenger") }
                    )
                    NavigationRailItem(
                        selected = currentRoute == ROUTE_PROFILE,
                        onClick = { currentRoute = ROUTE_PROFILE },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile") }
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
                                AngelrynLogoEmblem(sizeDp = 36)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "ANGELRYN",
                                        fontFamily = PlayfairDisplayFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge,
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
                                                text = "${onlineWriters.size} online • $APP_TAGLINE",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontStyle = FontStyle.Italic,
                                                color = EmeraldSuccess,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = APP_TAGLINE,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            if (!isWideScreen) {
                                IconButton(
                                    onClick = { currentRoute = ROUTE_LIVE },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_live_button")
                                ) {
                                    BadgedBox(badge = {
                                        if (activeLiveCount > 0) {
                                            Badge { Text("$activeLiveCount") }
                                        }
                                    }) {
                                        Icon(Icons.Default.LiveTv, contentDescription = "Live Poetry & PK", tint = RosePoetry)
                                    }
                                }
                                IconButton(
                                    onClick = { currentRoute = ROUTE_FRIENDS },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_friends_button")
                                ) {
                                    BadgedBox(badge = {
                                        if (pendingFriendRequestCount > 0) {
                                            Badge { Text("$pendingFriendRequestCount") }
                                        }
                                    }) {
                                        Icon(Icons.Default.Group, contentDescription = "Friends")
                                    }
                                }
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
                                        Icon(Icons.Default.MailOutline, contentDescription = "Messenger")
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
                                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                                    }
                                }
                                if (vm.isAdmin) {
                                    IconButton(
                                        onClick = { currentRoute = ROUTE_ADMIN },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Default.AdminPanelSettings,
                                            contentDescription = "Admin Dashboard",
                                            tint = LiteraryGold
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_HOME,
                                onClick = { currentRoute = ROUTE_HOME },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                label = { Text("Home") },
                                modifier = Modifier.testTag("nav_home")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_DISCOVER,
                                onClick = { currentRoute = ROUTE_DISCOVER },
                                icon = { Icon(Icons.Default.Explore, contentDescription = "Discover") },
                                label = { Text("Discover") },
                                modifier = Modifier.testTag("nav_discover")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_POETRY,
                                onClick = { currentRoute = ROUTE_POETRY },
                                icon = { Icon(Icons.Default.AutoStories, contentDescription = "Poetry") },
                                label = { Text("Poetry") },
                                modifier = Modifier.testTag("nav_poetry")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_BOOKS,
                                onClick = { currentRoute = ROUTE_BOOKS },
                                icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Books") },
                                label = { Text("Books") },
                                modifier = Modifier.testTag("nav_books")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_PROFILE,
                                onClick = { currentRoute = ROUTE_PROFILE },
                                icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                                label = { Text("Profile") },
                                modifier = Modifier.testTag("nav_profile")
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (currentRoute == ROUTE_HOME || currentRoute == ROUTE_POETRY) {
                        FloatingActionButton(
                            onClick = {
                                composerChallenge = null
                                composerPostType = PostType.POEM
                                showComposer = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_compose")
                        ) {
                            Icon(Icons.Default.Create, contentDescription = "Compose poem or post")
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
                        when (currentRoute) {
                            ROUTE_HOME -> HomeFeedScreen(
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
                                blockedUserIds = blockedIds,
                                activeLiveCount = activeLiveCount,
                                onOpenComposer = { type ->
                                    composerChallenge = null
                                    composerPostType = type
                                    showComposer = true
                                },
                                onOpenQuoteStudio = { currentRoute = ROUTE_QUOTE_STUDIO },
                                onOpenVideos = { currentRoute = ROUTE_VIDEOS },
                                onOpenLiveBattle = { currentRoute = ROUTE_LIVE },
                                onOpenChallenges = { currentRoute = ROUTE_CHALLENGES },
                                onOpenAiStudio = { currentRoute = ROUTE_AI_STUDIO },
                                onOpenFriends = { currentRoute = ROUTE_FRIENDS },
                                onOpenMessages = { currentRoute = ROUTE_MESSAGES },
                                onUpdateActivityMood = vm::updateActivityMood,
                                onFollowWriter = vm::toggleFollow,
                                onCopyFeedback = { vm.showBanner("Verse copied to clipboard.") },
                                onAuthorClick = openWriterProfile,
                                onReact = vm::toggleReaction,
                                onCommentClick = { post ->
                                    vm.selectPostForComments(post.id)
                                    commentsPost = post
                                },
                                onBookmarkClick = vm::toggleBookmark,
                                onShareClick = { post -> vm.sharePost(post.id) },
                                onReportClick = { post ->
                                    reportTarget = ReportTarget(
                                        targetType = "POST",
                                        targetId = post.id,
                                        targetOwnerId = post.authorId,
                                        label = post.title.ifBlank { "this post" }
                                    )
                                },
                                onEditPost = { post, title, body, category, tags ->
                                    vm.updatePost(post.id, title, body, category, tags)
                                },
                                onDeletePost = { post -> vm.deletePost(post.id) }
                            )

                            ROUTE_DISCOVER -> DiscoverScreen(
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
                                onFollowClick = vm::toggleFollow,
                                onAddFriend = vm::sendFriendRequest,
                                onOpenFriends = { currentRoute = ROUTE_FRIENDS },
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
                                onAuthorClick = openWriterProfile,
                                onBookClick = openBookReader,
                                onOpenChallenges = { currentRoute = ROUTE_CHALLENGES },
                                onOpenQuoteStudio = { currentRoute = ROUTE_QUOTE_STUDIO }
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
                                onComposePoem = {
                                    composerChallenge = null
                                    composerPostType = PostType.POEM
                                    showComposer = true
                                },
                                onCopyFeedback = { vm.showBanner("Verse copied to clipboard.") },
                                onAuthorClick = openWriterProfile,
                                onReact = vm::toggleReaction,
                                onCommentClick = { post ->
                                    vm.selectPostForComments(post.id)
                                    commentsPost = post
                                },
                                onBookmarkClick = vm::toggleBookmark,
                                onShareClick = { post -> vm.sharePost(post.id) },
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
                                onDeletePost = { post -> vm.deletePost(post.id) }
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
                                onAuthorClick = openWriterProfile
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
                                onAuthorClick = openWriterProfile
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
                                    vm.selectPostForComments(post.id)
                                    commentsPost = post
                                },
                                onBookmarkClick = vm::toggleBookmark,
                                onShareClick = { post -> vm.sharePost(post.id) },
                                onReportClick = { post ->
                                    reportTarget = ReportTarget(
                                        targetType = "POST",
                                        targetId = post.id,
                                        targetOwnerId = post.authorId,
                                        label = post.title.ifBlank { "this challenge entry" }
                                    )
                                }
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

                            ROUTE_FRIENDS -> FriendsScreen(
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
                                onAuthorClick = openWriterProfile
                            )

                            ROUTE_NOTIFICATIONS -> NotificationsScreen(
                                notificationsState = notificationsState,
                                onMarkRead = vm::markNotificationRead,
                                onMarkAllRead = vm::markAllNotificationsRead
                            )

                            ROUTE_MESSAGES -> MessagesScreen(
                                currentUserId = vm.currentUserId,
                                conversationsState = conversationsState,
                                writers = writers,
                                friendIds = friendIds,
                                onlineWriters = onlineWriters,
                                onlineWriterIds = onlineWriterIds,
                                writersById = writersById,
                                shareablePosts = allPosts.filter { it.authorId !in blockedIds },
                                selectedConversation = selectedConversation,
                                messages = directMessages,
                                pendingOutgoingIds = pendingOutgoingIds,
                                incomingRequestIds = incomingRequestIds,
                                onSelectConversation = { conv ->
                                    selectedConversation = conv
                                    vm.selectConversation(conv?.id)
                                },
                                onStartChatWith = { targetWriter ->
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
                                    }
                                },
                                onOpenFriendsHub = { currentRoute = ROUTE_FRIENDS },
                                onAddFriend = vm::sendFriendRequest,
                                onAuthorClick = openWriterProfile,
                                onSendMessage = vm::sendMessage,
                                onMarkConversationRead = vm::markConversationRead,
                                onSetTypingStatus = vm::setTypingStatus,
                                onDeleteMessage = vm::deleteMessage,
                                onToggleBlock = vm::toggleBlockConversation,
                                onReportUser = { userId ->
                                    reportTarget = ReportTarget(
                                        targetType = "USER",
                                        targetId = userId,
                                        targetOwnerId = userId,
                                        label = "this user"
                                    )
                                }
                            )

                            ROUTE_PROFILE -> ProfileScreen(
                                currentUser = currentUser,
                                userPosts = allPosts.filter { it.authorId == vm.currentUserId },
                                userBooks = allBooks.filter { it.authorId == vm.currentUserId },
                                bookmarks = bookmarks,
                                leaderboard = leaderboard,
                                categories = categories,
                                friendsCount = friendIds.size,
                                pendingFriendRequests = pendingFriendRequestCount,
                                isAdmin = vm.isAdmin,
                                appearOnline = appearOnline,
                                onToggleAppearOnline = vm::toggleAppearOnline,
                                onUpdateActivityMood = vm::updateActivityMood,
                                onUpdateProfile = vm::updateProfile,
                                onOpenFriends = { currentRoute = ROUTE_FRIENDS },
                                onOpenAiStudio = { currentRoute = ROUTE_AI_STUDIO },
                                onOpenAdminDashboard = { currentRoute = ROUTE_ADMIN },
                                onOpenDeveloperProfile = { currentRoute = ROUTE_DEVELOPER_PROFILE },
                                onSignOut = onSignOut
                            )

                            ROUTE_DEVELOPER_PROFILE -> DeveloperProfileScreen(
                                developerProfile = developerProfile,
                                privateDetails = developerPrivateDetails,
                                isDeveloperOwner = vm.isAdmin,
                                onSaveDeveloperProfile = vm::saveDeveloperProfile,
                                onBack = { currentRoute = ROUTE_PROFILE }
                            )

                            ROUTE_AI_STUDIO -> AiPoetryStudioScreen(
                                aiState = aiState,
                                onRunAi = vm::runAiAssistant,
                                onResetAi = vm::resetAiState,
                                onBack = { currentRoute = ROUTE_HOME }
                            )

                            ROUTE_ADMIN -> if (vm.isAdmin) {
                                AdminDashboardScreen(
                                    users = adminUsers,
                                    posts = adminPosts,
                                    books = adminBooks,
                                    reports = reports,
                                    challenges = allChallenges,
                                    onToggleFeaturePost = vm::adminToggleFeaturedPost,
                                    onToggleHidePost = vm::adminToggleHidePost,
                                    onToggleFeatureBook = vm::adminToggleFeaturedBook,
                                    onToggleSuspendUser = vm::adminToggleUserSuspended,
                                    onResolveReport = vm::adminResolveReport,
                                    onCloseChallenge = vm::adminCloseChallenge,
                                    onCreateCategory = vm::adminAddCategory,
                                    onPublishAnnouncement = vm::adminPublishAnnouncement,
                                    onBack = { currentRoute = ROUTE_PROFILE }
                                )
                            } else {
                                currentRoute = ROUTE_HOME
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        PostComposerSheet(
            categories = categories,
            aiState = aiState,
            initialPostType = composerPostType,
            initialChallengeId = composerChallenge?.id,
            initialChallengeTitle = composerChallenge?.title,
            onRunAi = vm::runAiAssistant,
            onResetAi = vm::resetAiState,
            onDismiss = { showComposer = false },
            onPublish = { type, category, title, body, hashtags, mediaType, mediaData, mediaUri, videoDurationSec, bookTitle, aiAssisted ->
                vm.createPost(
                    postType = type,
                    category = category,
                    title = title,
                    body = body,
                    mediaType = mediaType,
                    mediaData = mediaData,
                    mediaUri = mediaUri,
                    videoDurationSec = videoDurationSec,
                    hashtags = hashtags,
                    challengeId = composerChallenge?.id,
                    bookTitle = bookTitle,
                    aiAssisted = aiAssisted
                )
                showComposer = false
                composerChallenge = null
            }
        )
    }

    commentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            comments = comments,
            onDismiss = {
                commentsPost = null
                vm.selectPostForComments(null)
            },
            onSendComment = { text, parentId ->
                vm.addComment(post, text, parentId)
            }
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

    inspectWriterId?.let { writerId ->
        val writer = writersById[writerId] ?: run {
            val fromPost = allPosts.firstOrNull { it.authorId == writerId }
            val fromBook = allBooks.firstOrNull { it.authorId == writerId }
            val fromIncoming = incomingFriendRequests.firstOrNull { it.fromUserId == writerId }
            val fromOutgoing = sentFriendRequests.firstOrNull { it.toUserId == writerId }
            val fallbackName = fromPost?.authorName
                ?: fromBook?.authorName
                ?: fromIncoming?.fromName
                ?: fromOutgoing?.toName
                ?: "ANGELRYN Writer"
            val fallbackUsername = fromPost?.authorUsername
                ?: fromBook?.authorUsername
                ?: fromIncoming?.fromUsername
                ?: fromOutgoing?.toUsername
                ?: "writer"
            val fallbackAvatar = fromPost?.authorAvatarKey
                ?: fromIncoming?.fromAvatarKey
                ?: fromOutgoing?.toAvatarKey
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
        WriterPortfolioDialog(
            writer = writer,
            writerPosts = writerPosts,
            writerBooks = allBooks.filter { it.authorId == writer.userId },
            isFollowing = writer.userId in followingIds,
            isBlocked = writer.userId in blockedIds,
            isOnline = writer.userId in onlineWriterIds,
            friendStatus = friendStatus,
            onDismiss = {
                inspectWriterId = null
                vm.selectWriter(null)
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
                inspectWriterId = null
                vm.selectWriter(null)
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
                inspectWriterId = null
                vm.selectWriter(null)
                openBookReader(book)
            },
            onToggleBlock = { vm.toggleBlockUser(writer.userId) },
            onReportUser = {
                inspectWriterId = null
                reportTarget = ReportTarget(
                    targetType = "USER",
                    targetId = writer.userId,
                    targetOwnerId = writer.userId,
                    label = writer.displayName
                )
            }
        )
    }
}
