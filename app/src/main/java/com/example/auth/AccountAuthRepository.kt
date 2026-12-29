package com.example.auth

import com.example.data.DEFAULT_NGL_PROMPT
import com.example.data.OperationType
import com.example.data.PrivateAccount
import com.example.data.UserProfile
import com.example.data.VerifiedBadgeTier
import com.example.data.friendlyAppErrorMessage
import com.example.data.handleFirestoreError
import com.example.data.isFounderAdminEmail
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

data class AccountIdentitySnapshot(
    val userId: String,
    val email: String,
    val profileExists: Boolean,
    val profile: UserProfile?,
    val privateAccount: PrivateAccount?,
    val securityConfigured: Boolean,
    val securityMethod: SecurityMethod
)

sealed interface VerifySecretResult {
    data object Success : VerifySecretResult
    data class WrongSecret(val remainingAttempts: Int, val message: String) : VerifySecretResult
    data class LockedOut(val remainingSeconds: Long) : VerifySecretResult
    data class Error(val message: String) : VerifySecretResult
}

/**
 * Handles account discovery, atomic new-user profile registration with unique username
 * reservation, PBKDF2 PIN/password configuration, verification with lockout, and recovery.
 */
class AccountAuthRepository(private val db: FirebaseFirestore) {

    suspend fun fetchAccountSnapshot(firebaseUser: FirebaseUser): Result<AccountIdentitySnapshot> {
        val uid = firebaseUser.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val privateRef = userRef.collection("private").document("account")

            val (userSnap, privateSnap) = try {
                withTimeout(10_000L) {
                    coroutineScope {
                        val userDeferred = async { userRef.get().await() }
                        val privDeferred = async {
                            runCatching { privateRef.get().await() }.getOrNull()
                        }
                        userDeferred.await() to privDeferred.await()
                    }
                }
            } catch (e: CancellationException) {
                // Only rethrow coroutine cancellation if it wasn't our timeout
                if (e !is kotlinx.coroutines.TimeoutCancellationException) throw e
                val cachedUser = runCatching { userRef.get(Source.CACHE).await() }.getOrNull()
                val cachedPriv = runCatching { privateRef.get(Source.CACHE).await() }.getOrNull()
                if (cachedUser != null) {
                    cachedUser to cachedPriv
                } else {
                    throw IllegalStateException("Connection timed out while checking your account. Please try again.")
                }
            }

            val profile = if (userSnap.exists()) {
                userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            val priv = if (privateSnap != null && privateSnap.exists()) {
                privateSnap.toObject(PrivateAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            val method = SecurityMethod.fromRaw(priv?.securityMethod)
            val hasPin = !priv?.pinHash.isNullOrBlank() && !priv?.pinSalt.isNullOrBlank()
            val hasPwd = !priv?.passwordHash.isNullOrBlank() && !priv?.passwordSalt.isNullOrBlank()
            val configured = (priv?.securityConfigured == true) && (hasPin || hasPwd)
            val effectiveMethod = when {
                hasPin && hasPwd -> SecurityMethod.BOTH
                hasPin -> SecurityMethod.PIN
                hasPwd -> SecurityMethod.PASSWORD
                else -> method
            }

            Result.success(
                AccountIdentitySnapshot(
                    userId = uid,
                    email = firebaseUser.email.orEmpty(),
                    profileExists = userSnap.exists(),
                    profile = profile,
                    privateAccount = priv,
                    securityConfigured = configured,
                    securityMethod = effectiveMethod
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun isUsernameAvailable(rawUsername: String, currentUserId: String): Result<Boolean> {
        val clean = SecurityCrypto.normalizeUsername(rawUsername)
        val validationError = SecurityCrypto.validateUsername(clean)
        if (validationError != null) return Result.failure(IllegalArgumentException(validationError))
        return try {
            val reservation = db.collection("usernames").document(clean).get().await()
            if (reservation.exists()) {
                val owner = reservation.getString("userId").orEmpty()
                return Result.success(owner == currentUserId)
            }
            // Also verify against public user profiles using a single-field query (avoids composite index FAILED_PRECONDITION / code 9).
            val existingUsers = db.collection("users")
                .whereEqualTo("publicAccount", true)
                .get()
                .await()
            val takenByOther = existingUsers.documents.any { doc ->
                doc.id != currentUserId &&
                    doc.getString("username")?.trim()?.lowercase() == clean
            }
            Result.success(!takenByOther)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$clean")
            Result.failure(e)
        }
    }

    /**
     * Completes new-user registration in a single atomic transaction:
     * creates /users/{uid}, reserves /usernames/{cleanUsername}, and writes PBKDF2-hashed
     * security credentials + private birthYear to /users/{uid}/private/account.
     */
    suspend fun completeNewUserRegistration(
        firebaseUser: FirebaseUser,
        fullName: String,
        rawUsername: String,
        birthMonth: Int,
        birthDay: Int,
        birthYear: Int,
        birthdayVisible: Boolean,
        bio: String,
        avatarData: String?,
        pin: String?,
        password: String?
    ): Result<UserProfile> {
        val uid = firebaseUser.uid
        val cleanName = fullName.trim().take(80)
        val cleanUsername = SecurityCrypto.normalizeUsername(rawUsername)
        val cleanBio = bio.trim().take(400)
        val isFounder = isFounderAdminEmail(firebaseUser.email) && firebaseUser.isEmailVerified

        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Full name is required."))
        SecurityCrypto.validateUsername(cleanUsername)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        if (birthMonth !in 1..12 || birthDay !in 1..31 || birthYear !in 1900..2100) {
            return Result.failure(IllegalArgumentException("Please select your valid birthday."))
        }
        val hasPin = !pin.isNullOrEmpty()
        val hasPwd = !password.isNullOrEmpty()
        if (!hasPin && !hasPwd) {
            return Result.failure(IllegalArgumentException("Set up a PIN or password to secure your account."))
        }
        pin?.let { SecurityCrypto.validatePin(it)?.let { msg -> return Result.failure(IllegalArgumentException(msg)) } }
        password?.let {
            val s = SecurityCrypto.evaluatePasswordStrength(it)
            if (!s.isAcceptable) {
                return Result.failure(IllegalArgumentException("Choose a stronger password (8+ chars with letters and numbers/symbols)."))
            }
        }

        // Check legacy public username uniqueness before transaction.
        val availResult = isUsernameAvailable(cleanUsername, uid)
        if (availResult.isSuccess && availResult.getOrNull() == false) {
            return Result.failure(IllegalStateException("@$cleanUsername is already taken. Please pick another username."))
        }

        val (pinHash, pwdHash) = withContext(Dispatchers.Default) {
            val pHash = if (hasPin) SecurityCrypto.hashSecret(pin!!) else null
            val wHash = if (hasPwd) SecurityCrypto.hashSecret(password!!) else null
            pHash to wHash
        }

        val method = when {
            pinHash != null && pwdHash != null -> SecurityMethod.BOTH
            pinHash != null -> SecurityMethod.PIN
            else -> SecurityMethod.PASSWORD
        }

        val userRef = db.collection("users").document(uid)
        val usernameRef = db.collection("usernames").document(cleanUsername)
        val privateRef = userRef.collection("private").document("account")
        val rawEmail = firebaseUser.email.orEmpty().take(160)

        return try {
            db.runTransaction { tx ->
                val existingUser = tx.get(userRef)
                val existingHandle = tx.get(usernameRef)
                if (existingUser.exists()) {
                    throw IllegalStateException("PROFILE_ALREADY_EXISTS")
                }
                if (existingHandle.exists() && existingHandle.getString("userId") != uid) {
                    throw IllegalStateException("USERNAME_TAKEN")
                }

                val profilePayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "username" to cleanUsername,
                    "displayName" to cleanName,
                    "nickname" to "",
                    "gender" to "",
                    "location" to "",
                    "bio" to cleanBio.ifBlank { "Sharing original words on ANGELRYN." },
                    "favoriteCategory" to "Filipino Poetry",
                    "avatarKey" to "quill_navy",
                    "coverTheme" to "midnight_lavender",
                    "publicAccount" to true,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "likesReceivedCount" to 0L,
                    "poemsCount" to 0L,
                    "booksCount" to 0L,
                    "points" to 10L,
                    "badges" to listOf("Poetry Contributor"),
                    "suspended" to false,
                    "restricted" to false,
                    "featured" to false,
                    "nominatedTitle" to "",
                    "verifiedBadgeTier" to if (isFounder) VerifiedBadgeTier.GOLD.name else VerifiedBadgeTier.NONE.name,
                    "blueBadgeEligible" to isFounder,
                    "anonymousRevealUnlocked" to false,
                    "nglPrompt" to DEFAULT_NGL_PROMPT,
                    "allowAnonymousMessages" to true,
                    "nglBlockedWords" to emptyList<String>(),
                    "online" to true,
                    "activityStatus" to "",
                    "birthMonth" to birthMonth.toLong(),
                    "birthDay" to birthDay.toLong(),
                    "birthdayVisible" to birthdayVisible,
                    "birthdayNotifyFriends" to birthdayVisible,
                    "birthdayShowInFeed" to birthdayVisible,
                    "showBirthYear" to false,
                    "publicBirthYear" to 0L,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!avatarData.isNullOrBlank()) {
                    profilePayload["avatarData"] = avatarData.take(195_000)
                }

                val privatePayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "email" to rawEmail,
                    "blockedUserIds" to emptyList<String>(),
                    "birthYear" to birthYear.toLong(),
                    "securityConfigured" to true,
                    "securityMethod" to method.name,
                    "failedAttempts" to 0L,
                    "lockoutUntilMs" to 0L,
                    "registrationCompleted" to true,
                    "securityUpdatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (pinHash != null) {
                    privatePayload["pinHash"] = pinHash.hashHex
                    privatePayload["pinSalt"] = pinHash.saltHex
                }
                if (pwdHash != null) {
                    privatePayload["passwordHash"] = pwdHash.hashHex
                    privatePayload["passwordSalt"] = pwdHash.saltHex
                }

                tx.set(
                    usernameRef,
                    mapOf(
                        "username" to cleanUsername,
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(userRef, profilePayload)
                tx.set(privateRef, privatePayload)
            }.await()

            val created = userRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(
                    id = uid,
                    userId = uid,
                    username = cleanUsername,
                    displayName = cleanName,
                    avatarData = avatarData,
                    online = true
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = when {
                e.message?.contains("USERNAME_TAKEN") == true -> "@$cleanUsername is already taken. Please pick another."
                e.message?.contains("PROFILE_ALREADY_EXISTS") == true -> "An ANGELRYN profile already exists for this Google account."
                else -> friendlyAppErrorMessage(e, "Failed to create profile.")
            }
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(IllegalStateException(msg, e))
        }
    }

    /**
     * Configures or updates PIN / password for an existing user (one-time setup, Settings change,
     * or Google-verified account recovery) without touching public profile content.
     */
    suspend fun configureSecurityCredentials(
        firebaseUser: FirebaseUser,
        newPin: String? = null,
        newPassword: String? = null
    ): Result<SecurityMethod> {
        val uid = firebaseUser.uid
        val hasPin = !newPin.isNullOrEmpty()
        val hasPwd = !newPassword.isNullOrEmpty()
        if (!hasPin && !hasPwd) {
            return Result.failure(IllegalArgumentException("Please enter a PIN or password."))
        }
        newPin?.let {
            SecurityCrypto.validatePin(it)?.let { msg -> return Result.failure(IllegalArgumentException(msg)) }
        }
        newPassword?.let {
            if (!SecurityCrypto.evaluatePasswordStrength(it).isAcceptable) {
                return Result.failure(IllegalArgumentException("Use at least 8 characters with letters and numbers or symbols."))
            }
        }

        val (pinHash, pwdHash) = withContext(Dispatchers.Default) {
            val p = if (hasPin) SecurityCrypto.hashSecret(newPin!!) else null
            val w = if (hasPwd) SecurityCrypto.hashSecret(newPassword!!) else null
            p to w
        }

        val privateRef = db.collection("users").document(uid).collection("private").document("account")
        return try {
            val snap = privateRef.get().await()
            val existingPin = snap.getString("pinHash").orEmpty()
            val existingPwd = snap.getString("passwordHash").orEmpty()
            val willHavePin = (pinHash != null) || existingPin.isNotBlank()
            val willHavePwd = (pwdHash != null) || existingPwd.isNotBlank()
            val method = when {
                willHavePin && willHavePwd -> SecurityMethod.BOTH
                willHavePin -> SecurityMethod.PIN
                else -> SecurityMethod.PASSWORD
            }

            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "securityConfigured" to true,
                    "securityMethod" to method.name,
                    "failedAttempts" to 0L,
                    "lockoutUntilMs" to 0L,
                    "registrationCompleted" to true,
                    "securityUpdatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (pinHash != null) {
                    updates["pinHash"] = pinHash.hashHex
                    updates["pinSalt"] = pinHash.saltHex
                }
                if (pwdHash != null) {
                    updates["passwordHash"] = pwdHash.hashHex
                    updates["passwordSalt"] = pwdHash.saltHex
                }
                privateRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "email" to firebaseUser.email.orEmpty().take(160),
                    "blockedUserIds" to emptyList<String>(),
                    "securityConfigured" to true,
                    "securityMethod" to method.name,
                    "failedAttempts" to 0L,
                    "lockoutUntilMs" to 0L,
                    "registrationCompleted" to true,
                    "securityUpdatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (pinHash != null) {
                    payload["pinHash"] = pinHash.hashHex
                    payload["pinSalt"] = pinHash.saltHex
                }
                if (pwdHash != null) {
                    payload["passwordHash"] = pwdHash.hashHex
                    payload["passwordSalt"] = pwdHash.saltHex
                }
                privateRef.set(payload).await()
            }
            Result.success(method)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/private/account")
            Result.failure(e)
        }
    }

    /**
     * Verifies the candidate PIN or password against the PBKDF2 hash stored in /users/{uid}/private/account.
     * Enforces lockout protection after repeated failed attempts.
     */
    suspend fun verifyPinOrPassword(
        uid: String,
        candidate: String,
        usePin: Boolean
    ): VerifySecretResult {
        val privateRef = db.collection("users").document(uid).collection("private").document("account")
        return try {
            val snap = privateRef.get().await()
            if (!snap.exists()) {
                return VerifySecretResult.Error("Security setup is not configured yet for this account.")
            }
            val nowMs = System.currentTimeMillis()
            val lockoutUntil = snap.getLong("lockoutUntilMs") ?: 0L
            if (lockoutUntil > nowMs) {
                val rem = ((lockoutUntil - nowMs) / 1000L).coerceAtLeast(1L)
                return VerifySecretResult.LockedOut(rem)
            }

            val storedHash = if (usePin) snap.getString("pinHash").orEmpty() else snap.getString("passwordHash").orEmpty()
            val storedSalt = if (usePin) snap.getString("pinSalt").orEmpty() else snap.getString("passwordSalt").orEmpty()
            if (storedHash.isBlank() || storedSalt.isBlank()) {
                val label = if (usePin) "PIN" else "Password"
                return VerifySecretResult.Error("$label login is not set up on this account yet.")
            }

            val matches = withContext(Dispatchers.Default) {
                SecurityCrypto.verifySecret(candidate, storedHash, storedSalt)
            }

            if (matches) {
                runCatching {
                    privateRef.update(
                        mapOf(
                            "failedAttempts" to 0L,
                            "lockoutUntilMs" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                VerifySecretResult.Success
            } else {
                val currentFailures = (snap.getLong("failedAttempts") ?: 0L).toInt()
                val failure = SecurityCrypto.computeFailureState(currentFailures, nowMs)
                runCatching {
                    privateRef.update(
                        mapOf(
                            "failedAttempts" to failure.failedAttempts.toLong(),
                            "lockoutUntilMs" to failure.lockoutUntilMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (failure.lockedOutNow) {
                    VerifySecretResult.LockedOut(LOGIN_LOCKOUT_DURATION_MS / 1000L)
                } else {
                    val label = if (usePin) "PIN" else "password"
                    VerifySecretResult.WrongSecret(
                        remainingAttempts = failure.remainingAttempts,
                        message = "Incorrect $label. ${failure.remainingAttempts} attempt(s) left."
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid/private/account")
            VerifySecretResult.Error(friendlyAppErrorMessage(e, "Unable to verify credentials."))
        }
    }
}
