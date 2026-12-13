package com.epubreader.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.transform.RoundedCornersTransformation
import com.epubreader.core.domain.Annotation
import com.epubreader.core.domain.Book
import com.epubreader.core.domain.Bookmark
import com.epubreader.core.domain.ReadingStatus
import com.epubreader.library.viewmodel.BookDetailViewModel
import com.epubreader.ui.component.ReadingProgressRing
import com.epubreader.ui.theme.EpubReaderTheme
import com.epubreader.ui.theme.motion.ReaderMotion
import com.epubreader.ui.theme.motion.ShimmerBookCard
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Em
import androidx.compose.foundation.layout.widthIn

@Composable
fun BookDetailScreen(
    bookId: String,
    onReadClick: (Book) -> Unit,
    onBackClick: () -> Unit
) {
    val viewModel: BookDetailViewModel = viewModel()
    val book by viewModel.book.observeAsState<Book?>(null)
    val annotations by viewModel.annotations.observeAsState(emptyList<Annotation>())
    val bookmarks by viewModel.bookmarks.observeAsState(emptyList<Bookmark>())
    val isLoading by viewModel.isLoading.observeAsState(false)

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAnnotations by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showAnnotationDialog by remember { mutableStateOf(false) }
    var selectedAnnotation: Annotation? by remember { mutableStateOf(null) }

    val bottomSheetState = rememberModalBottomSheetState(ModalBottomSheetValue.Hidden)
    val bottomSheetScope = rememberCoroutineScope()

    LaunchedEffect(bookId) {
        viewModel.loadBook(bookId)
    }

    val scaffoldState = androidx.compose.material3.ScaffoldState()

    SnackbarHost(hostState = snackbarHostState)

    androidx.compose.material3.Scaffold(
        scaffoldState = scaffoldState,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = book?.title ?: "Loading...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            androidx.compose.material.icons.Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showShareSheet = true }) {
                        Icon(
                            androidx.compose.material.icons.Icons.Default.Share,
                            contentDescription = "Share"
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            androidx.compose.material.icons.Icons.Default.Delete,
                            contentDescription = "Delete"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                    titleContentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            book?.let { b ->
                ExtendedFloatingActionButton(
                    onClick = { onReadClick(b) },
                    icon = { Icon(androidx.compose.material.icons.Icons.Default.PlayArrow, contentDescription = "Read") },
                    label = { Text("Read") },
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        floatingActionButtonPosition = androidx.compose.material3.FabPosition.End
    ) { paddingValues ->
        if (book == null) {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            } else {
                BookNotFoundContent(
                    onRetry = { viewModel.loadBook(bookId) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                )
            }
        } else {
            DetailContent(
                book = book,
                annotations = annotations,
                bookmarks = bookmarks,
                onReadClick = onReadClick,
                onAddAnnotation = { chapterIndex, chapterId ->
                    selectedAnnotation = null
                    showAnnotationDialog = true
                },
                onEditAnnotation = { annotation ->
                    selectedAnnotation = annotation
                    showAnnotationDialog = true
                },
                onDeleteAnnotation = { annotationId ->
                    viewModel.deleteAnnotation(annotationId, bookId)
                },
                onAddBookmark = { chapterIndex, chapterId, position, title ->
                    val bookmark = Bookmark(
                        bookId = bookId,
                        chapterId = chapterId,
                        chapterIndex = chapterIndex,
                        positionInChapter = position,
                        title = title
                    )
                    viewModel.addBookmark(bookmark)
                },
                onDeleteBookmark = { bookmarkId ->
                    viewModel.deleteBookmark(bookmarkId, bookId)
                },
                paddingValues = paddingValues
            )
        }
    }

    // Dialogs & Bottom Sheets
    if (showDeleteConfirm) {
        DeleteConfirmDialog(
            bookTitle = book?.title ?: "",
            onConfirm = {
                viewModel.deleteBook(book!!)
                onBackClick()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showShareSheet) {
        ShareBottomSheet(
            book = book!!,
            onDismiss = { showShareSheet = false },
            bottomSheetState = bottomSheetState,
            scope = bottomSheetScope
        )
    }

    if (showAnnotationDialog) {
        AnnotationDialog(
            annotation = selectedAnnotation,
            book = book!!,
            onSave = { newAnnotation ->
                if (selectedAnnotation != null) {
                    // Update existing
                    viewModel.addAnnotation(newAnnotation.copy(id = selectedAnnotation!!.id))
                } else {
                    // Add new
                    viewModel.addAnnotation(newAnnotation)
                }
                showAnnotationDialog = false
            },
            onDelete = selectedAnnotation?.let { ann ->
                { viewModel.deleteAnnotation(ann.id, bookId); showAnnotationDialog = false }
            },
            onDismiss = { showAnnotationDialog = false }
        )
    }
}

@Composable
fun DetailContent(
    book: Book,
    annotations: List<Annotation>,
    bookmarks: List<Bookmark>,
    onReadClick: (Book) -> Unit,
    onAddAnnotation: (Int, String) -> Unit,
    onEditAnnotation: (Annotation) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onAddBookmark: (Int, String, Float, String?) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    paddingValues: androidx.compose.foundation.layout.WindowInsetsPadding
) {
    val scrollState = rememberScrollState()

    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .verticalScroll(scrollState)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Cover Section
            HeroCoverSection(book = book)

            // Title & Author
            TitleAuthorSection(book = book)

            // Metadata Chips
            MetadataChipsSection(book = book)

            // Progress Section
            ProgressSection(book = book)

            // Actions Row
            ActionsSection(
                book = book,
                onReadClick = { onReadClick(book) },
                onAddBookmark = { /* handled by FAB */ },
                onShareClick = { /* handled by top bar */ }
            )

            Divider()

            // Annotations Section
            if (annotations.isNotEmpty()) {
                AnnotationsSection(
                    annotations = annotations,
                    onEdit = onEditAnnotation,
                    onDelete = onDeleteAnnotation
                )
                Divider()
            }

            // Bookmarks Section
            if (bookmarks.isNotEmpty()) {
                BookmarksSection(
                    bookmarks = bookmarks,
                    onDelete = onDeleteBookmark
                )
                Divider()
            }

            // Chapters Preview
            ChaptersPreviewSection(chapters = book.chapters)

            // Description
            book.description?.let { desc ->
                DescriptionSection(description = desc)
                Divider()
            }

            Spacer(modifier = Modifier.padding(vertical = 32.dp))
        }
    }
}

@Composable
fun HeroCoverSection(book: Book) {
    val coverAspectRatio = 2f / 3f
    val coverHeight = 280.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(coverHeight)
    ) {
        // Background with parallax feel
        book.coverImagePath?.let { path ->
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(path)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = { ColorBox(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest) },
                placeholder = { ColorBox(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest) }
            )
        } ?: ColorBox(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest)

        // Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                            androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        )
                    )
                )
        )

        // Favorite badge
        if (book.isFavorite) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                androidx.compose.material3.Card(
                    elevation = 4.dp,
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Favorite,
                        contentDescription = "Favorite",
                        tint = androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ColorBox(color: Color) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.MenuBook,
            contentDescription = null,
            tint = color.copy(alpha = 0.4f),
            modifier = Modifier.size(64.dp)
        )
    }
}

