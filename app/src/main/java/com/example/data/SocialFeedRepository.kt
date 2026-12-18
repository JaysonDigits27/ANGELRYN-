package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SocialFeedRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    suspend fun ensureUserProfile(firebaseUser: FirebaseUser): Result<UserProfile> {
        val uid = firebaseUser.uid
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val privateRef = docRef.collection("private").document("account")
            val isFounder = isFounderAdminEmail(firebaseUser.email) && firebaseUser.isEmailVerified
            if (!snap.exists()) {
                val rawEmail = firebaseUser.email.orEmpty()
                val rawName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: rawEmail.substringBefore("@").ifBlank { "Poet" }
                val handleBase = rawName.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_')
                    .ifBlank { "poet" }.take(20)
                val username = "${handleBase}_${uid.take(4)}"
                val payload = mapOf(
                    "userId" to uid,
                    "username" to username,
                    "displayName" to rawName.take(80),
                    "nickname" to "",
                    "gender" to "",
                    "location" to "",
                    "bio" to "Sharing original words on ANGELRYN.",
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
                    "anonymousRevealUnlocked" to false,
                    "nglPrompt" to DEFAULT_NGL_PROMPT,
                    "allowAnonymousMessages" to true,
                    "nglBlockedWords" to emptyList<String>(),
                    "online" to true,
                    "activityStatus" to "",
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                privateRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to rawEmail.take(160),
                        "blockedUserIds" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val created = docRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(
                        id = uid,
                        userId = uid,
                        username = username,
                        displayName = rawName,
                        verifiedBadgeTier = if (isFounder) VerifiedBadgeTier.GOLD.name else VerifiedBadgeTier.NONE.name,
                        online = true
                    )
                Result.success(created)
            } else {
                runCatching {
                    docRef.update(
                        mapOf(
                            "online" to true,
                            "lastActiveAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (isFounder && snap.getString("verifiedBadgeTier") != VerifiedBadgeTier.GOLD.name) {
                    runCatching {
                        docRef.update(
                            mapOf(
                                "verifiedBadgeTier" to VerifiedBadgeTier.GOLD.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid, online = true)
                Result.success(
                    profile.copy(
                        online = true,
                        verifiedBadgeTier = if (isFounder) VerifiedBadgeTier.GOLD.name else profile.verifiedBadgeTier
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePresence(online: Boolean, activityStatus: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val payload = mutableMapOf<String, Any>(
                "online" to online,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (activityStatus != null) {
                payload["activityStatus"] = activityStatus.trim().take(60)
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.GET, "users/$userId", uid)
        )
    }

    fun observePrivateAccount(userId: String): Flow<PrivateAccount?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("private").document("account")
                .snapshots()
                .map { snap -> snap.toObject(PrivateAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.GET, "users/$userId/private/account", uid)
        )
    }

    fun observePublicWriters(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .whereEqualTo("publicAccount", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.points }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users", uid)
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.points }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users", uid)
        )
    }

    suspend fun updateProfile(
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_").take(40)
            require(cleanUsername.length >= 2) { "Username must be at least 2 characters." }
            require(displayName.trim().isNotEmpty()) { "Display name is required." }
            val payload = mutableMapOf<String, Any>(
                "username" to cleanUsername,
                "displayName" to displayName.trim().take(80),
                "nickname" to nickname.trim().take(50),
                "gender" to gender.trim().take(40),
                "location" to location.trim().take(80),
                "bio" to bio.trim().take(400),
                "favoriteCategory" to favoriteCategory.take(60),
                "avatarKey" to avatarKey.take(60),
                "coverTheme" to coverTheme.take(60),
                "publicAccount" to publicAccount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarData.isNullOrBlank()) {
                payload["avatarData"] = avatarData.take(195000)
            }
            if (coverData != null) {
                payload["coverData"] = if (coverData.isBlank()) "" else coverData.take(290000)
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePublicPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "posts", uid)
        )
    }

    suspend fun refreshPublicPosts(): Result<List<Post>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val snap = db.collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .get()
                .await()
            val list = snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "posts")
            Result.failure(e)
        }
    }

    suspend fun fetchPostById(postId: String): Post? {
        if (postId.isBlank()) return null
        return runCatching {
            requireUserId()
            db.collection("posts").document(postId).get().await()
                .toObject(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.getOrNull()
    }

    fun observeUserPosts(authorId: String): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val query = if (authorId == uid) {
            db.collection("posts").whereEqualTo("authorId", authorId)
        } else {
            db.collection("posts")
                .whereEqualTo("authorId", authorId)
                .whereEqualTo("visibility", "PUBLIC")
        }
        emitAll(
            query
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "posts", uid)
        )
    }

    fun observeAllPostsForAdmin(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "posts", uid)
        )
    }

    fun observeLikedPostIds(): Flow<Map<String, String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("liked_posts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LikedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associate { it.postId to it.reactionType }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/liked_posts", uid)
        )
    }

    fun observeBookmarks(): Flow<List<Bookmark>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Bookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/bookmarks", uid)
        )
    }

    fun observeComments(postId: String): Flow<List<Comment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "posts/$postId/comments", uid)
        )
    }

    fun observeFollowingIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.targetUserId }
                        .toSet()
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "follows", uid)
        )
    }

    suspend fun createPost(
        author: UserProfile,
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
        visibility: String = "PUBLIC"
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "posts/$postId"
        return try {
            require(body.trim().isNotEmpty()) { "Content body cannot be empty." }
            val cleanTags = hashtags.map { tag ->
                val trimmed = tag.trim()
                if (trimmed.startsWith("#")) trimmed else "#$trimmed"
            }.filter { it.length > 1 }.distinct().take(10)
            val normalizedVisibility = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"

            val payload = mutableMapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "Poet" }.take(80),
                "authorUsername" to author.username.ifBlank { "poet" }.take(40),
                "authorAvatarKey" to author.avatarKey.ifBlank { "quill_navy" }.take(60),
                "postType" to postType.name,
                "category" to category.take(60),
                "title" to title.trim().take(160),
                "body" to body.trim().take(10000),
                "quoteBackground" to quoteBackground.take(60),
                "quoteFontStyle" to quoteFontStyle.take(60),
                "mediaType" to mediaType,
                "mediaData" to mediaData?.take(290000),
                "mediaUri" to mediaUri?.take(990),
                "videoDurationSec" to videoDurationSec.coerceIn(0L, 3600L),
                "hashtags" to cleanTags,
                "challengeId" to challengeId?.take(128),
                "bookId" to bookId?.take(128),
                "bookTitle" to bookTitle?.take(160),
                "aiAssisted" to aiAssisted,
                "visibility" to normalizedVisibility,
                "featured" to false,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("posts").document(postId).set(payload).await()

            // Award gamification badges & points
            val newPoemsCount = author.poemsCount + 1L
            val newBadges = author.badges.toMutableSet()
            if (newPoemsCount >= 1L) newBadges.add("First Poem Published")
            if (newPoemsCount >= 3L) newBadges.add("Rising Poet")
            if (postType == PostType.QUOTE_CARD || postType == PostType.VIDEO) {
                newBadges.add("Creative Soul")
            }
            if (postType == PostType.CHALLENGE_ENTRY && !challengeId.isNullOrBlank()) {
                newBadges.add("Challenge Champion")
                runCatching {
                    db.collection("challenges").document(challengeId).update(
                        mapOf(
                            "entriesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "poemsCount" to newPoemsCount,
                    "points" to (author.points + 25L),
                    "badges" to newBadges.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(postId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(
        post: Post,
        currentUser: UserProfile,
        reactionType: ReactionType,
        existingReaction: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val likeDocRef = db.collection("users").document(uid).collection("liked_posts").document(post.id)
        val postRef = db.collection("posts").document(post.id)
        return try {
            val likeSnap = likeDocRef.get().await()
            val liveExisting = if (likeSnap.exists()) {
                likeSnap.getString("reactionType") ?: existingReaction
            } else {
                null
            }
            if (liveExisting == reactionType.name) {
                likeDocRef.delete().await()
                val postSnap = postRef.get().await()
                val currentLikes = postSnap.getLong("likesCount") ?: post.likesCount
                if (currentLikes > 0L) {
                    postRef.update(
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                runCatching {
                    val authorRef = db.collection("users").document(post.authorId)
                    val authorSnap = authorRef.get().await()
                    val currentReceived = authorSnap.getLong("likesReceivedCount") ?: 0L
                    if (currentReceived > 0L) {
                        authorRef.update(
                            mapOf(
                                "likesReceivedCount" to FieldValue.increment(-1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            } else if (liveExisting != null) {
                likeDocRef.update("reactionType", reactionType.name).await()
            } else {
                likeDocRef.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "reactionType" to reactionType.name,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                postRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                runCatching {
                    db.collection("users").document(post.authorId).update(
                        mapOf(
                            "likesReceivedCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (post.authorId != uid) {
                    val likeNotifId = "like_${post.id}_${uid}".take(128)
                    createNotificationInternal(
                        recipientId = post.authorId,
                        actorId = uid,
                        actorName = currentUser.displayName.ifBlank { "A writer" },
                        actorUsername = currentUser.username,
                        actorAvatarKey = currentUser.avatarKey,
                        actorAvatarData = currentUser.avatarData,
                        type = NotificationType.LIKE,
                        message = "${currentUser.displayName} reacted ${reactionType.emoji} to \"${post.title.ifBlank { "your piece" }}\".",
                        targetId = post.id,
                        customId = likeNotifId
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(post: Post, currentlyBookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("users").document(uid).collection("bookmarks").document(post.id)
        return try {
            if (currentlyBookmarked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "postTitle" to post.title.ifBlank { post.body.take(40) }.take(160),
                        "authorName" to post.authorName.take(80),
                        "category" to post.category.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        post: Post,
        author: UserProfile,
        body: String,
        parentCommentId: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val commentId = "c_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "posts/${post.id}/comments/$commentId"
        return try {
            require(body.trim().isNotEmpty()) { "Comment cannot be empty." }
            val payload = mutableMapOf<String, Any?>(
                "postId" to post.id,
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "Poet" }.take(80),
                "authorUsername" to author.username.ifBlank { "poet" }.take(40),
                "parentCommentId" to parentCommentId?.take(128),
                "body" to body.trim().take(1500),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("posts").document(post.id)
                .collection("comments").document(commentId)
                .set(payload).await()

            db.collection("posts").document(post.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (post.authorId != uid) {
                createNotificationInternal(
                    recipientId = post.authorId,
                    actorId = uid,
                    actorName = author.displayName.ifBlank { "A reader" },
                    actorUsername = author.username,
                    actorAvatarKey = author.avatarKey,
                    actorAvatarData = author.avatarData,
                    type = if (parentCommentId != null) NotificationType.REPLY else NotificationType.COMMENT,
                    message = "${author.displayName} commented on \"${post.title.ifBlank { "your poem" }}\": \"${body.trim().take(60)}\"",
                    targetId = post.id,
                    secondaryTargetId = commentId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementShareCount(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePost(
        postId: String,
        title: String,
        body: String,
        category: String,
        hashtags: List<String>
    ): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            require(body.trim().isNotEmpty()) { "Content body cannot be empty." }
            val cleanTags = hashtags.map { tag ->
                val trimmed = tag.trim()
                if (trimmed.startsWith("#")) trimmed else "#$trimmed"
            }.filter { it.length > 1 }.distinct().take(10)
            db.collection("posts").document(postId).update(
                mapOf(
                    "title" to title.trim().take(160),
                    "body" to body.trim().take(10000),
                    "category" to category.take(60),
                    "hashtags" to cleanTags,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePostVisibility(postId: String, visibility: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            val normalized = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"
            db.collection("posts").document(postId).update(
                mapOf(
                    "visibility" to normalized,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        currentUser: UserProfile,
        targetUser: UserProfile,
        isCurrentlyFollowing: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == targetUser.userId) return Result.success(Unit)
        val followId = "${uid}_${targetUser.userId}".take(128)
        val followRef = db.collection("follows").document(followId)
        return try {
            val snap = followRef.get().await()
            if (isCurrentlyFollowing || snap.exists() && isCurrentlyFollowing) {
                if (snap.exists()) {
                    followRef.delete().await()
                }
                if (targetUser.followersCount > 0L) {
                    runCatching {
                        db.collection("users").document(targetUser.userId).update(
                            mapOf(
                                "followersCount" to FieldValue.increment(-1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                if (currentUser.followingCount > 0L) {
                    runCatching {
                        db.collection("users").document(uid).update(
                            mapOf(
                                "followingCount" to FieldValue.increment(-1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            } else {
                if (!snap.exists()) {
                    followRef.set(
                        mapOf(
                            "followerId" to uid,
                            "targetUserId" to targetUser.userId,
                            "followerName" to currentUser.displayName.ifBlank { "Poet" }.take(80),
                            "targetName" to targetUser.displayName.ifBlank { "Writer" }.take(80),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                runCatching {
                    db.collection("users").document(targetUser.userId).update(
                        mapOf(
                            "followersCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                runCatching {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "followingCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val followNotifId = "follow_${uid}_${targetUser.userId}".take(128)
                createNotificationInternal(
                    recipientId = targetUser.userId,
                    actorId = uid,
                    actorName = currentUser.displayName.ifBlank { "A writer" },
                    actorUsername = currentUser.username,
                    actorAvatarKey = currentUser.avatarKey,
                    actorAvatarData = currentUser.avatarData,
                    type = NotificationType.FOLLOW,
                    message = "${currentUser.displayName} started following your poetry.",
                    targetId = uid,
                    customId = followNotifId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, followRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetOwnerId: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "reports/$reportId"
        return try {
            require(reason.trim().length >= 3) { "Please describe the reason (at least 3 characters)." }
            db.collection("reports").document(reportId).set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "targetOwnerId" to targetOwnerId.take(128),
                    "reason" to reason.trim().take(500),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBlockUser(targetUserId: String, currentlyBlocked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/account"
        return try {
            val ref = db.collection("users").document(uid).collection("private").document("account")
            val snap = ref.get().await()
            val currentList = (snap.get("blockedUserIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val updated = if (currentlyBlocked) {
                currentList - targetUserId
            } else {
                (currentList + targetUserId).distinct().take(200)
            }
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "blockedUserIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "email" to (auth.currentUser?.email ?: ""),
                        "blockedUserIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- FOUNDER SUPER ADMIN USER CONTROLS ---

    suspend fun adminSetVerificationBadgeTier(
        targetUser: UserProfile,
        tier: VerifiedBadgeTier
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUser.badgeTier() == VerifiedBadgeTier.GOLD && tier != VerifiedBadgeTier.GOLD) {
            return Result.failure(IllegalStateException("The official Founder Gold Seal cannot be revoked."))
        }
        val path = "users/${targetUser.userId}"
        return try {
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "verifiedBadgeTier" to tier.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (targetUser.userId != adminUid) {
                val msg = when (tier) {
                    VerifiedBadgeTier.BLUE -> "Founder honored you with a free Blue Verified Badge!"
                    VerifiedBadgeTier.NONE -> "Your verification badge status was updated by the Founder."
                    VerifiedBadgeTier.GOLD -> "Founder verification active."
                }
                createNotificationInternal(
                    recipientId = targetUser.userId,
                    actorId = adminUid,
                    actorName = FOUNDER_NAME,
                    actorUsername = FOUNDER_USERNAME,
                    actorAvatarKey = "sampaguita_gold",
                    type = NotificationType.VERIFICATION,
                    message = msg,
                    targetId = "BLUE_BADGE"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserFeatured(targetUser: UserProfile): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/${targetUser.userId}"
        return try {
            val nextFeatured = !targetUser.featured
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "featured" to nextFeatured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (nextFeatured && targetUser.userId != adminUid) {
                createNotificationInternal(
                    recipientId = targetUser.userId,
                    actorId = adminUid,
                    actorName = FOUNDER_NAME,
                    actorUsername = FOUNDER_USERNAME,
                    actorAvatarKey = "sampaguita_gold",
                    type = NotificationType.ADMIN_NOTICE,
                    message = "Congratulations! You are featured on the ANGELRYN Discover page!",
                    targetId = targetUser.userId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminNominateUser(targetUser: UserProfile, nominationTitle: String): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = nominationTitle.trim().take(80)
        val path = "users/${targetUser.userId}"
        return try {
            val updatedBadges = targetUser.badges.toMutableList()
            if (cleanTitle.isNotBlank() && cleanTitle !in updatedBadges) {
                updatedBadges.add(0, cleanTitle)
            }
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "nominatedTitle" to cleanTitle,
                    "featured" to if (cleanTitle.isNotBlank()) true else targetUser.featured,
                    "badges" to updatedBadges.take(25),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (cleanTitle.isNotBlank() && targetUser.userId != adminUid) {
                createNotificationInternal(
                    recipientId = targetUser.userId,
                    actorId = adminUid,
                    actorName = FOUNDER_NAME,
                    actorUsername = FOUNDER_USERNAME,
                    actorAvatarKey = "sampaguita_gold",
                    type = NotificationType.ADMIN_NOTICE,
                    message = "Founder nominated you as \"$cleanTitle\" on ANGELRYN!",
                    targetId = targetUser.userId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserRestricted(targetUser: UserProfile): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/${targetUser.userId}"
        return try {
            val nextRestricted = !targetUser.restricted
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "restricted" to nextRestricted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (targetUser.userId != adminUid) {
                createNotificationInternal(
                    recipientId = targetUser.userId,
                    actorId = adminUid,
                    actorName = FOUNDER_NAME,
                    actorUsername = FOUNDER_USERNAME,
                    actorAvatarKey = "sampaguita_gold",
                    type = NotificationType.ADMIN_NOTICE,
                    message = if (nextRestricted) {
                        "Your posting and messaging actions have been temporarily restricted by Moderation."
                    } else {
                        "Your posting and messaging restrictions have been lifted."
                    },
                    targetId = targetUser.userId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAwardWriter(
        targetUser: UserProfile,
        pointsToAdd: Long,
        customBadge: String,
        reasonNote: String
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/${targetUser.userId}"
        return try {
            val safePoints = pointsToAdd.coerceIn(0L, 5000L)
            val cleanBadge = customBadge.trim().take(48)
            require(safePoints > 0L || cleanBadge.isNotEmpty()) {
                "Enter points or a custom honor badge to award."
            }
            val updatedBadges = targetUser.badges.toMutableList()
            if (cleanBadge.isNotEmpty() && cleanBadge !in updatedBadges) {
                updatedBadges.add(0, cleanBadge)
            }
            val newPoints = (targetUser.points + safePoints).coerceAtLeast(0L)
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "points" to newPoints,
                    "badges" to updatedBadges.take(25),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (targetUser.userId != adminUid) {
                val rewardSummary = buildList {
                    if (safePoints > 0L) add("+$safePoints literary pts")
                    if (cleanBadge.isNotEmpty()) add("badge \"$cleanBadge\"")
                }.joinToString(" & ")
                val noteSuffix = reasonNote.trim().takeIf { it.isNotBlank() }?.let { " — $it" } ?: ""
                createNotificationInternal(
                    recipientId = targetUser.userId,
                    actorId = adminUid,
                    actorName = FOUNDER_NAME,
                    actorUsername = FOUNDER_USERNAME,
                    actorAvatarKey = "sampaguita_gold",
                    type = NotificationType.ADMIN_NOTICE,
                    message = "Founder awarded you $rewardSummary$noteSuffix",
                    targetId = targetUser.userId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    internal suspend fun createNotificationInternal(
        recipientId: String,
        actorId: String,
        actorName: String,
        actorUsername: String = "",
        actorAvatarKey: String = "quill_navy",
        actorAvatarData: String? = null,
        type: NotificationType,
        message: String,
        targetId: String,
        secondaryTargetId: String = "",
        customId: String? = null
    ) {
        runCatching {
            val notifId = customId?.takeIf { it.isNotBlank() }?.take(128)
                ?: "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipientId,
                "actorId" to actorId,
                "actorName" to actorName.take(80),
                "actorUsername" to actorUsername.take(40),
                "actorAvatarKey" to actorAvatarKey.ifBlank { "quill_navy" }.take(60),
                "type" to type.name,
                "message" to message.take(300),
                "targetId" to targetId.take(128),
                "secondaryTargetId" to secondaryTargetId.take(128),
                "readStatus" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            actorAvatarData?.takeIf { it.isNotBlank() }?.let {
                payload["actorAvatarData"] = it.take(195000)
            }
            db.collection("users").document(recipientId)
                .collection("notifications").document(notifId)
                .set(payload).await()
        }
    }
}
