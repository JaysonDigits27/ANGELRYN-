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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LiteratureRepository(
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

    // --- DIGITAL BOOKSHELF ---

    fun observePublicBooks(): Flow<List<Book>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("books")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "books", uid)
        )
    }

    fun observeUserBooks(authorId: String): Flow<List<Book>> = flow {
        val uid = requireUserId()
        val isOwnProfile = authorId == uid
        val query = if (isOwnProfile) {
            db.collection("books").whereEqualTo("authorId", authorId)
        } else {
            db.collection("books").whereEqualTo("visibility", "PUBLIC")
        }
        emitAll(
            query
                .snapshots()
                .map { snap ->
                    snap.toObjects(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .let { books ->
                            if (isOwnProfile) books else books.filter { it.authorId == authorId }
                        }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "books", uid)
        )
    }

    fun observeAllBooksForAdmin(): Flow<List<Book>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("books")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Book::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "books", uid)
        )
    }

    fun observeBookChapters(bookId: String): Flow<List<Chapter>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("books").document(bookId).collection("chapters")
                .whereEqualTo("bookId", bookId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Chapter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.chapterNumber }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "books/$bookId/chapters", uid)
        )
    }

    fun observeBookReviews(bookId: String): Flow<List<BookReview>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("books").document(bookId).collection("reviews")
                .whereEqualTo("bookId", bookId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "books/$bookId/reviews", uid)
        )
    }

    fun observeReadingLists(): Flow<List<ReadingProgress>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("reading_lists")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReadingProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/reading_lists", uid)
        )
    }

    suspend fun publishBookWithFirstChapter(
        author: UserProfile,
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
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val bookId = "book_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "books/$bookId"
        return try {
            require(title.trim().isNotEmpty()) { "Book title is required." }
            require(synopsis.trim().isNotEmpty()) { "Synopsis is required." }
            require(copyrightConfirmed) { "Please confirm original/public-domain copyright permission." }
            val normalizedFileType = if (fileType in listOf("CHAPTERS", "PDF", "EPUB")) fileType else "CHAPTERS"
            val effectiveChapterBody = firstChapterContent.trim().ifBlank {
                previewText.trim().ifBlank {
                    if (normalizedFileType != "CHAPTERS") {
                        "Digital $normalizedFileType edition uploaded (${fileName.ifBlank { title.trim() }}).\n\n$synopsis"
                    } else ""
                }
            }
            require(effectiveChapterBody.isNotEmpty()) { "First chapter or preview text is required." }

            val bookPayload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "Author" }.take(80),
                "authorUsername" to author.username.ifBlank { "author" }.take(40),
                "title" to title.trim().take(160),
                "synopsis" to synopsis.trim().take(2000),
                "category" to category.ifBlank { "Filipino Poetry" }.take(60),
                "coverKey" to coverKey.ifBlank { "moonlight" }.take(60),
                "language" to language.ifBlank { "English" }.take(60),
                "genre" to genre.ifBlank { "Poetry" }.take(60),
                "publicationDate" to publicationDate.take(40),
                "readingCategory" to readingCategory.ifBlank { category }.take(60),
                "fileType" to normalizedFileType,
                "fileName" to fileName.take(160),
                "previewText" to previewText.trim().take(12000),
                "copyrightConfirmed" to copyrightConfirmed,
                "chapterCount" to 1L,
                "averageRating" to 0.0,
                "reviewsCount" to 0L,
                "featured" to false,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            coverData?.takeIf { it.isNotBlank() }?.let { bookPayload["coverData"] = it.take(275000) }
            fileData?.takeIf { it.isNotBlank() }?.let { bookPayload["fileData"] = it.take(575000) }

            db.collection("books").document(bookId).set(bookPayload).await()

            val chapterId = "ch_1_${UUID.randomUUID().toString().replace("-", "").take(8)}"
            db.collection("books").document(bookId).collection("chapters").document(chapterId).set(
                mapOf(
                    "bookId" to bookId,
                    "authorId" to uid,
                    "chapterNumber" to 1L,
                    "title" to firstChapterTitle.ifBlank { if (normalizedFileType == "CHAPTERS") "Chapter I" else "Book Overview" }.take(160),
                    "content" to effectiveChapterBody.take(20000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val newBadges = (author.badges + "Book Author").distinct().take(20)
            db.collection("users").document(uid).update(
                mapOf(
                    "booksCount" to (author.booksCount + 1L),
                    "points" to (author.points + 60L),
                    "badges" to newBadges,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(bookId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addChapterToBook(
        book: Book,
        chapterTitle: String,
        content: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val chapterNumber = book.chapterCount + 1L
        val chapterId = "ch_${chapterNumber}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val path = "books/${book.id}/chapters/$chapterId"
        return try {
            require(book.authorId == uid) { "Only the author can add chapters." }
            require(content.trim().isNotEmpty()) { "Chapter text cannot be empty." }
            db.collection("books").document(book.id).collection("chapters").document(chapterId).set(
                mapOf(
                    "bookId" to book.id,
                    "authorId" to uid,
                    "chapterNumber" to chapterNumber,
                    "title" to chapterTitle.ifBlank { "Chapter $chapterNumber" }.take(160),
                    "content" to content.trim().take(20000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("books").document(book.id).update(
                mapOf(
                    "chapterCount" to chapterNumber,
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

    suspend fun updateBook(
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "books/$bookId"
        return try {
            require(title.trim().isNotEmpty()) { "Book title is required." }
            require(synopsis.trim().isNotEmpty()) { "Synopsis is required." }
            val normalizedVis = if (visibility == "HIDDEN") "HIDDEN" else "PUBLIC"
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().take(160),
                "synopsis" to synopsis.trim().take(2000),
                "category" to category.ifBlank { "Filipino Poetry" }.take(60),
                "coverKey" to coverKey.ifBlank { "moonlight" }.take(60),
                "coverData" to (coverData?.trim()?.take(275000) ?: ""),
                "language" to language.ifBlank { "English" }.take(60),
                "genre" to genre.ifBlank { "Poetry" }.take(60),
                "readingCategory" to readingCategory.ifBlank { category }.take(60),
                "visibility" to normalizedVis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("books").document(bookId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBook(bookId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "books/$bookId"
        return try {
            db.collection("books").document(bookId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitBookReview(
        book: Book,
        reviewer: UserProfile,
        rating: Long,
        comment: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "books/${book.id}/reviews/$uid"
        return try {
            val clampedRating = rating.coerceIn(1L, 5L)
            val bookRef = db.collection("books").document(book.id)
            val revRef = bookRef.collection("reviews").document(uid)
            val cleanComment = comment.trim().take(1000)
            require(cleanComment.isNotEmpty()) { "Please write a short review." }
            db.runTransaction { tx ->
                val bookSnap = tx.get(bookRef)
                val existingRev = tx.get(revRef)
                val currentCount = (bookSnap.getLong("reviewsCount") ?: book.reviewsCount).coerceAtLeast(0L)
                val currentAvg = (bookSnap.getDouble("averageRating") ?: book.averageRating).coerceIn(0.0, 5.0)
                if (existingRev.exists()) {
                    val previousRating = (existingRev.getLong("rating") ?: clampedRating).coerceIn(1L, 5L)
                    val denominator = currentCount.coerceAtLeast(1L)
                    val recomputedAvg = (((currentAvg * currentCount) - previousRating + clampedRating) / denominator)
                        .coerceIn(0.0, 5.0)
                    tx.update(
                        revRef,
                        mapOf(
                            "rating" to clampedRating,
                            "comment" to cleanComment,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        bookRef,
                        mapOf(
                            "reviewsCount" to currentCount,
                            "averageRating" to recomputedAvg,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val newCount = currentCount + 1L
                    val newAvg = (((currentAvg * currentCount) + clampedRating.toDouble()) / newCount)
                        .coerceIn(0.0, 5.0)
                    tx.set(
                        revRef,
                        mapOf(
                            "bookId" to book.id,
                            "userId" to uid,
                            "reviewerName" to reviewer.displayName.ifBlank { "Reader" }.take(80),
                            "rating" to clampedRating,
                            "comment" to cleanComment,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        bookRef,
                        mapOf(
                            "reviewsCount" to newCount,
                            "averageRating" to newAvg,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            if (book.authorId != uid) {
                val notifId = "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                runCatching {
                    val payload = mutableMapOf<String, Any>(
                        "recipientId" to book.authorId,
                        "actorId" to uid,
                        "actorName" to reviewer.displayName.ifBlank { "Reader" }.take(80),
                        "actorUsername" to reviewer.username.take(40),
                        "actorAvatarKey" to reviewer.avatarKey.ifBlank { "quill_navy" }.take(60),
                        "type" to NotificationType.BOOK_REVIEW.name,
                        "message" to "${reviewer.displayName} rated \"${book.title}\" $clampedRating/5.",
                        "targetId" to book.id,
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    reviewer.avatarData?.takeIf { it.isNotBlank() }?.let {
                        payload["actorAvatarData"] = it.take(195000)
                    }
                    db.collection("users").document(book.authorId)
                        .collection("notifications").document(notifId)
                        .set(payload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReadingProgress(
        book: Book,
        listName: String,
        chapterIndex: Long,
        progressPercent: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/reading_lists/${book.id}"
        return try {
            val ref = db.collection("users").document(uid).collection("reading_lists").document(book.id)
            val snap = ref.get().await()
            val safePct = progressPercent.coerceIn(0L, 100L)
            val safeIdx = chapterIndex.coerceAtLeast(0L)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "listName" to listName.take(60),
                        "currentChapterIndex" to safeIdx,
                        "progressPercent" to safePct,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "bookId" to book.id,
                        "bookTitle" to book.title.take(160),
                        "authorName" to book.authorName.take(80),
                        "listName" to listName.take(60),
                        "currentChapterIndex" to safeIdx,
                        "progressPercent" to safePct,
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

    // --- CHALLENGES, NOTIFICATIONS, MESSAGING, CATEGORIES, ADMIN ---

    fun observeChallenges(): Flow<List<Challenge>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("challenges")
                .whereIn("status", listOf("ACTIVE", "CLOSED"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(Challenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "challenges", uid)
        )
    }

    suspend fun createChallenge(
        title: String,
        promptText: String,
        challengeType: String,
        requiredWords: List<String>
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val challengeId = "ch_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "challenges/$challengeId"
        return try {
            require(title.trim().isNotEmpty() && promptText.trim().isNotEmpty()) {
                "Title and prompt are required."
            }
            db.collection("challenges").document(challengeId).set(
                mapOf(
                    "title" to title.trim().take(140),
                    "promptText" to promptText.trim().take(1000),
                    "challengeType" to if (challengeType == "WEEKLY") "WEEKLY" else "DAILY",
                    "requiredWords" to requiredWords.map { it.trim() }.filter { it.isNotEmpty() }.take(10),
                    "status" to "ACTIVE",
                    "entriesCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(challengeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "users/$uid/notifications", uid)
        )
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "readStatus" to true,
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

    suspend fun markAllNotificationsRead(notificationIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (notificationIds.isEmpty()) return Result.success(Unit)
        val path = "users/$uid/notifications"
        return try {
            val colRef = db.collection("users").document(uid).collection("notifications")
            notificationIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.update(
                        colRef.document(id),
                        mapOf(
                            "readStatus" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes a single notification document under users/{uid}/notifications.
     * Never modifies or deletes the original post, comment, or message.
     */
    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (notificationId.isBlank()) return Result.success(Unit)
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes all specified notification documents under users/{uid}/notifications in batches.
     * Original posts, comments, books, and messages remain completely untouched.
     */
    suspend fun clearAllNotifications(notificationIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (notificationIds.isEmpty()) return Result.success(Unit)
        val path = "users/$uid/notifications"
        return try {
            val colRef = db.collection("users").document(uid).collection("notifications")
            notificationIds.distinct().chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.delete(colRef.document(id))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations", uid)
        )
    }

    fun observeMessages(conversationId: String): Flow<List<DirectMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "conversations/$conversationId/messages", uid)
        )
    }

    suspend fun getOrCreateConversation(currentUser: UserProfile, targetUser: UserProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUser.userId.isBlank()) return Result.failure(IllegalArgumentException("Invalid recipient."))
        if (uid == targetUser.userId) return Result.failure(IllegalArgumentException("Cannot message yourself."))
        val sortedIds = listOf(uid, targetUser.userId).sorted()
        val convId = "conv_${sortedIds[0].take(14)}_${sortedIds[1].take(14)}"
        val path = "conversations/$convId"
        return try {
            val ref = db.collection("conversations").document(convId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "participantIds" to sortedIds,
                        "participantNames" to mapOf(
                            uid to currentUser.displayName.ifBlank { "Poet" }.take(80),
                            targetUser.userId to targetUser.displayName.ifBlank { "Writer" }.take(80)
                        ),
                        "lastMessageText" to "",
                        "lastSenderId" to "",
                        "blockedBy" to emptyList<String>(),
                        "unreadBy" to emptyList<String>(),
                        "typingBy" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessage(
        conversation: Conversation,
        sender: UserProfile,
        text: String,
        sharedPost: Post? = null,
        messageType: String = "TEXT",
        mediaData: String? = null,
        audioData: String? = null,
        audioDurationSec: Long = 0L
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "conversations/${conversation.id}/messages/$msgId"
        return try {
            val trimmed = text.trim()
            val normalizedType = when {
                !audioData.isNullOrBlank() -> "VOICE"
                !mediaData.isNullOrBlank() -> "IMAGE"
                messageType in listOf("TEXT", "IMAGE", "VOICE") -> messageType
                else -> "TEXT"
            }
            val messageText = trimmed.ifEmpty {
                when {
                    normalizedType == "VOICE" -> "🎤 Voice note (${audioDurationSec.formatMmSs()})"
                    normalizedType == "IMAGE" -> "📷 Sent a photo"
                    sharedPost != null -> "Shared a literary piece: ${sharedPost.title.ifBlank { sharedPost.postType }}"
                    else -> ""
                }
            }
            require(messageText.isNotEmpty() || !mediaData.isNullOrBlank() || !audioData.isNullOrBlank()) {
                "Message cannot be empty."
            }
            require(conversation.blockedBy.isEmpty()) { "Messaging is disabled while a participant is blocked." }

            val payload = mutableMapOf<String, Any?>(
                "conversationId" to conversation.id,
                "senderId" to uid,
                "senderName" to sender.displayName.ifBlank { "Poet" }.take(80),
                "participantIds" to conversation.participantIds,
                "text" to messageText.take(2000),
                "messageType" to normalizedType,
                "mediaData" to mediaData?.take(255000),
                "audioData" to audioData?.take(255000),
                "audioDurationSec" to if (normalizedType == "VOICE") audioDurationSec.coerceIn(0L, 120L) else 0L,
                "edited" to false,
                "sharedPostId" to sharedPost?.id?.take(128),
                "sharedPostTitle" to sharedPost?.title?.ifBlank { sharedPost.postType }?.take(160),
                "sharedPostExcerpt" to sharedPost?.body?.trim()?.take(240),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("conversations").document(conversation.id)
                .collection("messages").document(msgId)
                .set(payload).await()

            val otherUid = conversation.participantIds.firstOrNull { it != uid }
            val nextUnread = if (otherUid != null) listOf(otherUid) else emptyList()
            val nextTyping = conversation.typingBy - uid

            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessageText" to messageText.take(500),
                    "lastSenderId" to uid,
                    "unreadBy" to nextUnread,
                    "typingBy" to nextTyping,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (!otherUid.isNullOrBlank()) {
                val notifId = "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                runCatching {
                    val payload = mutableMapOf<String, Any>(
                        "recipientId" to otherUid,
                        "actorId" to uid,
                        "actorName" to sender.displayName.ifBlank { "A writer" }.take(80),
                        "actorUsername" to sender.username.take(40),
                        "actorAvatarKey" to sender.avatarKey.ifBlank { "quill_navy" }.take(60),
                        "type" to NotificationType.MESSAGE.name,
                        "message" to "${sender.displayName} sent you a message: \"${messageText.take(80)}\"",
                        "targetId" to conversation.id,
                        "readStatus" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    sender.avatarData?.takeIf { it.isNotBlank() }?.let {
                        payload["actorAvatarData"] = it.take(195000)
                    }
                    db.collection("users").document(otherUid)
                        .collection("notifications").document(notifId)
                        .set(payload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editDirectMessage(
        conversationId: String,
        messageId: String,
        newText: String,
        isLatestMessage: Boolean = false
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            val cleanText = newText.trim().take(2000)
            require(cleanText.isNotEmpty()) { "Edited message cannot be empty." }
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to cleanText,
                        "edited" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (isLatestMessage) {
                runCatching {
                    db.collection("conversations").document(conversationId).update(
                        mapOf(
                            "lastMessageText" to cleanText.take(500),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid !in conversation.unreadBy) return Result.success(Unit)
        val path = "conversations/${conversation.id}"
        return try {
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "unreadBy" to (conversation.unreadBy - uid),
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

    suspend fun setTypingStatus(conversation: Conversation, isTyping: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val alreadyTyping = uid in conversation.typingBy
        if (alreadyTyping == isTyping) return Result.success(Unit)
        val path = "conversations/${conversation.id}"
        return try {
            val nextTyping = if (isTyping) {
                (conversation.typingBy + uid).distinct().take(2)
            } else {
                conversation.typingBy - uid
            }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "typingBy" to nextTyping,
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

    suspend fun deleteDirectMessage(
        conversationId: String,
        messageId: String,
        isLatestMessage: Boolean = false
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .delete().await()
            if (isLatestMessage) {
                runCatching {
                    db.collection("conversations").document(conversationId).update(
                        mapOf(
                            "lastMessageText" to "Message unsent",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBlockInConversation(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/${conversation.id}"
        return try {
            val nextBlocked = if (uid in conversation.blockedBy) {
                conversation.blockedBy - uid
            } else {
                (conversation.blockedBy + uid).distinct().take(2)
            }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "blockedBy" to nextBlocked,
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

    fun observeCategories(): Flow<List<CategoryItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap -> snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "categories", uid)
        )
    }

    fun observeAnnouncements(): Flow<List<AnnouncementItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AnnouncementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "announcements", uid)
        )
    }

    fun observeReports(isAdmin: Boolean): Flow<List<ReportItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.LIST, "reports", uid)
        )
    }

    // --- ADMIN DASHBOARD OPERATIONS (Jayson Angeles AKA JayBenta Digits) ---

    suspend fun adminTogglePostFeatured(post: Post): Result<Unit> = runAdminWrite("posts/${post.id}") {
        db.collection("posts").document(post.id).update(
            mapOf(
                "featured" to !post.featured,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminSetPostVisibility(postId: String, visibility: String): Result<Unit> = runAdminWrite("posts/$postId") {
        db.collection("posts").document(postId).update(
            mapOf(
                "visibility" to visibility,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminToggleBookFeatured(book: Book): Result<Unit> = runAdminWrite("books/${book.id}") {
        db.collection("books").document(book.id).update(
            mapOf(
                "featured" to !book.featured,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminSetBookVisibility(bookId: String, visibility: String): Result<Unit> = runAdminWrite("books/$bookId") {
        val normalized = if (visibility == "HIDDEN") "HIDDEN" else "PUBLIC"
        db.collection("books").document(bookId).update(
            mapOf(
                "visibility" to normalized,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminDeleteBook(bookId: String): Result<Unit> = runAdminWrite("books/$bookId") {
        db.collection("books").document(bookId).delete().await()
    }

    suspend fun adminToggleUserSuspended(user: UserProfile): Result<Unit> = runAdminWrite("users/${user.userId}") {
        db.collection("users").document(user.userId).update(
            mapOf(
                "suspended" to !user.suspended,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: String, adminNote: String = ""): Result<Unit> = runAdminWrite("reports/$reportId") {
        val payload = mutableMapOf<String, Any>(
            "status" to status,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (adminNote.isNotBlank()) {
            payload["adminNote"] = adminNote.trim().take(500)
        }
        db.collection("reports").document(reportId).update(payload).await()
    }

    suspend fun adminCreateCategory(name: String): Result<Unit> {
        val catId = "cat_${name.lowercase().replace(Regex("[^a-z0-9]"), "_").take(32)}"
        return runAdminWrite("categories/$catId") {
            db.collection("categories").document(catId).set(
                mapOf(
                    "name" to name.trim().take(60),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun adminPublishAnnouncement(title: String, body: String): Result<Unit> {
        val annId = "ann_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return runAdminWrite("announcements/$annId") {
            db.collection("announcements").document(annId).set(
                mapOf(
                    "title" to title.trim().take(140),
                    "body" to body.trim().take(1500),
                    "active" to true,
                    "authorName" to FOUNDER_DISPLAY_CREDIT,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun adminToggleAnnouncementActive(announcement: AnnouncementItem): Result<Unit> =
        runAdminWrite("announcements/${announcement.id}") {
            db.collection("announcements").document(announcement.id).update(
                mapOf("active" to !announcement.active)
            ).await()
        }

    suspend fun adminDeleteAnnouncement(announcementId: String): Result<Unit> =
        runAdminWrite("announcements/$announcementId") {
            db.collection("announcements").document(announcementId).delete().await()
        }

    suspend fun adminDeleteReport(reportId: String): Result<Unit> =
        runAdminWrite("reports/$reportId") {
            db.collection("reports").document(reportId).delete().await()
        }

    suspend fun adminCloseChallenge(challengeId: String): Result<Unit> = runAdminWrite("challenges/$challengeId") {
        db.collection("challenges").document(challengeId).update(
            mapOf(
                "status" to "CLOSED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminSetChallengeStatus(challengeId: String, status: String): Result<Unit> = runAdminWrite("challenges/$challengeId") {
        val normalized = if (status == "ACTIVE") "ACTIVE" else "CLOSED"
        db.collection("challenges").document(challengeId).update(
            mapOf(
                "status" to normalized,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminDeleteChallenge(challengeId: String): Result<Unit> = runAdminWrite("challenges/$challengeId") {
        db.collection("challenges").document(challengeId).delete().await()
    }

    suspend fun bootstrapOfficialChallengesIfEmpty(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val existing = db.collection("challenges")
                .whereIn("status", listOf("ACTIVE", "CLOSED"))
                .limit(1)
                .get()
                .await()
            if (existing.isEmpty) {
                val starters = listOf(
                    Triple("Poem of the Day", "Write an original poem capturing a quiet moment between midnight and dawn.", listOf("moonlight", "silence")),
                    Triple("Five-Word Poem Challenge", "Weave all five words into a heartfelt poem of any length.", listOf("tadhana", "ulan", "liwanag", "alaala", "tahanan")),
                    Triple("7-Day Poetry Challenge", "Day 1: Describe home without naming a place or city.", listOf("roots", "warmth")),
                    Triple("One-Line Story Challenge", "Tell an unforgettable heartbreak or triumph in a single poignant sentence.", listOf("echo")),
                    Triple("Love Letter Challenge", "Compose an unsent letter filled with devotion, gratitude, or longing.", listOf("forever", "gentle")),
                    Triple("Spoken Word Challenge", "Perform or write a rhythmic piece meant to be read aloud with emotion.", listOf("voice", "breath"))
                )
                starters.forEachIndexed { idx, (title, prompt, words) ->
                    val cid = "official_challenge_${idx + 1}"
                    db.collection("challenges").document(cid).set(
                        mapOf(
                            "title" to title,
                            "promptText" to prompt,
                            "challengeType" to if (idx % 2 == 0) "DAILY" else "WEEKLY",
                            "requiredWords" to words,
                            "status" to "ACTIVE",
                            "entriesCount" to 0L,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "challenges")
            Result.failure(e)
        }
    }

    // --- DEVELOPER PROFILE (FOUNDER) ---

    fun observeDeveloperProfile(): Flow<DeveloperProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("developer_profile").document("founder")
                .snapshots()
                .map { snap -> snap.toObject(DeveloperProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.GET, "developer_profile/founder", uid)
        )
    }

    fun observeDeveloperPrivateDetails(isAdmin: Boolean): Flow<DeveloperPrivateDetails?> = flow {
        if (!isAdmin) {
            emit(null)
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection("developer_profile").document("founder_private")
                .snapshots()
                .map { snap -> snap.toObject(DeveloperPrivateDetails::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .flowOn(Dispatchers.Default)
                .logAndRethrow(OperationType.GET, "developer_profile/founder_private", uid)
        )
    }

    suspend fun saveDeveloperProfile(
        profile: DeveloperProfile,
        birthdayPrivate: String,
        privateNotes: String
    ): Result<Unit> = runAdminWrite("developer_profile/founder") {
        val publicPayload = mutableMapOf<String, Any>(
            "name" to profile.name.trim().take(80),
            "publicIdentity" to profile.publicIdentity.trim().take(120),
            "role" to profile.role.trim().take(120),
            "brand" to profile.brand.trim().take(80),
            "origin" to profile.origin.trim().take(80),
            "shortBio" to profile.shortBio.trim().take(500),
            "educationHistory" to profile.educationHistory.take(12),
            "personalIntroduction" to profile.personalIntroduction.trim().take(4000),
            "aboutAngelryn" to profile.aboutAngelryn.trim().take(1500),
            "messageFromFounder" to profile.messageFromFounder.trim().take(1000),
            "optionalNotes" to profile.optionalNotes.trim().take(1000),
            "publicBirthdayDisplay" to profile.publicBirthdayDisplay.trim().take(60),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        profile.avatarData?.takeIf { it.isNotBlank() }?.let { publicPayload["avatarData"] = it }
        profile.coverData?.takeIf { it.isNotBlank() }?.let { publicPayload["coverData"] = it }

        db.collection("developer_profile").document("founder").set(publicPayload).await()
        db.collection("developer_profile").document("founder_private").set(
            mapOf(
                "birthday" to birthdayPrivate.trim().take(60),
                "privateNotes" to privateNotes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun runAdminWrite(path: String, block: suspend () -> Unit): Result<Unit> {
        return try {
            requireUserId()
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