@Composable
fun TitleAuthorSection(book: Book) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.animation.core.LaunchedEffect(key1 = book.title) {
            // Title animation trigger
        }

        Text(
            text = book.title,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2
        )

        Spacer(modifier = Modifier.padding(4.dp))

        Text(
            text = book.author,
            fontSize = 18.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Series info
        book.series?.let { series ->
            Spacer(modifier = Modifier.padding(8.dp))
            BookSeriesInfo(series = series, seriesIndex = book.seriesIndex)
        }
    }
}

@Composable
fun BookSeriesInfo(series: String, seriesIndex: Double?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .background(
                androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer,
                RoundedCornerShape(20.dp)
            )
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.MenuBook,
            contentDescription = null,
            tint = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(start = 8.dp, end = 4.dp)
        )
        Text(
            text = seriesIndex?.let { "Book ${it.toInt()} · $series" } ?: series,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun MetadataChipsSection(book: Book) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Reading status chip
        ReadingStatusChip(status = when {
            book.isUnread -> ReadingStatus.Unread
            book.isReading -> ReadingStatus.Reading
            book.isFinished -> ReadingStatus.Finished
            else -> ReadingStatus.Unread
        })

        // File size
        if (book.fileSize > 0) {
            MetadataChip(
                icon = androidx.compose.material.icons.Icons.Default.Storage,
                text = formatFileSize(book.fileSize)
            )
        }

        // Page count
        if (book.pageCount > 0) {
            MetadataChip(
                icon = androidx.compose.material.icons.Icons.Default.Description,
                text = "${book.pageCount} pages"
            )
        }

        // Language
        MetadataChip(
            icon = androidx.compose.material.icons.Icons.Default.Language,
            text = book.language.uppercase()
        )

        // Tags
        if (book.tags.isNotEmpty()) {
            TagChip(tags = book.tags.take(3))
        }
    }
}

