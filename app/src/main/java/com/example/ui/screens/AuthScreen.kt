package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.AccountAuthRepository
import com.example.auth.AccountIdentitySnapshot
import com.example.auth.GoogleSignInButton
import com.example.auth.SavedAccountEntry
import com.example.auth.SavedAccountsStore
import com.example.auth.SecurityCrypto
import com.example.auth.SecurityMethod
import com.example.auth.VerifySecretResult
import com.example.auth.attemptSilentSignInForSavedAccount
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.APP_TAGLINE
import com.example.data.BRAND_IDENTITY
import com.example.data.DeveloperProfile
import com.example.data.FOUNDER_DISPLAY_CREDIT
import com.example.ui.components.LoginSeasonalBackdrop
import com.example.ui.components.LoginSeasonalGreetingChip
import com.example.ui.components.WriterAvatar
import com.example.ui.components.rememberLoginHoliday
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PureWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AuthFlowStep {
    LOGIN_HOME,
    LOADING_ACCOUNT,
    UNLOCK_EXISTING,
    SETUP_SECURITY_EXISTING,
    SETUP_SECURITY_NEW,
    REGISTER_PROFILE,
    RECOVERY_RESET
}

@Composable
fun AngelrynLogoEmblem(sizeDp: Int = 84) {
    Surface(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(LiteraryGold, LavenderAccent)),
                shape = RoundedCornerShape((sizeDp * 0.28f).dp)
            ),
        color = DeepNavy,
        shadowElevation = 6.dp
    ) {
        AsyncImage(
            model = R.drawable.img_angelryn_icon_fg,
            contentDescription = "ANGELRYN official logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun AuthScreen(
    currentFirebaseUser: FirebaseUser?,
    highlightedSwitchUid: String? = null,
    onAuthUnlocked: (uid: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManagerRef = remember { mutableStateOf<CredentialManager?>(null) }
    fun getCredentialManager(): CredentialManager =
        credentialManagerRef.value ?: CredentialManager.create(context).also { credentialManagerRef.value = it }

    val appContext = context.applicationContext
    val authRepoRef = remember { java.util.concurrent.atomic.AtomicReference<AccountAuthRepository?>(null) }
    fun getAuthRepo(): AccountAuthRepository =
        authRepoRef.get() ?: run {
            val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
            val created = AccountAuthRepository(db)
            if (authRepoRef.compareAndSet(null, created)) created else authRepoRef.get()!!
        }

    var savedAccounts by remember { mutableStateOf(SavedAccountsStore.peekCached().orEmpty()) }
    var reducedAnimations by remember { mutableStateOf(SavedAccountsStore.peekReducedLoginAnimations() ?: false) }
    val activeHoliday = rememberLoginHoliday()

    // Warm local keystore cache and Firestore instance off the main thread after first frame
    LaunchedEffect(Unit) {
        val (loadedAccounts, loadedReduced) = withContext(Dispatchers.IO) {
            SavedAccountsStore.loadAll(context) to SavedAccountsStore.isReducedLoginAnimations(context)
        }
        savedAccounts = loadedAccounts
        reducedAnimations = loadedReduced
    }

    var step by remember { mutableStateOf(AuthFlowStep.LOGIN_HOME) }
    var accountSnapshot by remember { mutableStateOf<AccountIdentitySnapshot?>(null) }
    var targetedSavedAccount by remember { mutableStateOf<SavedAccountEntry?>(null) }
    var disableLockAfterUnlock by remember { mutableStateOf(false) }
    var pendingNewPin by remember { mutableStateOf<String?>(null) }
    var pendingNewPassword by remember { mutableStateOf<String?>(null) }

    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showGuidelines by remember { mutableStateOf(false) }
    var showDeveloperProfile by remember { mutableStateOf(false) }
    var removeConfirmEntry by remember { mutableStateOf<SavedAccountEntry?>(null) }

    // Unlock screen states
    var unlockUsePin by remember { mutableStateOf(true) }
    var unlockPin by remember { mutableStateOf("") }
    var unlockPassword by remember { mutableStateOf("") }
    var showUnlockPassword by remember { mutableStateOf(false) }
    var lockoutSecondsLeft by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lockoutSecondsLeft) {
        if (lockoutSecondsLeft > 0L) {
            delay(1000L)
            lockoutSecondsLeft = (lockoutSecondsLeft - 1L).coerceAtLeast(0L)
        }
    }

    fun routeForSignedInUser(
        fbUser: FirebaseUser,
        expectedUid: String? = null,
        forcePromptUnlock: Boolean = false
    ) {
        if (expectedUid != null && fbUser.uid != expectedUid) {
            step = AuthFlowStep.LOGIN_HOME
            isBusy = false
            disableLockAfterUnlock = false
            errorMessage = "Please sign in with the Google account linked to that saved profile."
            return
        }
        // Instant direct login for unlocked saved accounts — check cached entries first without blocking main thread
        if (!forcePromptUnlock) {
            val cachedMatch = SavedAccountsStore.peekCached()?.firstOrNull { it.userId == fbUser.uid }
            if (cachedMatch != null && !cachedMatch.requireLockOnLogin) {
                isBusy = false
                errorMessage = null
                infoMessage = null
                onAuthUnlocked(fbUser.uid)
                return
            }
        }
        step = AuthFlowStep.LOADING_ACCOUNT
        isBusy = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            if (!forcePromptUnlock && SavedAccountsStore.peekCached() == null) {
                val savedMatch = withContext(Dispatchers.IO) {
                    SavedAccountsStore.findById(context, fbUser.uid)
                }
                savedAccounts = SavedAccountsStore.peekCached().orEmpty()
                if (savedMatch != null && !savedMatch.requireLockOnLogin) {
                    isBusy = false
                    errorMessage = null
                    infoMessage = null
                    onAuthUnlocked(fbUser.uid)
                    return@launch
                }
            }
            val res = try {
                val repo = withContext(Dispatchers.IO) { getAuthRepo() }
                repo.fetchAccountSnapshot(fbUser)
            } catch (e: kotlinx.coroutines.CancellationException) {
                isBusy = false
                step = AuthFlowStep.LOGIN_HOME
                throw e
            } finally {
                isBusy = false
            }
            res.onSuccess { snap ->
                accountSnapshot = snap
                if (snap.profileExists) {
                    if (snap.securityConfigured) {
                        val savedMatch = withContext(Dispatchers.IO) {
                            SavedAccountsStore.findById(context, snap.userId)
                        }
                        if (!forcePromptUnlock && savedMatch != null && !savedMatch.requireLockOnLogin) {
                            withContext(Dispatchers.IO) {
                                SavedAccountsStore.updateSecurityMethodIfSaved(context, snap.userId, snap.securityMethod)
                            }
                            onAuthUnlocked(snap.userId)
                            return@onSuccess
                        }
                        unlockUsePin = snap.securityMethod.hasPin()
                        unlockPin = ""
                        unlockPassword = ""
                        val nowMs = System.currentTimeMillis()
                        val lockUntil = snap.privateAccount?.lockoutUntilMs ?: 0L
                        lockoutSecondsLeft = if (lockUntil > nowMs) ((lockUntil - nowMs) / 1000L).coerceAtLeast(1L) else 0L
                        val refreshedAccounts = withContext(Dispatchers.IO) {
                            SavedAccountsStore.updateSecurityMethodIfSaved(context, snap.userId, snap.securityMethod)
                            SavedAccountsStore.loadAll(context)
                        }
                        savedAccounts = refreshedAccounts
                        step = AuthFlowStep.UNLOCK_EXISTING
                    } else {
                        step = AuthFlowStep.SETUP_SECURITY_EXISTING
                    }
                } else {
                    pendingNewPin = null
                    pendingNewPassword = null
                    step = AuthFlowStep.SETUP_SECURITY_NEW
                }
            }.onFailure { err ->
                step = AuthFlowStep.LOGIN_HOME
                disableLockAfterUnlock = false
                errorMessage = com.example.data.friendlyAppErrorMessage(err, "Failed to check your ANGELRYN account. Please try again.")
            }
        }
    }

    // If a Firebase session is already active when AuthScreen opens (e.g. cold restart or post-Google-auth),
    // automatically inspect the account state without bypassing any enabled PIN/password lock!
    LaunchedEffect(currentFirebaseUser?.uid) {
        if (currentFirebaseUser != null && step == AuthFlowStep.LOGIN_HOME && !isBusy && targetedSavedAccount == null) {
            routeForSignedInUser(currentFirebaseUser)
        }
    }

    fun signOutAndResetToPicker() {
        isBusy = true
        errorMessage = null
        infoMessage = null
        disableLockAfterUnlock = false
        targetedSavedAccount = null
        accountSnapshot = null
        pendingNewPin = null
        pendingNewPassword = null
        signOut(
            credentialManager = getCredentialManager(),
            scope = scope,
            onSignOutComplete = {
                isBusy = false
                step = AuthFlowStep.LOGIN_HOME
                scope.launch {
                    savedAccounts = withContext(Dispatchers.IO) { SavedAccountsStore.loadAll(context) }
                }
            }
        )
    }

    fun launchGoogleRecovery() {
        val targetUid = accountSnapshot?.userId ?: Firebase.auth.currentUser?.uid ?: return
        isBusy = true
        errorMessage = null
        infoMessage = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = getCredentialManager(),
            scope = scope,
            onAuthSuccess = {
                isBusy = false
                val fbUser = Firebase.auth.currentUser
                if (fbUser != null && fbUser.uid == targetUid) {
                    infoMessage = "Identity verified with Google. Choose a new PIN or password."
                    step = AuthFlowStep.RECOVERY_RESET
                } else {
                    errorMessage = "Please verify with the same Google account that owns this profile."
                }
            },
            onAuthError = { msg ->
                isBusy = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isBusy = false
            }
        )
    }

    fun attemptUnlock(usePin: Boolean, secret: String) {
        val uid = accountSnapshot?.userId ?: Firebase.auth.currentUser?.uid ?: return
        if (lockoutSecondsLeft > 0L) {
            errorMessage = "Too many attempts. Try again in ${lockoutSecondsLeft}s."
            return
        }
        isBusy = true
        errorMessage = null
        scope.launch {
            val repo = withContext(Dispatchers.IO) { getAuthRepo() }
            when (val res = repo.verifyPinOrPassword(uid, secret, usePin)) {
                VerifySecretResult.Success -> {
                    isBusy = false
                    if (disableLockAfterUnlock) {
                        val refreshedAccounts = withContext(Dispatchers.IO) {
                            SavedAccountsStore.setRequireLockOnLogin(context, uid, locked = false)
                            SavedAccountsStore.loadAll(context)
                        }
                        savedAccounts = refreshedAccounts
                        disableLockAfterUnlock = false
                        infoMessage = "Quick login unlocked for this saved account."
                        step = AuthFlowStep.LOGIN_HOME
                    } else {
                        onAuthUnlocked(uid)
                    }
                }
                is VerifySecretResult.WrongSecret -> {
                    isBusy = false
                    if (usePin) unlockPin = "" else unlockPassword = ""
                    errorMessage = res.message
                }
                is VerifySecretResult.LockedOut -> {
                    isBusy = false
                    unlockPin = ""
                    unlockPassword = ""
                    lockoutSecondsLeft = res.remainingSeconds
                    errorMessage = "Too many failed attempts. Locked for ${res.remainingSeconds}s."
                }
                is VerifySecretResult.Error -> {
                    isBusy = false
                    errorMessage = res.message
                }
            }
        }
    }

    if (showDeveloperProfile) {
        BackHandler { showDeveloperProfile = false }
        DeveloperProfileScreen(
            developerProfile = DeveloperProfile(),
            privateDetails = null,
            isDeveloperOwner = false,
            onBack = { showDeveloperProfile = false }
        )
        return
    }

    if (step != AuthFlowStep.LOGIN_HOME && step != AuthFlowStep.LOADING_ACCOUNT) {
        BackHandler {
            when (step) {
                AuthFlowStep.REGISTER_PROFILE -> step = AuthFlowStep.SETUP_SECURITY_NEW
                AuthFlowStep.RECOVERY_RESET -> step = AuthFlowStep.UNLOCK_EXISTING
                else -> signOutAndResetToPicker()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepNavy, Color(0xFF1A2954), Color(0xFF282056))
                )
            )
    ) {
        // Non-blocking seasonal holiday animation behind content (Asia/Manila)
        LoginSeasonalBackdrop(
            celebration = activeHoliday,
            reducedAnimations = reducedAnimations,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Holiday greeting strip with reduced-animation toggle
                if (activeHoliday != null) {
                    LoginSeasonalGreetingChip(
                        celebration = activeHoliday,
                        reducedAnimations = reducedAnimations,
                        onToggleReducedAnimations = {
                            val next = !reducedAnimations
                            reducedAnimations = next
                            SavedAccountsStore.setReducedLoginAnimations(context, next)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Compact logo header on secondary auth steps, full hero banner on LOGIN_HOME
                if (step == AuthFlowStep.LOGIN_HOME) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        AsyncImage(
                            model = R.drawable.img_hero_literary_banner,
                            contentDescription = "ANGELRYN literary illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 34.dp)
                                .height(160.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        AngelrynLogoEmblem(sizeDp = 76)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = LavenderAccent.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = "$BRAND_IDENTITY  •  SOCIAL POETRY & LITERATURE",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFDCD3FF),
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ANGELRYN",
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        letterSpacing = 3.sp,
                        color = PureWhite
                    )
                    Text(
                        text = APP_TAGLINE,
                        fontFamily = LoraSerifFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                        color = Color(0xFFD8CEFF)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AngelrynLogoEmblem(sizeDp = 48)
                        Column {
                            Text(
                                text = "ANGELRYN",
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                letterSpacing = 2.sp,
                                color = PureWhite
                            )
                            Text(
                                text = APP_TAGLINE,
                                fontFamily = LoraSerifFamily,
                                fontStyle = FontStyle.Italic,
                                fontSize = 12.sp,
                                color = Color(0xFFD8CEFF)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (step) {
                            AuthFlowStep.LOGIN_HOME -> {
                                if (savedAccounts.isNotEmpty()) {
                                    Text(
                                        text = "Saved Accounts",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    infoMessage?.let { msg ->
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        savedAccounts.forEach { entry ->
                                            val startGoogleForEntry: (forceUnlock: Boolean) -> Unit = { forceUnlock ->
                                                if (!isBusy) {
                                                    targetedSavedAccount = entry
                                                    errorMessage = null
                                                    infoMessage = null
                                                    val activeFb = Firebase.auth.currentUser
                                                    if (activeFb != null && activeFb.uid == entry.userId) {
                                                        routeForSignedInUser(
                                                            fbUser = activeFb,
                                                            expectedUid = entry.userId,
                                                            forcePromptUnlock = forceUnlock || entry.requireLockOnLogin
                                                        )
                                                    } else {
                                                        // Try silent Credential Manager sign-in first so users do NOT
                                                        // have to tap their Google account popup when tapping a saved profile!
                                                        isBusy = true
                                                        step = AuthFlowStep.LOADING_ACCOUNT
                                                        attemptSilentSignInForSavedAccount(
                                                            context = context,
                                                            credentialManager = getCredentialManager(),
                                                            scope = scope
                                                        ) { silentUser ->
                                                            if (silentUser != null && silentUser.uid == entry.userId) {
                                                                routeForSignedInUser(
                                                                    fbUser = silentUser,
                                                                    expectedUid = entry.userId,
                                                                    forcePromptUnlock = forceUnlock || entry.requireLockOnLogin
                                                                )
                                                            } else {
                                                                // Session is expired or belongs to a different Google account; explain clearly
                                                                step = AuthFlowStep.LOGIN_HOME
                                                                infoMessage = if (silentUser != null && silentUser.uid != entry.userId) {
                                                                    "Please select the Google account linked to @${entry.username} to switch safely."
                                                                } else {
                                                                    "Your session for @${entry.username} expired. Re-verify with Google once to restore access."
                                                                }
                                                                onGoogleSignInClicked(
                                                                    context = context,
                                                                    credentialManager = getCredentialManager(),
                                                                    scope = scope,
                                                                    onAuthSuccess = {
                                                                        val fb = Firebase.auth.currentUser
                                                                        if (fb != null) {
                                                                            routeForSignedInUser(
                                                                                fbUser = fb,
                                                                                expectedUid = entry.userId,
                                                                                forcePromptUnlock = forceUnlock || entry.requireLockOnLogin
                                                                            )
                                                                        } else {
                                                                            isBusy = false
                                                                            disableLockAfterUnlock = false
                                                                            errorMessage = "Unable to verify selected Google account."
                                                                        }
                                                                    },
                                                                    onAuthError = { msg ->
                                                                        isBusy = false
                                                                        disableLockAfterUnlock = false
                                                                        targetedSavedAccount = null
                                                                        errorMessage = msg
                                                                    },
                                                                    onAuthCancelled = {
                                                                        isBusy = false
                                                                        disableLockAfterUnlock = false
                                                                        targetedSavedAccount = null
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            SavedAccountRowCard(
                                                entry = entry,
                                                isHighlighted = highlightedSwitchUid == entry.userId,
                                                showOverflowMenu = true,
                                                onSelect = {
                                                    disableLockAfterUnlock = false
                                                    startGoogleForEntry(false)
                                                },
                                                onToggleLock = {
                                                    if (!entry.requireLockOnLogin) {
                                                        // Turn ON lock immediately so next login requires PIN/password
                                                        errorMessage = null
                                                        infoMessage = "Password / PIN lock enabled for @${entry.username}."
                                                        scope.launch {
                                                            savedAccounts = withContext(Dispatchers.IO) {
                                                                SavedAccountsStore.setRequireLockOnLogin(context, entry.userId, locked = true)
                                                                SavedAccountsStore.loadAll(context)
                                                            }
                                                        }
                                                    } else {
                                                        // Require verifying PIN/password before disabling the lock
                                                        disableLockAfterUnlock = true
                                                        startGoogleForEntry(true)
                                                    }
                                                },
                                                onRemove = { removeConfirmEntry = entry }
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        HorizontalDivider(modifier = Modifier.weight(1f))
                                        Text(
                                            text = "  OR  ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        HorizontalDivider(modifier = Modifier.weight(1f))
                                    }
                                } else {
                                    Text(
                                        text = "Enter the Literary Community",
                                        style = MaterialTheme.typography.headlineSmall,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Continue with Google to sign in or create your ANGELRYN writer account.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                GoogleSignInButton(
                                    onAuthSuccess = {
                                        targetedSavedAccount = null
                                        val fb = Firebase.auth.currentUser
                                        if (fb != null) routeForSignedInUser(fb)
                                    },
                                    onAuthError = { msg -> errorMessage = msg }
                                )

                                errorMessage?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    TextButton(onClick = { showGuidelines = true }) {
                                        Text("Community Guidelines & Copyright Charter")
                                    }
                                }
                            }

                            AuthFlowStep.LOADING_ACCOUNT -> {
                                Spacer(Modifier.height(12.dp))
                                CircularProgressIndicator()
                                Text(
                                    text = if (targetedSavedAccount != null) {
                                        "Opening @${targetedSavedAccount?.username}..."
                                    } else {
                                        "Checking your ANGELRYN account..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                TextButton(
                                    onClick = {
                                        isBusy = false
                                        disableLockAfterUnlock = false
                                        targetedSavedAccount = null
                                        step = AuthFlowStep.LOGIN_HOME
                                    },
                                    modifier = Modifier.testTag("loading_account_cancel_button")
                                ) {
                                    Text("Back to Login")
                                }
                            }

                            AuthFlowStep.UNLOCK_EXISTING -> {
                                val snap = accountSnapshot
                                val profile = snap?.profile
                                val method = snap?.securityMethod ?: SecurityMethod.PIN
                                val displayName = profile?.displayName?.ifBlank { "ANGELRYN Poet" }
                                    ?: targetedSavedAccount?.displayName ?: "ANGELRYN Poet"
                                val handle = profile?.username?.ifBlank { "poet" }
                                    ?: targetedSavedAccount?.username ?: "poet"

                                WriterAvatar(
                                    displayName = displayName,
                                    avatarKey = profile?.avatarKey ?: targetedSavedAccount?.avatarKey ?: "quill_navy",
                                    avatarData = profile?.avatarData ?: targetedSavedAccount?.avatarData,
                                    sizeDp = 64
                                )
                                Text(
                                    text = "Welcome back, $displayName",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "@$handle",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (disableLockAfterUnlock) {
                                    Text(
                                        text = "Verify your PIN or password to turn off the lock on this saved account.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                if (method == SecurityMethod.BOTH) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = unlockUsePin,
                                            onClick = {
                                                unlockUsePin = true
                                                errorMessage = null
                                            },
                                            label = { Text("Use PIN") },
                                            leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        FilterChip(
                                            selected = !unlockUsePin,
                                            onClick = {
                                                unlockUsePin = false
                                                errorMessage = null
                                            },
                                            label = { Text("Use Password") },
                                            leadingIcon = { Icon(Icons.Default.Password, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                }

                                if (unlockUsePin && method.hasPin()) {
                                    PinDotsIndicator(
                                        filledCount = unlockPin.length,
                                        maxDigits = 6,
                                        isError = errorMessage != null
                                    )
                                    NumericKeypad(
                                        enabled = !isBusy && lockoutSecondsLeft == 0L,
                                        onDigit = { d ->
                                            errorMessage = null
                                            if (unlockPin.length < 6) {
                                                unlockPin += d
                                            }
                                        },
                                        onBackspace = {
                                            errorMessage = null
                                            if (unlockPin.isNotEmpty()) unlockPin = unlockPin.dropLast(1)
                                        },
                                        onClear = {
                                            errorMessage = null
                                            unlockPin = ""
                                        }
                                    )
                                    Button(
                                        onClick = { attemptUnlock(usePin = true, secret = unlockPin) },
                                        enabled = !isBusy && lockoutSecondsLeft == 0L && unlockPin.length >= 4,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("unlock_pin_submit_button")
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text(if (lockoutSecondsLeft > 0L) "Locked (${lockoutSecondsLeft}s)" else "Unlock Account")
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = unlockPassword,
                                        onValueChange = {
                                            unlockPassword = it
                                            errorMessage = null
                                        },
                                        label = { Text("ANGELRYN Password") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        visualTransformation = if (showUnlockPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { showUnlockPassword = !showUnlockPassword }) {
                                                Icon(
                                                    imageVector = if (showUnlockPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = if (showUnlockPassword) "Hide password" else "Show password"
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("unlock_password_input")
                                    )
                                    Button(
                                        onClick = { attemptUnlock(usePin = false, secret = unlockPassword) },
                                        enabled = !isBusy && lockoutSecondsLeft == 0L && unlockPassword.isNotEmpty(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("unlock_password_submit_button")
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text(if (lockoutSecondsLeft > 0L) "Locked (${lockoutSecondsLeft}s)" else "Log In")
                                        }
                                    }
                                }

                                errorMessage?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { launchGoogleRecovery() },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("forgot_credentials_button")
                                    ) {
                                        Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Forgot?")
                                    }
                                    TextButton(
                                        onClick = { signOutAndResetToPicker() },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("switch_account_login_button")
                                    ) {
                                        Text("Switch Account")
                                    }
                                }
                            }

                            AuthFlowStep.SETUP_SECURITY_EXISTING -> {
                                val fb = Firebase.auth.currentUser
                                SecuritySetupContent(
                                    headline = "Secure Your Existing Account",
                                    subtitle = "Welcome back! Set a one-time PIN or password to protect your ANGELRYN profile, poems, books, and messages.",
                                    confirmButtonLabel = "Save Security & Enter",
                                    isLoading = isBusy,
                                    errorMessage = errorMessage,
                                    onClearError = { errorMessage = null },
                                    onSubmit = { pin, pwd ->
                                        if (fb == null) return@SecuritySetupContent
                                        isBusy = true
                                        errorMessage = null
                                        scope.launch {
                                            getAuthRepo().configureSecurityCredentials(fb, pin, pwd)
                                                .onSuccess { newMethod ->
                                                    withContext(Dispatchers.IO) {
                                                        SavedAccountsStore.updateSecurityMethodIfSaved(context, fb.uid, newMethod)
                                                    }
                                                    isBusy = false
                                                    onAuthUnlocked(fb.uid)
                                                }
                                                .onFailure { err ->
                                                    isBusy = false
                                                    errorMessage = com.example.data.friendlyAppErrorMessage(err, "Could not save security settings.")
                                                }
                                        }
                                    },
                                    onCancel = { signOutAndResetToPicker() }
                                )
                            }

                            AuthFlowStep.SETUP_SECURITY_NEW -> {
                                SecuritySetupContent(
                                    headline = "Welcome to ANGELRYN! Let's secure your account.",
                                    subtitle = "Choose a numeric PIN or a strong password before completing your writer profile.",
                                    confirmButtonLabel = "Next: Complete Profile",
                                    isLoading = isBusy,
                                    errorMessage = errorMessage,
                                    onClearError = { errorMessage = null },
                                    onSubmit = { pin, pwd ->
                                        pendingNewPin = pin
                                        pendingNewPassword = pwd
                                        errorMessage = null
                                        step = AuthFlowStep.REGISTER_PROFILE
                                    },
                                    onCancel = { signOutAndResetToPicker() }
                                )
                            }

                            AuthFlowStep.REGISTER_PROFILE -> {
                                val fb = Firebase.auth.currentUser
                                val fallbackName = fb?.displayName?.takeIf { it.isNotBlank() }
                                    ?: fb?.email?.substringBefore("@").orEmpty()
                                val suggestedHandle = SecurityCrypto.normalizeUsername(fallbackName).ifBlank { "poet" }
                                ProfileRegistrationContent(
                                    initialName = fallbackName,
                                    suggestedUsername = suggestedHandle,
                                    isLoading = isBusy,
                                    errorMessage = errorMessage,
                                    onCheckUsernameAvailable = { handle ->
                                        val uid = fb?.uid.orEmpty()
                                        withContext(Dispatchers.IO) { getAuthRepo() }.isUsernameAvailable(handle, uid)
                                    },
                                    onSubmit = { payload ->
                                        if (fb == null) return@ProfileRegistrationContent
                                        isBusy = true
                                        errorMessage = null
                                        scope.launch {
                                            getAuthRepo().completeNewUserRegistration(
                                                firebaseUser = fb,
                                                fullName = payload.fullName,
                                                rawUsername = payload.username,
                                                birthMonth = payload.birthMonth,
                                                birthDay = payload.birthDay,
                                                birthYear = payload.birthYear,
                                                birthdayVisible = payload.birthdayVisible,
                                                bio = payload.bio,
                                                avatarData = payload.avatarData,
                                                pin = pendingNewPin,
                                                password = pendingNewPassword
                                            ).onSuccess {
                                                pendingNewPin = null
                                                pendingNewPassword = null
                                                isBusy = false
                                                onAuthUnlocked(fb.uid)
                                            }.onFailure { err ->
                                                isBusy = false
                                                errorMessage = com.example.data.friendlyAppErrorMessage(err, "Registration failed. Please try again.")
                                            }
                                        }
                                    },
                                    onBack = {
                                        errorMessage = null
                                        step = AuthFlowStep.SETUP_SECURITY_NEW
                                    }
                                )
                            }

                            AuthFlowStep.RECOVERY_RESET -> {
                                val fb = Firebase.auth.currentUser
                                infoMessage?.let { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                SecuritySetupContent(
                                    headline = "Reset Your PIN or Password",
                                    subtitle = "Google verified your identity. Set new login credentials to regain access.",
                                    confirmButtonLabel = "Reset & Unlock Account",
                                    isLoading = isBusy,
                                    errorMessage = errorMessage,
                                    onClearError = { errorMessage = null },
                                    onSubmit = { pin, pwd ->
                                        if (fb == null) return@SecuritySetupContent
                                        isBusy = true
                                        errorMessage = null
                                        scope.launch {
                                            getAuthRepo().configureSecurityCredentials(fb, pin, pwd)
                                                .onSuccess { newMethod ->
                                                    withContext(Dispatchers.IO) {
                                                        SavedAccountsStore.updateSecurityMethodIfSaved(context, fb.uid, newMethod)
                                                    }
                                                    isBusy = false
                                                    onAuthUnlocked(fb.uid)
                                                }
                                                .onFailure { err ->
                                                    isBusy = false
                                                    errorMessage = com.example.data.friendlyAppErrorMessage(err, "Could not reset credentials.")
                                                }
                                        }
                                    },
                                    onCancel = { step = AuthFlowStep.UNLOCK_EXISTING }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Publisher & Founder: $FOUNDER_DISPLAY_CREDIT",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB7BEDB),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showGuidelines) {
        CommunityGuidelinesDialog(
            onDismiss = { showGuidelines = false },
            onCheckDeveloperProfile = { showDeveloperProfile = true }
        )
    }

    removeConfirmEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { removeConfirmEntry = null },
            title = { Text("Remove Saved Account?") },
            text = {
                Text("Remove @${entry.username} from this device's saved accounts list? Your Firebase account and cloud data will NOT be deleted.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetUid = entry.userId
                        removeConfirmEntry = null
                        scope.launch {
                            savedAccounts = withContext(Dispatchers.IO) {
                                SavedAccountsStore.remove(context, targetUid)
                                SavedAccountsStore.loadAll(context)
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_remove_saved_account_button")
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { removeConfirmEntry = null }) { Text("Cancel") }
            }
        )
    }
}
