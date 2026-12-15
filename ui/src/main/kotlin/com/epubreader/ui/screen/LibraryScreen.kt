package com.epubreader.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epubreader.core.domain.Book
import com.epubreader.core.domain.LibraryFilter
import com.epubreader.core.domain.SortBy
import com.epubreader.core.domain.SortOrder
import com.epubreader.library.viewmodel.LibraryViewModel
import com.epubreader.ui.component.BookCoverCard
import com.epubreader.ui.component.EmptyState
import com.epubreader.ui.component.FilterBottomSheet
import com.epubreader.ui.component.ShimmerBookCard
import com.epubreader.ui.theme.ColorScheme
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onBookClick: (Book) -> Unit,
    onAddBookClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onQuotesClick: () -> Unit
) {
    val books by viewModel.books.observeAsState(emptyList())
    val filter by viewModel.filter.observeAsState(LibraryFilter())
    val isLoading by viewModel.isLoading.observeAsState(false)
    val error by viewModel.error.observeAsState(null)

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val scrollState = rememberLazyListState()
    var listMode by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    // Pull-to-refresh
    var dragStartY by remember { mutableStateOf(0f) }
    var dragY by remember { mutableStateOf(0f) }
    var pullProgress by animateFloatAsState(0f, label = "pullProgress")

    val canPull = scrollState.firstVisibleItemIndex == 0 &&
        (scrollState.firstVisibleItemScrollOffset ?: 0f) <= 0f

    // Scaffold with pull-to-refresh gesture on scrollable area
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { _, amount ->
                        if (canPull && pullProgress == 0f) {
                            dragStartY = amount.positionChange.primaryVertical
                            dragY = dragStartY
                        }
                    },
                    onDrag = { _, amount ->
                        if (canPull && pullProgress == 0f && amount.positionChange.primaryVertical > dragStartY) {
                            dragY = amount.positionChange.primaryVertical
                        }
                    },
                    onDragEnd = { velocity ->
                        if (pullProgress == 0f && dragY - dragStartY > 64f) {
                            scope.launch {
                                pullProgress = 1f
                                viewModel.loadBooks(filter)
                                pullProgress = 0f
                            }
                        }
                        dragY = 0f
                        dragStartY = 0f
                    }
                )
            }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            AnimatedVisibility(
                visible = pullProgress > 0f,
                enter = slideInVertically(
                    initialOffsetY = { size -> -size.height },
                    animationSpec = tween(180, easing = LinearOutSlowInEasing)
                ),
                exit = slideOutVertically(
                    targetOffsetY = { size -> -size.height },
                    animationSpec = tween(180, easing = LinearOutSlowInEasing)
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(30.dp).padding(top = 12.dp, bottom = 8.dp),
                        trackColor = ColorScheme.primaryContainer
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            TopAppBar(
                title = { Text(text = "Library", fontSize = 20.sp) },
                actions = {
                    IconButton(onClick = onQuotesClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.FormatQuote,
                            contentDescription = "Quotes",
                            tint = ColorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showFilterSheet = true }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = ColorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { listMode = !listMode }) {
                        Icon(
                            imageVector = if (listMode)
                                androidx.compose.material.icons.Icons.Default.ViewList
                            else
                                androidx.compose.material.icons.Icons.Default.ViewComfy,
                            contentDescription = if (listMode) "Grid view" else "List view",
                            tint = ColorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = ColorScheme.onSurface
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onAddBookClick) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Add,
                            contentDescription = "Add Book",
                            tint = ColorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ColorScheme.surface,
                    titleContentColor = ColorScheme.onSurface
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.TextField(
                    value = filter.query,
                    onValueChange = { viewModel.search(it) },
                    label = { Text("Search titles, authors") },
                    leadingIcon = { Icon(androidx.compose.material.icons.Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            androidx.compose.material3.SegmentedButton(
                selectedIndex = SortBy.values().indexOf(filter.sortBy),
                onClick = { index -> viewModel.sortBy(SortBy.values()[index]) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                SortBy.values().forEach { sortBy ->
                    androidx.compose.material3.SegmentedButtonItem(
                        label = { Text(sortBy.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (isLoading && books.isEmpty()) {
                    ShimmerBooks()
                } else if (books.isEmpty()) {
                    EmptyState(
                        icon = androidx.compose.material.icons.Icons.Default.MenuBook,
                        title = "No Books Yet",
                        subtitle = "Tap the + button to add your first EPUB",
                        actionText = "Add Book",
                        onAction = onAddBookClick
                    )
                } else {
                    val columns = if (listMode) GridCells.Fixed(1) else GridCells.Fixed(2)
                    LazyVerticalGrid(
                        columns = columns,
                        verticalArrangement = Arrangement.spacedBy(if (listMode) 12.dp else 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(16.dp),
                        state = scrollState
                    ) {
                        items(books, key = { it.id }) { book ->
                            BookCoverCard(
                                book = book,
                                onClick = { onBookClick(book) },
                                modifier = Modifier.fillMaxWidth().aspectRatio(if (listMode) 16f / 9f else 2f / 3f)
                            )
                        }
                    }
                }

                if (error != null) {
                    ErrorBanner(
                        message = error.toString(),
                        onDismiss = { /* handled externally via state hoisting? no-op */ },
                        onRetry = { viewModel.loadBooks(filter) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    )
                }
            }
        }

        SnackbarHost(hostState = snackbarHostState)

        FilterBottomSheet(
            filter = filter,
            show = showFilterSheet,
            onFilterChange = { viewModel.setFilter(it); showFilterSheet = false },
            onDismiss = { showFilterSheet = false }
        )

        androidx.compose.material3.FloatingActionButton(
            onClick = onAddBookClick,
            containerColor = ColorScheme.primary,
            contentColor = ColorScheme.onPrimary
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.Add,
                contentDescription = "Add Book"
            )
        }
    }
}

@Composable
private fun ShimmerBooks() {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(40.dp))
        repeat(4) {
            ShimmerBookCard(modifier = androidx.compose.ui.Modifier.width(160.dp).padding(8.dp))
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ColorScheme.errorContainer),
        contentAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = ColorScheme.onErrorContainer
            )
            Text(
                text = message,
                fontSize = 13.sp,
                color = ColorScheme.onErrorContainer,
                maxLines = 2
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}