@Composable
fun ReadingStatusChip(status: ReadingStatus) {
    val (color, icon, text) = when (status) {
        ReadingStatus.Unread -> androidx.compose.material3.MaterialTheme.colorScheme.outline to androidx.compose.material.icons.Icons.Default.RadioButtonUnchecked to "Unread"
        ReadingStatus.Reading -> androidx.compose.material3.MaterialTheme.colorScheme.primary to androidx.compose.material.icons.Icons.Default.PlayCircle to "Reading"
        ReadingStatus.Finished -> androidx.compose.material3.MaterialTheme.colorScheme.tertiary to androidx.compose.material.icons.Icons.Default.CheckCircle to "Finished"
    }

    androidx.compose.material3.Chip(
        onClick = { /* toggle status */ },
        modifier = Modifier.fillMaxWidth(0.3f),
        colors = androidx.compose.material3.ChipDefaults.ChipColors(
            containerColor = color.copy(alpha = 0.15f)
        )
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun MetadataChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    androidx.compose.material3.Chip(
        onClick = { /* copy to clipboard */ },
        modifier = Modifier.fillMaxWidth(0.2f),
        colors = androidx.compose.material3.ChipDefaults.ChipColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Icon(icon, contentDescription = null, tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = text, fontSize = 12.sp, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun TagChip(tags: List<String>) {
    androidx.compose.material3.Chip(
        onClick = { /* show all tags */ },
        modifier = Modifier.fillMaxWidth(0.3f),
        colors = androidx.compose.material3.ChipDefaults.ChipColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Icon(
            androidx.compose.material.icons.Icons.Default.Sell,
            contentDescription = null,
            tint = androidx.compose.material3.MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = tags.joinToString(", "),
            fontSize = 12.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onTertiaryContainer,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ProgressSection(book: Book) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Reading Progress", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            Text("${book.progressPercentage}%", style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.padding(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReadingProgressRing(
                progress = book.readingProgress,
                size = 60.dp,
                strokeWidth = 6.dp
            )

            Spacer(modifier = Modifier.padding(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                LinearProgressIndicator(
                    progress = book.readingProgress,
                    modifier = Modifier.fillMaxWidth(),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    trackColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeWidth = 8.dp
                )

                Spacer(modifier = Modifier.padding(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Chapter ${book.currentChapterIndex + 1} of ${book.chapters.size}",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "${book.currentPositionInChapter.toInt()}% through chapter",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun ActionsSection(
    book: Book,
    onReadClick: () -> Unit,
    onAddBookmark: () -> Unit,
    onShareClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExtendedFloatingActionButton(
            onClick = onReadClick,
            icon = { Icon(androidx.compose.material.icons.Icons.Default.PlayArrow, contentDescription = "Read") },
            label = { Text("Read") },
            modifier = Modifier.weight(1f),
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
        )

        androidx.compose.material3.OutlinedButton(
            onClick = { onAddBookmark() },
            modifier = Modifier.weight(1f),
            border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline)
        ) {
            Icon(androidx.compose.material.icons.Icons.Default.BookmarkAdd, contentDescription = "Bookmark", modifier = Modifier.padding(end = 4.dp))
            Text("Bookmark")
        }

        androidx.compose.material3.OutlinedButton(
            onClick = { onShareClick() },
            modifier = Modifier.weight(1f),
            border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline)
        ) {
            Icon(androidx.compose.material.icons.Icons.Default.Share, contentDescription = "Share", modifier = Modifier.padding(end = 4.dp))
            Text("Share")
        }
    }
}

@Composable
fun AnnotationsSection(
    annotations: List<Annotation>,
    onEdit: (Annotation) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Annotations (${annotations.size})", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            androidx.compose.material3.TextButton(onClick = { /* show all */ }) {
                Text("View All")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(annotations.take(5)) { annotation ->
                AnnotationCard(
                    annotation = annotation,
                    onClick = { onEdit(annotation) },
                    onDelete = { onDelete(annotation.id) }
                )
            }
        }
    }
}

@Composable
fun AnnotationCard(
    annotation: Annotation,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 0.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = annotation.color.color.toArgbColor().copy(alpha = 0.12f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Chapter ${annotation.chapterIndex + 1}",
                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    color = annotation.color.color.toArgbColor()
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        androidx.compose.material.icons.Icons.Default.Delete,
                        contentDescription = "Delete annotation",
                        tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = annotation.selectedText,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            annotation.note?.let { note ->
                Text(
                    text = "Note: $note",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Created ${formatRelativeTime(annotation.createdAt)}",
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun BookmarksSection(
    bookmarks: List<Bookmark>,
    onDelete: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Bookmarks (${bookmarks.size})", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            androidx.compose.material3.TextButton(onClick = { /* show all */ }) {
                Text("View All")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(bookmarks.take(5)) { bookmark ->
                BookmarkCard(
                    bookmark = bookmark,
                    onClick = { /* navigate to position */ },
                    onDelete = { onDelete(bookmark.id) }
                )
            }
        }
    }
}

@Composable
fun BookmarkCard(
    bookmark: Bookmark,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        androidx.compose.material.icons.Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = bookmark.title ?: "Chapter ${bookmark.chapterIndex + 1}",
                        style = androidx.compose.material3.MaterialTheme.typography.titleSmall
                    )
                }

                Text(
                    text = "${(bookmark.positionInChapter * 100).toInt()}% through chapter",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    androidx.compose.material.icons.Icons.Default.Delete,
                    contentDescription = "Delete bookmark",
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ChaptersPreviewSection(chapters: List<com.epubreader.core.domain.EpubChapter>) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Chapters (${chapters.size})", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            androidx.compose.material3.TextButton(onClick = { /* show full TOC */ }) {
                Text("View All")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(chapters.take(10)) { chapter ->
                ChapterPreviewRow(chapter = chapter)
            }
        }

        if (chapters.size > 10) {
            Text(
                text = "+ ${chapters.size - 10} more chapters",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(4.dp)
            )
        }
    }
}

@Composable
fun ChapterPreviewRow(chapter: com.epubreader.core.domain.EpubChapter) {
    androidx.compose.material3.ListItem(
        onClick = { /* navigate */ },
        modifier = Modifier.fillMaxWidth(),
        headlineContent = {
            Text(
                text = chapter.title,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("~${chapter.estimatedReadingTimeMinutes} min read", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                    Text("${chapter.wordCount} words", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                }
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Depth: ${chapter.level}", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                    Text("Order: ${chapter.order + 1}", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                }
            }
        },
        trailingContent = {
            Icon(
                androidx.compose.material.icons.Icons.Default.ChevronRight,
                contentDescription = null,
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        colors = androidx.compose.material3.ListItemDefaults.listItemColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer,
            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
fun DescriptionSection(description: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Description", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
        Text(
            text = description,
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
        )
        androidx.compose.material3.TextButton(onClick = { /* expand */ }) {
            Text("Read more")
        }
    }
}

@Composable
fun BookNotFoundContent(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.padding(16.dp))
        Text("Book Not Found", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.padding(8.dp))
        Text("This book could not be loaded.", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.padding(24.dp))
        androidx.compose.material3.FilledButton(onClick = onRetry) {
            Text("Retry")
        }
    }
}

// Dialogs & Bottom Sheets

@Composable
fun DeleteConfirmDialog(
    bookTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { onConfirm(); onDismiss() }
            ) { Text("Delete", color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        title = { Text("Delete \"$bookTitle\"?") },
        text = { Text("This will permanently remove the book, all annotations, and bookmarks. This action cannot be undone.") }
    )
}

@Composable
fun ShareBottomSheet(
    book: Book,
    onDismiss: () -> Unit,
    bottomSheetState: androidx.compose.material3.BottomSheetState,
    scope: kotlinx.coroutines.CoroutineScope
) {
    androidx.compose.material3.ModalBottomSheet(
        sheetState = bottomSheetState,
        sheetContent = {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Share Book", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ShareAction(
                        title = "Share Link",
                        icon = androidx.compose.material.icons.Icons.Default.Share,
                        onClick = { /* share deep link */ }
                    )
                    ShareAction(
                        title = "Export Annotations",
                        icon = androidx.compose.material.icons.Icons.Default.FileDownload,
                        onClick = { /* export annotations JSON */ }
                    )
                    ShareAction(
                        title = "Export Bookmarks",
                        icon = androidx.compose.material.icons.Icons.Default.Bookmark,
                        onClick = { /* export bookmarks JSON */ }
                    )
                }

                androidx.compose.material3.FilledButton(
                    onClick = { onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Done") }
            }
        }
    ) {
        scope.launch { bottomSheetState.show() }
    }
}

@Composable
fun ShareAction(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth(0.3f)
            .height(80.dp)
            .padding(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = androidx.compose.material3.MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.padding(8.dp))
            Text(text = title, textAlign = TextAlign.Center, fontSize = 12.sp)
        }
    }
}

@Composable
fun AnnotationDialog(
    annotation: Annotation?,
    book: Book,
    onSave: (Annotation) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var noteText by remember { mutableStateOf(annotation?.note ?: "") }
    var selectedColor by remember { mutableStateOf(annotation?.color ?: com.epubreader.core.domain.AnnotationColor.Yellow) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(annotation?.let { "Edit Annotation" } ?: "Add Annotation") },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                androidx.compose.material3.TextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )

                Text("Highlight Color", style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.epubreader.core.domain.AnnotationColor.values().forEach { color ->
                        androidx.compose.material3.Chip(
                            onClick = { selectedColor = color },
                            selected = selectedColor == color,
                            onCheckedChange = { selectedColor = color },
                            modifier = Modifier.weight(1f),
                            colors = androidx.compose.material3.ChipDefaults.ChipColors(
                                containerColor = if (selectedColor == color)
                                    color.color.toArgbColor().copy(alpha = 0.3f)
                                else
                                    androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(color.color.toArgbColor())
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.FilledButton(
                onClick = {
                    val newAnnotation = Annotation(
                        id = annotation?.id ?: java.util.UUID.randomUUID().toString(),
                        bookId = book.id,
                        chapterId = annotation?.chapterId ?: book.chapters.firstOrNull()?.id ?: "",
                        chapterIndex = annotation?.chapterIndex ?: book.currentChapterIndex,
                        startOffset = annotation?.startOffset ?: 0,
                        endOffset = annotation?.endOffset ?: 0,
                        selectedText = annotation?.selectedText ?: "",
                        note = noteText.takeIf { it.isNotBlank() },
                        color = selectedColor,
                        createdAt = annotation?.createdAt ?: kotlinx.datetime.LocalDateTime.now(),
                        updatedAt = kotlinx.datetime.LocalDateTime.now()
                    )
                    onSave(newAnnotation)
                }
            ) { Text("Save") }
        },
        dismissButton = {
            annotation?.let {
                androidx.compose.material3.TextButton(onClick = { onDelete(); onDismiss() }) {
                    Text("Delete", color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}

// Utility functions

fun Int.toArgbColor(): Color = Color(this)

fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_000_000_000 -> "%.1f GB".format(bytes / 1_000_000_000.0)
        bytes >= 1_000_000 -> "%.1f MB".format(bytes / 1_000_000.0)
        bytes >= 1_000 -> "%.1f KB".format(bytes / 1_000.0)
        else -> "$bytes B"
    }
}

fun formatRelativeTime(time: kotlinx.datetime.LocalDateTime): String {
    val now = kotlinx.datetime.LocalDateTime.now()
    val diff = kotlinx.datetime.Duration.between(time, now).circle(kotlinx.datetime.Duration.HOURS)
    
    val hours = diff.inWholeHours
    if (hours < 1) return "Just now"
    if (hours < 24) return "$hours hour${if (hours != 1) "s" else ""} ago"
    
    val days = hours / 24
    if (days < 7) return "$days day${if (days != 1) "s" else ""} ago"
    if (days < 30) return "${days / 7} week${if (days / 7 != 1) "s" else ""} ago"
    if (days < 365) return "${days / 30} month${if (days / 30 != 1) "s" else ""} ago"
    return "${days / 365} year${if (days / 365 != 1) "s" else ""} ago"
}

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import android.content.Context
import kotlinx.datetime.Duration
import com.epubreader.core.domain.AnnotationColor