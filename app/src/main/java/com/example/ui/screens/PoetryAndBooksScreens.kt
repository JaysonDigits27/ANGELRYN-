package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BOOK_COVER_KEYS
import com.example.data.Book
import com.example.data.BookReview
import com.example.data.Bookmark
import com.example.data.Chapter
import com.example.data.Post
import com.example.data.PostType
import com.example.data.ReactionType
import com.example.data.ReadingProgress
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.ui.components.EditPostDialog
import com.example.ui.components.PostCard
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoetryLibraryScreen(
    currentUserId: String,
    categories: List<String>,
    postsState: UiState<List<Post>>,
    likedPosts: Map<String, String>,
    bookmarks: List<Bookmark>,
    followingIds: Set<String>,
    blockedUserIds: List<String> = emptyList(),
    onlineWriterIds: Set<String> = emptySet(),
    writersById: Map<String, UserProfile> = emptyMap(),
    feedRefreshSeed: Int = 0,
    isRefreshing: Boolean = false,
    onRefreshFeed: () -> Unit = {},
    onComposePoem: () -> Unit,
    onCopyFeedback: () -> Unit = {},
    onAuthorClick: (String) -> Unit,
    onReact: (Post, ReactionType) -> Unit,
    onCommentClick: (Post) -> Unit,
    onBookmarkClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onReportClick: (Post) -> Unit,
    onEditPost: ((Post, String, String, String, List<String>) -> Unit)? = null,
    onChangeVisibility: ((Post, String) -> Unit)? = null,
    onDeletePost: ((Post) -> Unit)? = null,
    onBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit = { _, _ -> }
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var readerPost by remember { mutableStateOf<Post?>(null) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    val rawSuccessPosts = (postsState as? UiState.Success)?.data
    val poems = remember(rawSuccessPosts, blockedUserIds, selectedCategory, search, feedRefreshSeed) {
        val base = rawSuccessPosts.orEmpty().filter { post ->
            if (post.authorId in blockedUserIds) return@filter false
            val isPoemType = post.postType in listOf(
                PostType.POEM.name,
                PostType.CHALLENGE_ENTRY.name,
                PostType.QUOTE.name,
                PostType.SHORT_STORY.name
            )
            val catMatch = selectedCategory == "All" || post.category.equals(selectedCategory, ignoreCase = true)
            val q = search.trim().lowercase()
            val queryMatch = q.isEmpty() ||
                post.title.lowercase().contains(q) ||
                post.body.lowercase().contains(q) ||
                post.authorName.lowercase().contains(q) ||
                post.category.lowercase().contains(q)
            isPoemType && catMatch && queryMatch
        }
        rotateAndShufflePosts(base, feedRefreshSeed)
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefreshFeed,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Poetry Library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Love, Heartbreak, Filipino & English Verse",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onRefreshFeed() }
                        ) {
                            Box(modifier = Modifier.padding(9.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh poetry feed", modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onComposePoem() }
                                .testTag("poetry_write_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Create, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Write", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search poems") },
                    placeholder = { Text("Search by title, author, category, or keyword...") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poetry_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == "All",
                        onClick = { selectedCategory = "All" },
                        label = { Text("All", style = MaterialTheme.typography.labelMedium) }
                    )
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            when (postsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(postsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (poems.isEmpty()) {
                        item {
                            EmptyLiteraryState(
                                title = "No poems in $selectedCategory yet",
                                subtitle = "Write the opening piece for this collection and earn your poet badge!",
                                actionLabel = "Write a Poem",
                                onAction = onComposePoem
                            )
                        }
                    } else {
                        items(poems, key = { "lib_${it.id}" }) { poem ->
                            val authorProfile = writersById[poem.authorId]
                            val authorBadge = authorProfile?.badgeTier() ?: VerifiedBadgeTier.NONE
                            PostCard(
                                post = poem,
                                currentUserId = currentUserId,
                            userReaction = likedPosts[poem.id],
                            isBookmarked = bookmarks.any { it.postId == poem.id },
                            isFollowingAuthor = poem.authorId in followingIds,
                            isAuthorOnline = poem.authorId in onlineWriterIds,
                            authorAvatarData = authorProfile?.avatarData,
                            authorBadgeTier = authorBadge,
                            onBadgeClick = { tier -> onBadgeClick(tier, authorProfile) },
                            onAuthorClick = onAuthorClick,
                            onCopyText = onCopyFeedback,
                            onReact = { r -> onReact(poem, r) },
                            onCommentClick = { onCommentClick(poem) },
                            onBookmarkClick = { onBookmarkClick(poem) },
                            onShareClick = { onShareClick(poem) },
                            onReportClick = { onReportClick(poem) },
                            onEditClick = if (poem.authorId == currentUserId && onEditPost != null) ({ editingPost = poem }) else null,
                            onChangeVisibility = if (poem.authorId == currentUserId && onChangeVisibility != null) ({ vis -> onChangeVisibility(poem, vis) }) else null,
                            onDeleteClick = if (poem.authorId == currentUserId && onDeletePost != null) ({ onDeletePost(poem) }) else null,
                            onReadFullClick = { readerPost = poem }
                        )
                    }
                }
            }
        }
    }
    }

    readerPost?.let { post ->
        PoemReaderDialog(post = post, onDismiss = { readerPost = null })
    }

    editingPost?.let { post ->
        EditPostDialog(
            post = post,
            categories = categories,
            onDismiss = { editingPost = null },
            onSave = { title, body, cat, tags ->
                onEditPost?.invoke(post, title, body, cat, tags)
                editingPost = null
            }
        )
    }
}

@Composable
fun BookshelfScreen(
    currentUserId: String,
    categories: List<String>,
    booksState: UiState<List<Book>>,
    readingLists: List<ReadingProgress>,
    selectedBook: Book?,
    chapters: List<Chapter>,
    reviews: List<BookReview>,
    blockedUserIds: List<String> = emptyList(),
    onSelectBook: (Book?) -> Unit,
    onPublishBook: (title: String, synopsis: String, category: String, coverKey: String, ch1Title: String, ch1Body: String) -> Unit,
    onAddChapter: (Book, String, String) -> Unit,
    onSubmitReview: (Book, Long, String) -> Unit,
    onSaveProgress: (Book, String, Long, Long) -> Unit,
    onAuthorClick: (String) -> Unit
) {
    var showPublishDialog by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    if (selectedBook != null) {
        BookReaderScreen(
            book = selectedBook,
            currentUserId = currentUserId,
            chapters = chapters,
            reviews = reviews,
            savedProgress = readingLists.firstOrNull { it.bookId == selectedBook.id },
            onBack = { onSelectBook(null) },
            onAddChapter = { title, content -> onAddChapter(selectedBook, title, content) },
            onSubmitReview = { rating, comment -> onSubmitReview(selectedBook, rating, comment) },
            onSaveProgress = { listName, idx, pct -> onSaveProgress(selectedBook, listName, idx, pct) },
            onAuthorClick = onAuthorClick
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Digital Bookshelf", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Serialized poetry collections & original anthologies",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showPublishDialog = true },
                    modifier = Modifier.testTag("publish_book_button")
                ) {
                    Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Publish Book")
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search books or authors...") },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (readingLists.isNotEmpty()) {
            item {
                Text("My Reading Lists & Progress", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(readingLists, key = { it.bookId }) { progress ->
                        Card(
                            modifier = Modifier.width(220.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(progress.listName, style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                                Text(progress.bookTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("by ${progress.authorName}", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress.progressPercent / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("${progress.progressPercent}% read", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        when (booksState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                Text(booksState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                val filtered = booksState.data.filter { b ->
                    if (b.authorId in blockedUserIds) return@filter false
                    val q = search.trim().lowercase()
                    q.isEmpty() || b.title.lowercase().contains(q) || b.authorName.lowercase().contains(q) || b.category.lowercase().contains(q)
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "Digital Bookshelf Ready",
                            subtitle = "Publish your first serialized poetry collection or literary anthology for readers worldwide.",
                            actionLabel = "Publish Poetry Book",
                            onAction = { showPublishDialog = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { book ->
                        val coverRes = when (book.coverKey) {
                            "tahanan" -> R.drawable.img_book_cover_tahanan
                            "botanical" -> R.drawable.img_quote_canvas_botanical
                            "hero" -> R.drawable.img_hero_literary_banner
                            else -> R.drawable.img_book_cover_moonlight
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBook(book) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(modifier = Modifier.padding(12.dp)) {
                                AsyncImage(
                                    model = coverRes,
                                    contentDescription = book.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(92.dp)
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(book.category, style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                                        if (book.featured) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(Icons.Default.Star, "Featured Book", tint = LiteraryGold, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(book.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("by ${book.authorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(6.dp))
                                    Text(book.synopsis, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "★ ${"%.1f".format(book.averageRating)} (${book.reviewsCount}) • ${book.chapterCount} Chapters",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LiteraryGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPublishDialog) {
        PublishBookDialog(
            categories = categories,
            onDismiss = { showPublishDialog = false },
            onPublish = { title, synopsis, cat, cover, ch1Title, ch1Body ->
                onPublishBook(title, synopsis, cat, cover, ch1Title, ch1Body)
                showPublishDialog = false
            }
        )
    }
}

@Composable
fun BookReaderScreen(
    book: Book,
    currentUserId: String,
    chapters: List<Chapter>,
    reviews: List<BookReview>,
    savedProgress: ReadingProgress?,
    onBack: () -> Unit,
    onAddChapter: (String, String) -> Unit,
    onSubmitReview: (Long, String) -> Unit,
    onSaveProgress: (String, Long, Long) -> Unit,
    onAuthorClick: (String) -> Unit
) {
    var activeChapterIdx by remember(savedProgress?.currentChapterIndex) {
        mutableIntStateOf((savedProgress?.currentChapterIndex ?: 0L).toInt())
    }
    var showAddChapter by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var selectedListName by remember { mutableStateOf(savedProgress?.listName ?: "Favorites") }

    val safeIndex = activeChapterIdx.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
    val currentChapter = chapters.getOrNull(safeIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Bookshelf")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(book.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "by ${book.authorName} • ${book.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.clickable { onAuthorClick(book.authorId) }
                    )
                }
                IconButton(onClick = {
                    val pct = if (chapters.isEmpty()) 100L else (((safeIndex + 1).toFloat() / chapters.size) * 100).toLong()
                    onSaveProgress(selectedListName, safeIndex.toLong(), pct)
                }) {
                    Icon(Icons.Default.Bookmark, contentDescription = "Save to reading list")
                }
            }
        }

        // Copyright Protection Notice
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Copyright Protected • Unauthorized copying or redistribution of this book is prohibited on ANGELRYN.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Favorites", "Currently Reading", " Filipino Classics", "Completed").forEach { list ->
                    FilterChip(
                        selected = selectedListName == list.trim(),
                        onClick = {
                            selectedListName = list.trim()
                            val pct = if (chapters.isEmpty()) 100L else (((safeIndex + 1).toFloat() / chapters.size) * 100).toLong()
                            onSaveProgress(selectedListName, safeIndex.toLong(), pct)
                        },
                        label = { Text(list.trim()) }
                    )
                }
            }
        }

        if (chapters.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chapters.forEachIndexed { idx, ch ->
                        FilterChip(
                            selected = idx == safeIndex,
                            onClick = {
                                activeChapterIdx = idx
                                val pct = (((idx + 1).toFloat() / chapters.size) * 100).toLong()
                                onSaveProgress(selectedListName, idx.toLong(), pct)
                            },
                            label = { Text("Ch ${ch.chapterNumber}: ${ch.title}") }
                        )
                    }
                }
            }
        }

        if (currentChapter != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Chapter ${currentChapter.chapterNumber}",
                            style = MaterialTheme.typography.labelLarge,
                            color = LavenderAccent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(currentChapter.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = currentChapter.content,
                            fontFamily = LoraSerifFamily,
                            fontSize = 16.5.sp,
                            lineHeight = 28.sp
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (book.authorId == currentUserId) {
                    Button(
                        onClick = { showAddChapter = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Add Chapter")
                    }
                }
                OutlinedButton(
                    onClick = { showReviewDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Rate & Review")
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Text("Reader Reviews (${reviews.size})", style = MaterialTheme.typography.titleLarge)
        }

        items(reviews, key = { it.userId }) { rev ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(rev.reviewerName, style = MaterialTheme.typography.titleSmall)
                        Text("★ ${rev.rating}/5", color = LiteraryGold, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    if (showAddChapter) {
        var chTitle by remember { mutableStateOf("") }
        var chBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddChapter = false },
            title = { Text("Publish Next Chapter") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = chTitle, onValueChange = { chTitle = it }, label = { Text("Chapter Title") })
                    OutlinedTextField(
                        value = chBody,
                        onValueChange = { chBody = it },
                        label = { Text("Chapter Content") },
                        modifier = Modifier.heightIn(min = 120.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddChapter(chTitle, chBody)
                        showAddChapter = false
                    },
                    enabled = chBody.isNotBlank()
                ) { Text("Publish Chapter") }
            },
            dismissButton = { TextButton(onClick = { showAddChapter = false }) { Text("Cancel") } }
        )
    }

    if (showReviewDialog) {
        var rating by remember { mutableLongStateOf(5L) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Review \"${book.title}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1L..5L).forEach { star ->
                            FilterChip(
                                selected = rating == star,
                                onClick = { rating = star },
                                label = { Text("★ $star") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Your thoughts") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReview(rating, comment)
                        showReviewDialog = false
                    },
                    enabled = comment.isNotBlank()
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PublishBookDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onPublish: (String, String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: "Filipino Poetry") }
    var coverKey by remember { mutableStateOf(BOOK_COVER_KEYS.first().first) }
    var ch1Title by remember { mutableStateOf("Prologue / Chapter I") }
    var ch1Body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Poetry Book") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book Title") }, singleLine = true)
                OutlinedTextField(value = synopsis, onValueChange = { synopsis = it }, label = { Text("Synopsis") })
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Text("Cover Art", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BOOK_COVER_KEYS.forEach { (key, label) ->
                        FilterChip(selected = coverKey == key, onClick = { coverKey = key }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = ch1Title, onValueChange = { ch1Title = it }, label = { Text("First Chapter Title") }, singleLine = true)
                OutlinedTextField(
                    value = ch1Body,
                    onValueChange = { ch1Body = it },
                    label = { Text("First Chapter Text") },
                    modifier = Modifier.heightIn(min = 100.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(title, synopsis, category, coverKey, ch1Title, ch1Body) },
                enabled = title.isNotBlank() && synopsis.isNotBlank() && ch1Body.isNotBlank()
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
