package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SocialPlusRepository(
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
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fs == null && error is CancellationException) throw error
            val ex = fs ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // ==================== 1. STORIES & HIGHLIGHTS ====================

    fun observeStories(): Flow<List<StoryItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("stories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "stories", uid)
        )
    }

    suspend fun createStory(
        author: UserProfile,
        mediaType: String,
        text: String,
        mediaData: String?,
        mediaUri: String? = null,
        extraMediaData: List<String> = emptyList(),
        videoDurationSec: Long = 0L,
        trimStartSec: Long = 0L,
        trimEndSec: Long = STORY_MAX_DURATION_SEC,
        musicVideoId: String = "",
        musicTitle: String = "",
        musicArtist: String = "",
        musicStartSec: Long = 0L,
        stickers: List<String> = emptyList(),
        subtitleText: String = "",
        bgTheme: String,
        visibility: String,
        allowedViewerIds: List<String>,
        hiddenFromUserIds: List<String> = emptyList(),
        isHighlight: Boolean,
        highlightTitle: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val storyId = "st_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "stories/$storyId"
        return try {
            val cleanedExtras = extraMediaData.filter { it.isNotBlank() }.take(STORY_MAX_PHOTOS - 1).map { it.take(160000) }
            val resolvedType = when {
                mediaType == "VIDEO" && !mediaUri.isNullOrBlank() -> "VIDEO"
                cleanedExtras.isNotEmpty() && !mediaData.isNullOrBlank() -> "MULTI_IMAGE"
                mediaType in listOf("TEXT", "POEM", "QUOTE", "IMAGE") -> mediaType
                else -> "TEXT"
            }
            require(text.trim().isNotEmpty() || !mediaData.isNullOrBlank() || !mediaUri.isNullOrBlank() || musicVideoId.isNotBlank()) {
                "Add text, a photo, a video, or music to share a story."
            }
            val (safeStart, safeEnd) = clampStoryTrim(
                startSec = trimStartSec,
                endSec = trimEndSec,
                mediaMaxSec = if (resolvedType == "VIDEO" && videoDurationSec > 0L) videoDurationSec else STORY_MAX_DURATION_SEC
            )
            val nowMs = System.currentTimeMillis()
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "Poet" }.take(80),
                "authorUsername" to author.username.ifBlank { "poet" }.take(40),
                "authorAvatarKey" to author.avatarKey.ifBlank { "quill_navy" }.take(60),
                "mediaType" to resolvedType,
                "text" to text.trim().take(1200),
                "extraMediaData" to cleanedExtras,
                "videoDurationSec" to videoDurationSec.coerceIn(0L, 3600L),
                "trimStartSec" to safeStart,
                "trimEndSec" to safeEnd,
                "musicVideoId" to musicVideoId.trim().take(20),
                "musicTitle" to musicTitle.trim().take(100),
                "musicArtist" to musicArtist.trim().take(80),
                "musicStartSec" to musicStartSec.coerceIn(0L, 3600L),
                "stickers" to stickers.map { it.trim().take(32) }.filter { it.isNotEmpty() }.distinct().take(10),
                "subtitleText" to subtitleText.trim().take(300),
                "bgTheme" to bgTheme.ifBlank { "deep_navy" }.take(40),
                "visibility" to visibility.takeIf { it in listOf("PUBLIC", "FOLLOWERS", "CLOSE_FRIENDS") }.orEmpty().ifBlank { "PUBLIC" },
                "allowedViewerIds" to allowedViewerIds.distinct().take(100),
                "hiddenFromUserIds" to hiddenFromUserIds
                    .map { it.trim().removePrefix("@").take(40) }
                    .filter { it.isNotEmpty() }
                    .distinctBy { it.lowercase() }
                    .take(100),
                "isHighlight" to isHighlight,
                "highlightTitle" to highlightTitle.trim().take(40),
                "viewerIds" to emptyList<String>(),
                "reactions" to emptyMap<String, String>(),
                "reactionCounts" to emptyMap<String, Long>(),
                "reactionsByUser" to emptyMap<String, String>(),
                "expiresAtMs" to (nowMs + STORY_EXPIRY_MS),
                "createdAt" to FieldValue.serverTimestamp()
            )
            author.avatarData?.takeIf { it.isNotBlank() }?.let {
                payload["authorAvatarData"] = it.take(195000)
            }
            mediaData?.takeIf { it.isNotBlank() }?.let {
                payload["mediaData"] = it.take(220000)
            }
            mediaUri?.takeIf { it.isNotBlank() }?.let {
                payload["mediaUri"] = it.take(980)
            }
            db.collection("stories").document(storyId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(story: StoryItem) {
        val uid = auth.currentUser?.uid ?: return
        if (story.id.isBlank() || story.authorId == uid || uid in story.viewerIds) return
        if (story.viewerIds.size >= 200) return
        runCatching {
            db.collection("stories").document(story.id)
                .update("viewerIds", FieldValue.arrayUnion(uid)).await()
        }
    }

    /**
     * Adds cumulative emoji reactions (e.g., ❤️x3 + 👏x1) via transaction so tapping multiple times
     * or combining emojis accurately stacks and notifies the story owner.
     */
    suspend fun reactToStoryBatch(
        story: StoryItem,
        actor: UserProfile,
        addedCounts: Map<String, Long>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanAdded = addedCounts.filter { it.key.isNotBlank() && it.value > 0L }
        if (cleanAdded.isEmpty()) return Result.success(Unit)
        val path = "stories/${story.id}"
        return try {
            val ref = db.collection("stories").document(story.id)
            var latestCombinedSummary = ""
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                val rawReactions = (snap.get("reactions") as? Map<*, *>)?.entries
                    ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
                    ?.toMap()?.toMutableMap() ?: mutableMapOf()
                val rawTotals = (snap.get("reactionCounts") as? Map<*, *>)?.entries
                    ?.mapNotNull { (k, v) ->
                        if (k is String && v is Number) k to v.toLong().coerceAtLeast(0L) else null
                    }?.toMap()?.toMutableMap() ?: mutableMapOf()
                val rawByUser = (snap.get("reactionsByUser") as? Map<*, *>)?.entries
                    ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
                    ?.toMap()?.toMutableMap() ?: mutableMapOf()

                val userMap = parseReactionSummary(rawByUser[uid]).toMutableMap()
                cleanAdded.forEach { (emoji, delta) ->
                    val safeDelta = delta.coerceIn(1L, 50L)
                    rawTotals[emoji] = ((rawTotals[emoji] ?: 0L) + safeDelta).coerceAtMost(99999L)
                    userMap[emoji] = ((userMap[emoji] ?: 0L) + safeDelta).coerceAtMost(999L)
                    rawReactions[uid] = emoji.take(8)
                }
                val encodedUser = encodeReactionSummary(userMap)
                rawByUser[uid] = encodedUser
                latestCombinedSummary = formatReactionSummaryReadable(encodedUser)

                tx.update(
                    ref,
                    mapOf(
                        "reactions" to rawReactions,
                        "reactionCounts" to rawTotals,
                        "reactionsByUser" to rawByUser
                    )
                )
            }.await()

            if (story.authorId != uid && latestCombinedSummary.isNotBlank()) {
                val batchLabel = cleanAdded.entries.joinToString(" ") { (e, c) ->
                    if (c > 1L) "$e×$c" else e
                }
                notifyUser(
                    recipientId = story.authorId,
                    actor = actor,
                    type = NotificationType.STORY,
                    message = "${actor.displayName} sent $batchLabel to your story (Total: $latestCombinedSummary)",
                    targetId = story.id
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

    suspend fun reactToStory(story: StoryItem, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "stories/${story.id}"
        return try {
            val updated = story.reactions.toMutableMap()
            updated[uid] = emoji.take(8)
            db.collection("stories").document(story.id)
                .update("reactions", updated).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStoryHighlight(story: StoryItem, title: String): Result<Unit> {
        val path = "stories/${story.id}"
        return try {
            requireUserId()
            db.collection("stories").document(story.id).update(
                mapOf(
                    "isHighlight" to !story.isHighlight,
                    "highlightTitle" to if (!story.isHighlight) title.trim().ifBlank { "Memories" }.take(40) else ""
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

    suspend fun deleteStory(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeStoryReplies(storyId: String): Flow<List<StoryReply>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("stories").document(storyId).collection("replies")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoryReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "stories/$storyId/replies", uid)
        )
    }

    suspend fun sendStoryReply(story: StoryItem, sender: UserProfile, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = text.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Reply cannot be empty."))
        val replyId = "sr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "stories/${story.id}/replies/$replyId"
        return try {
            db.collection("stories").document(story.id).collection("replies").document(replyId)
                .set(
                    mapOf(
                        "storyId" to story.id,
                        "senderId" to uid,
                        "senderName" to sender.displayName.ifBlank { "Poet" }.take(80),
                        "senderAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                        "text" to clean.take(400),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (story.authorId != uid) {
                notifyUser(
                    recipientId = story.authorId,
                    actor = sender,
                    type = NotificationType.STORY,
                    message = "${sender.displayName} replied to your story: \"${clean.take(80)}\"",
                    targetId = story.id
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

    // ==================== 2. CLOSE FRIENDS & PROFILE CUSTOMIZATION ====================

    suspend fun toggleCloseFriend(targetUserId: String, currentList: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/private/account"
        return try {
            val updated = if (targetUserId in currentList) {
                currentList - targetUserId
            } else {
                (currentList + targetUserId).distinct().take(100)
            }
            val ref = db.collection("users").document(uid).collection("private").document("account")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "closeFriendIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "email" to auth.currentUser?.email.orEmpty().take(160),
                        "blockedUserIds" to emptyList<String>(),
                        "closeFriendIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileCustomization(
        profileTheme: String,
        favoriteQuote: String,
        featuredPostIds: List<String>,
        featuredBookIds: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "profileTheme" to profileTheme.ifBlank { "classic_navy" }.take(40),
                    "favoriteQuote" to favoriteQuote.trim().take(280),
                    "featuredPostIds" to featuredPostIds.distinct().take(6),
                    "featuredBookIds" to featuredBookIds.distinct().take(6),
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

    suspend fun updateProfileMusic(
        videoId: String,
        title: String,
        artist: String,
        startSec: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "profileMusicVideoId" to videoId.trim().take(20),
                    "profileMusicTitle" to title.trim().take(100),
                    "profileMusicArtist" to artist.trim().take(80),
                    "profileMusicStartSec" to startSec.coerceIn(0L, 3600L),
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

    suspend fun incrementProfileView(targetUserId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (targetUserId.isBlank() || targetUserId == uid) return
        runCatching {
            val ref = db.collection("users").document(targetUserId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                val curr = snap.getLong("profileViewsCount") ?: 0L
                tx.update(
                    ref,
                    mapOf(
                        "profileViewsCount" to (curr + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        }
    }

    suspend fun incrementPostView(postId: String, authorId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (postId.isBlank() || authorId == uid) return
        runCatching {
            val ref = db.collection("posts").document(postId)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                val curr = snap.getLong("viewsCount") ?: 0L
                tx.update(
                    ref,
                    mapOf(
                        "viewsCount" to (curr + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        }
    }

    // ==================== 3. PERSONAL COLLECTIONS ====================

    fun observeCollections(): Flow<List<PersonalCollection>> = flow {
        val uid = requireUserId()
        val publicFlow = db.collection("collections")
            .whereEqualTo("isPublic", true)
            .snapshots()
            .map { snap -> snap.toObjects(PersonalCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }
        val mineFlow = db.collection("collections")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(PersonalCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "collections", uid)
        emitAll(
            combine(publicFlow, mineFlow) { pub, mine ->
                (mine + pub)
                    .distinctBy { it.id }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }.flowOn(Dispatchers.Default)
        )
    }

    suspend fun saveCollection(col: PersonalCollection): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val colId = col.id.ifBlank { "col_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val path = "collections/$colId"
        return try {
            require(col.name.trim().length >= 2) { "Folder name must be at least 2 characters." }
            val ref = db.collection("collections").document(colId)
            if (col.id.isBlank()) {
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to col.name.trim().take(60),
                        "description" to col.description.trim().take(200),
                        "isPublic" to col.isPublic,
                        "postIds" to col.postIds.distinct().take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to col.name.trim().take(60),
                        "description" to col.description.trim().take(200),
                        "isPublic" to col.isPublic,
                        "postIds" to col.postIds.distinct().take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (col.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostInCollection(col: PersonalCollection, postId: String): Result<Boolean> {
        val path = "collections/${col.id}"
        return try {
            requireUserId()
            val added = postId !in col.postIds
            val updated = if (added) (col.postIds + postId).distinct().take(100) else col.postIds - postId
            db.collection("collections").document(col.id).update(
                mapOf(
                    "postIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCollection(colId: String): Result<Unit> {
        val path = "collections/$colId"
        return try {
            requireUserId()
            db.collection("collections").document(colId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ==================== 4. ANGELRYN VOICE ====================

    fun observeVoicePosts(): Flow<List<VoicePost>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("voice_posts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VoicePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "voice_posts", uid)
        )
    }

    suspend fun publishVoicePost(
        author: UserProfile,
        title: String,
        description: String,
        category: String,
        audioData: String,
        durationSec: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val voiceId = "vp_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "voice_posts/$voiceId"
        return try {
            require(title.trim().length >= 2) { "Add a title for your recording." }
            require(audioData.isNotBlank()) { "Record audio before publishing." }
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "Poet" }.take(80),
                "authorUsername" to author.username.take(40),
                "authorAvatarKey" to author.avatarKey.ifBlank { "quill_navy" }.take(60),
                "title" to title.trim().take(120),
                "description" to description.trim().take(400),
                "category" to category.ifBlank { "Spoken Word" }.take(40),
                "audioData" to audioData.take(750000),
                "durationSec" to durationSec.coerceIn(1L, 120L),
                "likedBy" to emptyList<String>(),
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
            author.avatarData?.takeIf { it.isNotBlank() }?.let {
                payload["authorAvatarData"] = it.take(195000)
            }
            db.collection("voice_posts").document(voiceId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikeVoicePost(post: VoicePost, actor: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "voice_posts/${post.id}"
        return try {
            val liked = uid in post.likedBy
            val updated = if (liked) post.likedBy - uid else (post.likedBy + uid).distinct().take(500)
            db.collection("voice_posts").document(post.id)
                .update("likedBy", updated).await()
            if (!liked && post.authorId != uid) {
                notifyUser(
                    recipientId = post.authorId,
                    actor = actor,
                    type = NotificationType.VOICE,
                    message = "${actor.displayName} liked your spoken-word piece \"${post.title}\"",
                    targetId = post.id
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

    suspend fun deleteVoicePost(voiceId: String): Result<Unit> {
        val path = "voice_posts/$voiceId"
        return try {
            requireUserId()
            db.collection("voice_posts").document(voiceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeVoiceComments(voiceId: String): Flow<List<VoiceComment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("voice_posts").document(voiceId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VoiceComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "voice_posts/$voiceId/comments", uid)
        )
    }

    suspend fun addVoiceComment(post: VoicePost, author: UserProfile, body: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = body.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        val cid = "vc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "voice_posts/${post.id}/comments/$cid"
        return try {
            db.collection("voice_posts").document(post.id).collection("comments").document(cid)
                .set(
                    mapOf(
                        "voiceId" to post.id,
                        "authorId" to uid,
                        "authorName" to author.displayName.ifBlank { "Poet" }.take(80),
                        "body" to clean.take(500),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            runCatching {
                db.collection("voice_posts").document(post.id)
                    .update("commentsCount", post.commentsCount + 1L).await()
            }
            if (post.authorId != uid) {
                notifyUser(
                    recipientId = post.authorId,
                    actor = author,
                    type = NotificationType.VOICE,
                    message = "${author.displayName} commented on \"${post.title}\"",
                    targetId = post.id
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

    // ==================== 5. COLLABORATION STUDIO ====================

    fun observeCollabProjects(): Flow<List<CollabProject>> = flow {
        val uid = requireUserId()
        val publishedFlow = db.collection("collab_projects")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap -> snap.toObjects(CollabProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }
        val ownedFlow = db.collection("collab_projects")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap -> snap.toObjects(CollabProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "collab_projects", uid)
        val collabFlow = db.collection("collab_projects")
            .whereArrayContains("collaboratorIds", uid)
            .snapshots()
            .map { snap -> snap.toObjects(CollabProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }
        emitAll(
            combine(publishedFlow, ownedFlow, collabFlow) { pub, owned, collab ->
                (owned + collab + pub)
                    .distinctBy { it.id }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }.flowOn(Dispatchers.Default)
        )
    }

    suspend fun createCollabProject(
        owner: UserProfile,
        title: String,
        description: String,
        openingLines: String,
        invitedWriters: List<UserProfile>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val pid = "cp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "collab_projects/$pid"
        return try {
            require(title.trim().length >= 2) { "Project title is required." }
            val collabIds = (listOf(uid) + invitedWriters.map { it.userId }).distinct().take(20)
            val collabNames = buildMap {
                put(uid, owner.displayName.ifBlank { "Owner" }.take(60))
                invitedWriters.forEach { put(it.userId, it.displayName.ifBlank { "Writer" }.take(60)) }
            }
            val initialContribs = if (openingLines.isNotBlank()) {
                listOf(encodeContribution(uid, owner.displayName.ifBlank { "Owner" }, openingLines))
            } else emptyList()
            db.collection("collab_projects").document(pid).set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to owner.displayName.ifBlank { "Owner" }.take(80),
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(300),
                    "draftBody" to openingLines.trim().take(6000),
                    "collaboratorIds" to collabIds,
                    "collaboratorNames" to collabNames,
                    "contributions" to initialContribs,
                    "status" to "DRAFT",
                    "publishedPostId" to "",
                    "requireOwnerApproval" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            invitedWriters.filter { it.userId != uid }.forEach { w ->
                notifyUser(
                    recipientId = w.userId,
                    actor = owner,
                    type = NotificationType.COLLAB,
                    message = "${owner.displayName} invited you to collaborate on \"${title.trim()}\"",
                    targetId = pid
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

    suspend fun addCollabContribution(
        project: CollabProject,
        contributor: UserProfile,
        stanza: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = stanza.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Write a line or stanza first."))
        val path = "collab_projects/${project.id}"
        return try {
            val newEntry = encodeContribution(uid, contributor.displayName.ifBlank { "Writer" }, clean)
            val updatedContribs = (project.contributions + newEntry).takeLast(40)
            val combinedDraft = updatedContribs.joinToString("\n\n") { decodeContribution(it).text }.take(6000)
            db.collection("collab_projects").document(project.id).update(
                mapOf(
                    "contributions" to updatedContribs,
                    "draftBody" to combinedDraft,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            project.collaboratorIds.filter { it != uid }.forEach { targetUid ->
                notifyUser(
                    recipientId = targetUid,
                    actor = contributor,
                    type = NotificationType.COLLAB,
                    message = "${contributor.displayName} added a stanza to \"${project.title}\"",
                    targetId = project.id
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

    suspend fun markCollabPublished(project: CollabProject, postId: String, publisher: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "collab_projects/${project.id}"
        return try {
            db.collection("collab_projects").document(project.id).update(
                mapOf(
                    "status" to "PUBLISHED",
                    "publishedPostId" to postId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            project.collaboratorIds.filter { it != uid }.forEach { targetUid ->
                notifyUser(
                    recipientId = targetUid,
                    actor = publisher,
                    type = NotificationType.COLLAB,
                    message = "\"${project.title}\" was published with your contributor credit!",
                    targetId = postId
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

    suspend fun deleteCollabProject(projectId: String): Result<Unit> {
        val path = "collab_projects/$projectId"
        return try {
            requireUserId()
            db.collection("collab_projects").document(projectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ==================== 6. WRITER OF THE WEEK ====================

    fun observeWeeklyAwards(): Flow<List<WeeklyAward>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("weekly_awards")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WeeklyAward::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "weekly_awards", uid)
        )
    }

    suspend fun saveWeeklyAward(award: WeeklyAward, founder: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val awardId = award.id.ifBlank { "wa_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val path = "weekly_awards/$awardId"
        return try {
            require(award.winnerUserId.isNotBlank()) { "Select a writer to recognize." }
            val payload = mutableMapOf<String, Any>(
                "category" to award.category.takeIf { it in WEEKLY_AWARD_CATEGORIES }.orEmpty().ifBlank { "Rising Poet" },
                "winnerUserId" to award.winnerUserId.take(128),
                "winnerName" to award.winnerName.take(80),
                "winnerUsername" to award.winnerUsername.take(40),
                "winnerAvatarKey" to award.winnerAvatarKey.ifBlank { "quill_navy" }.take(60),
                "weekLabel" to award.weekLabel.ifBlank { nowInManila().displayLabel }.take(40),
                "workTitle" to award.workTitle.trim().take(120),
                "note" to award.note.trim().take(240),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            award.winnerAvatarData?.takeIf { it.isNotBlank() }?.let {
                payload["winnerAvatarData"] = it.take(195000)
            }
            db.collection("weekly_awards").document(awardId).set(payload).await()
            notifyUser(
                recipientId = award.winnerUserId,
                actor = founder,
                type = NotificationType.WEEKLY_AWARD,
                message = "Congratulations! You were named ${award.category} on ANGELRYN!",
                targetId = award.winnerUserId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWeeklyAward(awardId: String): Result<Unit> {
        val path = "weekly_awards/$awardId"
        return try {
            requireUserId()
            db.collection("weekly_awards").document(awardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ==================== 7. ANGELRYN EVENTS ====================

    fun observeLiteraryEvents(): Flow<List<LiteraryEvent>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("literary_events")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiteraryEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { if (it.dateMillis > 0L) it.dateMillis else Long.MAX_VALUE }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "literary_events", uid)
        )
    }

    suspend fun createLiteraryEvent(
        organizer: UserProfile,
        title: String,
        description: String,
        eventType: String,
        dateLabel: String,
        dateMillis: Long,
        locationOrLink: String,
        announcement: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val eventId = "le_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "literary_events/$eventId"
        return try {
            require(title.trim().length >= 3) { "Event title must be at least 3 characters." }
            db.collection("literary_events").document(eventId).set(
                mapOf(
                    "organizerId" to uid,
                    "organizerName" to organizer.displayName.ifBlank { "Organizer" }.take(80),
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(600),
                    "eventType" to eventType.takeIf { it in LITERARY_EVENT_TYPES }.orEmpty().ifBlank { "Poetry Competition" },
                    "dateLabel" to dateLabel.trim().take(80),
                    "dateMillis" to dateMillis.coerceAtLeast(0L),
                    "locationOrLink" to locationOrLink.trim().take(200),
                    "attendeeIds" to listOf(uid),
                    "announcement" to announcement.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun toggleEventRsvp(event: LiteraryEvent, actor: UserProfile): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "literary_events/${event.id}"
        return try {
            val joined = uid !in event.attendeeIds
            val updated = if (joined) (event.attendeeIds + uid).distinct().take(500) else event.attendeeIds - uid
            db.collection("literary_events").document(event.id)
                .update("attendeeIds", updated).await()
            if (joined) {
                notifyUser(
                    recipientId = uid,
                    actor = actor,
                    type = NotificationType.EVENT,
                    message = "Reminder saved for \"${event.title}\" (${event.dateLabel}).",
                    targetId = event.id
                )
            }
            Result.success(joined)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLiteraryEvent(eventId: String): Result<Unit> {
        val path = "literary_events/$eventId"
        return try {
            requireUserId()
            db.collection("literary_events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun notifyUser(
        recipientId: String,
        actor: UserProfile,
        type: NotificationType,
        message: String,
        targetId: String,
        customId: String? = null
    ) {
        runCatching {
            val notifId = customId ?: "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipientId,
                "actorId" to actor.userId.ifBlank { auth.currentUser?.uid.orEmpty() },
                "actorName" to actor.displayName.ifBlank { "ANGELRYN" }.take(80),
                "actorUsername" to actor.username.take(40),
                "actorAvatarKey" to actor.avatarKey.ifBlank { "quill_navy" }.take(60),
                "type" to type.name,
                "message" to message.take(300),
                "targetId" to targetId.take(128),
                "secondaryTargetId" to "",
                "readStatus" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            actor.avatarData?.takeIf { it.isNotBlank() }?.let {
                payload["actorAvatarData"] = it.take(195000)
            }
            db.collection("users").document(recipientId)
                .collection("notifications").document(notifId)
                .set(payload).await()
        }
    }
}
