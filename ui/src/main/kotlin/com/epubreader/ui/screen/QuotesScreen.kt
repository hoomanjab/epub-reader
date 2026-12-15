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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tag
import com.epubreader.core.domain.Quote
import com.epubreader.core.domain.QuoteColor
import com.epubreader.core.domain.QuoteTheme
import com.epubreader.reader.usecase.DeleteQuoteWhileReadingUseCase
import com.epubreader.reader.usecase.GetAllQuotesUseCase
import com.epubreader.reader.usecase.GetQuoteByIdUseCase
import com.epubreader.reader.usecase.ToggleQuoteFavoriteUseCase
import com.epubreader.reader.usecase.UpdateQuoteWhileReadingUseCase
import com.epubreader.reader.viewmodel.ReaderViewModel
import com.epubreader.ui.component.BookCoverCard
import com.epubreader.ui.theme.EpubReaderTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@Composable
fun QuotesScreen(
    onBackClick: () -> Unit,
    onNavigateToBook: (String) -> Unit,
    onNavigateToQuote: (Quote) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuotesViewModel = hiltViewModel()
) {
    val quotes by viewModel.quotes.observeAsState(emptyList())
    val groupedQuotes by viewModel.groupedQuotes.observeAsState(emptyMap())
    val isLoading by viewModel.isLoading.observeAsState(false)
    val searchQuery by viewModel.searchQuery.observeAsState("")
    val selectedTag by viewModel.selectedTag.observeAsState<String?>(null)
    val showFavoritesOnly by viewModel.showFavoritesOnly.observeAsState(false)
    val allTags by viewModel.allTags.observeAsState(emptyList())
    val error by viewModel.error.observeAsState<String?>(null)

    // Set navigation callbacks
    androidx.compose.runtime.DisposableEffect(Unit) {
        viewModel.onNavigateToBook = onNavigateToBook
        viewModel.onNavigateToQuote = onNavigateToQuote
        onDispose {
            viewModel.onNavigateToBook = null
            viewModel.onNavigateToQuote = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                title = {
                    Text(
                        text = "Quotes",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = EpubReaderTheme.ColorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = EpubReaderTheme.ColorScheme.onSurface
                        )
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier.padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { viewModel.toggleSearch() }) {
                            Icon(
                                imageVector = if (viewModel.isSearchExpanded.value) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = if (viewModel.isSearchExpanded.value) "Close search" else "Search",
                                tint = EpubReaderTheme.ColorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.toggleFilter() }) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter",
                                tint = if (showFavoritesOnly || selectedTag != null) EpubReaderTheme.ColorScheme.primary else EpubReaderTheme.ColorScheme.onSurface
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EpubReaderTheme.ColorScheme.surfaceContainerLow
                )
            )

            // Search bar
            androidx.compose.animation.AnimatedVisibility(
                visible = viewModel.isSearchExpanded.value,
                enter = androidx.compose.animation.expandVertically(
                    animationSpec = androidx.compose.animation.core.tween(200),
                    expandFrom = 0
                ),
                exit = androidx.compose.animation.shrinkVertically(
                    animationSpec = androidx.compose.animation.core.tween(200)
                )
            ) {
                androidx.compose.material3.TextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    placeholder = { Text("Search quotes...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    colors = androidx.compose.material3.TextFieldDefaults.textFieldColors(
                        containerColor = EpubReaderTheme.ColorScheme.surfaceContainerHighest
                    )
                )
            }

            // Filter chips
            androidx.compose.animation.AnimatedVisibility(
                visible = viewModel.isFilterExpanded.value,
                enter = androidx.compose.animation.expandVertically(
                    animationSpec = androidx.compose.animation.core.tween(200),
                    expandFrom = 0
                ),
                exit = androidx.compose.animation.shrinkVertically(
                    animationSpec = androidx.compose.animation.core.tween(200)
                )
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.FilterChip(
                            selected = showFavoritesOnly,
                            onClick = { viewModel.setShowFavoritesOnly(!showFavoritesOnly) },
                            label = { Text("Favorites only") },
                            leadingIcon = { 
                                Icon(
                                    imageVector = if (showFavoritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (showFavoritesOnly) EpubReaderTheme.ColorScheme.error else EpubReaderTheme.ColorScheme.onSurfaceVariant
                                )
                            },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EpubReaderTheme.ColorScheme.errorContainer,
                                containerColor = EpubReaderTheme.ColorScheme.surfaceContainerHighest
                            )
                        )
                        allTags.forEach { tag ->
                            androidx.compose.material3.FilterChip(
                                selected = selectedTag == tag,
                                onClick = { viewModel.setSelectedTag(if (selectedTag == tag) null else tag) },
                                label = { Text(tag) },
                                leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null, size = 16.dp) },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EpubReaderTheme.ColorScheme.primaryContainer,
                                    containerColor = EpubReaderTheme.ColorScheme.surfaceContainerHighest
                                )
                            )
                        }
                    }
                }
            }

            Divider()

            // Content
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = EpubReaderTheme.ColorScheme.primary
                    )
                }
            } else if (groupedQuotes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "No quotes",
                            tint = EpubReaderTheme.ColorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isNotBlank() || selectedTag != null || showFavoritesOnly) 
                                "No quotes match your filters" 
                            else 
                                "No quotes yet",
                            fontSize = 18.sp,
                            color = EpubReaderTheme.ColorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Select text while reading to create your first quote",
                            fontSize = 14.sp,
                            color = EpubReaderTheme.ColorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    groupedQuotes.forEach { (bookId, bookQuotes) ->
                        val firstQuote = bookQuotes.firstOrNull()
                        val book = firstQuote?.let { viewModel.getBookById(bookId) }
                        
                        if (book != null) {
                            // Book header
                            item(bookId) {
                                BookHeader(
                                    book = book,
                                    quoteCount = bookQuotes.size,
                                    onClick = { viewModel.navigateToBook(bookId) }
                                )
                            }
                            
                            // Quotes for this book
                            itemsIndexed(bookQuotes) { index, quote ->
                                item("${bookId}_$index") {
                                    val context = LocalContext.current
                                    QuoteCard(
                                        quote = quote,
                                        book = book,
                                        onClick = { viewModel.navigateToQuote(quote) },
                                        onFavoriteClick = { viewModel.toggleFavorite(quote) },
                                        onShareClick = { viewModel.shareQuote(context, quote, book) },
                                        onEditClick = { viewModel.editQuote(quote) },
                                        onDeleteClick = { viewModel.deleteQuote(quote) }
                                    )
                                }
                            }
                            
                            // Divider between books
                            if (bookId != groupedQuotes.keys.last()) {
                                item("${bookId}_divider") {
                                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                                }
                            }
                        }
                    }
                }
            }

            error?.let { errorMsg ->
                androidx.compose.material3.Snackbar(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    action = { Text("Dismiss", onClick = { viewModel.clearError() }) }
                ) {
                    Text(text = errorMsg, color = EpubReaderTheme.ColorScheme.onErrorContainer)
                }
            }
        }
    }
}

@Composable
fun BookHeader(
    book: com.epubreader.core.domain.Book,
    quoteCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(0.dp),
        colors = CardDefaults.cardColors(
            containerColor = EpubReaderTheme.ColorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Book cover
            if (book.coverImagePath != null) {
                androidx.compose.ui.layout.Image(
                    painter = androidx.compose.foundation.ImageBitmap.imageResource(
                        android.content.res.Resources.getSystem(),
                        android.R.drawable.ic_menu_gallery
                    ),
                    contentDescription = "Cover for ${book.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp, 72.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp, 72.dp)
                        .background(EpubReaderTheme.ColorScheme.primaryContainer, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = "Book cover placeholder",
                        tint = EpubReaderTheme.ColorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Book info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = book.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = EpubReaderTheme.ColorScheme.onSurface,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                )
                Text(
                    text = book.author,
                    fontSize = 14.sp,
                    color = EpubReaderTheme.ColorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                )
            }

            // Quote count
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$quoteCount quote${if (quoteCount != 1) "s" else ""}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = EpubReaderTheme.ColorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "View quotes",
                    tint = EpubReaderTheme.ColorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun QuoteCard(
    quote: Quote,
    book: com.epubreader.core.domain.Book,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = QuoteTheme.getByName(quote.themeName)
    val color = quote.color

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = Color(theme.backgroundColor)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            // Quote content
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                // Quote text with highlight color
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 48.dp),
                    contentAlignment = Alignment.Start
                ) {
                    Text(
                        text = "“${quote.selectedText}”",
                        fontSize = 15.sp,
                        color = Color(theme.textColor),
                        fontWeight = FontWeight.Normal,
                        lineHeight = 22.sp,
                        maxLines = 4,
                        overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                    )
                }

                // Chapter and note
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, end = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Chapter ${quote.chapterIndex + 1}: ${quote.chapterTitle}",
                            fontSize = 11.sp,
                            color = Color(theme.accentColor),
                            fontWeight = FontWeight.Medium
                        )
                        if (quote.isFavorite) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Favorite",
                                tint = Color(theme.accentColor),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    quote.note?.let { note ->
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Note: $note",
                            fontSize = 12.sp,
                            color = Color(theme.textColor).copy(alpha = 0.8f),
                            fontStyle = androidx.compose.ui.text.style.FontStyle.Italic,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                        )
                    }

                    // Tags
                    if (quote.tags.isNotEmpty()) {
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                        androidx.compose.foundation.lazy.LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(quote.tags.take(5)) { tag ->
                                androidx.compose.material3.Chip(
                                    onClick = { /* Filter by tag */ },
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    colors = androidx.compose.material3.ChipDefaults.chipColors(
                                        containerColor = Color(theme.accentColor).copy(alpha = 0.2f)
                                    )
                                ) {
                                    Text(
                                        text = "#$tag",
                                        fontSize = 10.sp,
                                        color = Color(theme.accentColor)
                                    )
                                }
                            }
                            if (quote.tags.size > 5) {
                                Text(
                                    text = "+${quote.tags.size - 5} more",
                                    fontSize = 10.sp,
                                    color = Color(theme.textColor).copy(alpha = 0.6f),
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Action buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.End
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onFavoriteClick) {
                        Icon(
                            imageVector = if (quote.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (quote.isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (quote.isFavorite) Color(theme.accentColor) else Color(theme.textColor).copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onShareClick) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share quote",
                            tint = Color(theme.textColor).copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit quote",
                            tint = Color(theme.textColor).copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete quote",
                            tint = Color(theme.textColor).copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@HiltViewModel
class QuotesViewModel @Inject constructor(
    private val getAllQuotesUseCase: GetAllQuotesUseCase,
    private val getQuoteByIdUseCase: GetQuoteByIdUseCase,
    private val toggleQuoteFavoriteUseCase: ToggleQuoteFavoriteUseCase,
    private val updateQuoteWhileReadingUseCase: UpdateQuoteWhileReadingUseCase,
    private val deleteQuoteWhileReadingUseCase: DeleteQuoteWhileReadingUseCase,
    private val bookRepository: BookRepository
) : androidx.lifecycle.ViewModel() {

    private val _quotes = androidx.lifecycle.MutableStateFlow<List<Quote>>(emptyList())
    val quotes = _quotes.asStateFlow()

    private val _groupedQuotes = androidx.lifecycle.MutableStateFlow<Map<String, List<Quote>>>(emptyMap())
    val groupedQuotes = _groupedQuotes.asStateFlow()

    private val _editingQuote = androidx.lifecycle.MutableStateFlow<Quote?>(null)
    val editingQuote = _editingQuote.asStateFlow()

    private val _isLoading = androidx.lifecycle.MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isLoadingMore = androidx.lifecycle.MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    private val _searchQuery = androidx.lifecycle.MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedTag = androidx.lifecycle.MutableStateFlow<String?>(null)
    val selectedTag = _selectedTag.asStateFlow()

    private val _showFavoritesOnly = androidx.lifecycle.MutableStateFlow(false)
    val showFavoritesOnly = _showFavoritesOnly.asStateFlow()

    private val _allTags = androidx.lifecycle.MutableStateFlow<List<String>>(emptyList())
    val allTags = _allTags.asStateFlow()

    private val _error = androidx.lifecycle.MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    val isSearchExpanded = androidx.lifecycle.MutableStateFlow(false)
    val isFilterExpanded = androidx.lifecycle.MutableStateFlow(false)

    // Navigation callbacks - set by the screen
    var onNavigateToBook: ((String) -> Unit)? = null
    var onNavigateToQuote: ((Quote) -> Unit)? = null

    // Pagination state
    private var quoteCurrentPage = 0
    private val quotePageSize = 100
    private var quoteHasMore = true
    val hasMoreQuotes: Boolean get() = quoteHasMore

    init {
        loadQuotes()
    }

    fun loadQuotes() {
        quoteCurrentPage = 0
        quoteHasMore = true
        _quotes.value = emptyList()
        _isLoading.value = true
        viewModelScope.launch {
            val result = getAllQuotesUseCase()
            result.fold(
                onSuccess = { quotes ->
                    quoteHasMore = quotes.size >= quotePageSize
                    quoteCurrentPage = 1
                    _quotes.value = quotes
                    updateGroupedQuotes(quotes)
                    extractAllTags(quotes)
                },
                onFailure = { _error.value = it.message }
            )
            _isLoading.value = false
        }
    }

    fun loadMoreQuotes() {
        if (_isLoadingMore.value || !quoteHasMore) return

        _isLoadingMore.value = true
        viewModelScope.launch {
            val result = getAllQuotesUseCase.getPage(quotePageSize, quoteCurrentPage * quotePageSize)
            result.fold(
                onSuccess = { moreQuotes ->
                    if (moreQuotes.isEmpty()) {
                        quoteHasMore = false
                    } else {
                        _quotes.value = _quotes.value + moreQuotes
                        quoteCurrentPage++
                        quoteHasMore = moreQuotes.size >= quotePageSize
                        updateGroupedQuotes(_quotes.value)
                        extractAllTags(_quotes.value)
                    }
                },
                onFailure = { _error.value = it.message }
            )
            _isLoadingMore.value = false
        }
    }

    private fun updateGroupedQuotes(quotes: List<Quote>) {
        val filtered = quotes.filter { quote ->
            val matchesSearch = _searchQuery.value.isBlank() ||
                quote.selectedText.contains(_searchQuery.value, ignoreCase = true) ||
                quote.note?.contains(_searchQuery.value, ignoreCase = true) == true ||
                quote.tags.any { it.contains(_searchQuery.value, ignoreCase = true) }

            val matchesTag = _selectedTag.value == null || quote.tags.contains(_selectedTag.value!!)
            val matchesFavorite = !_showFavoritesOnly.value || quote.isFavorite

            matchesSearch && matchesTag && matchesFavorite
        }

        val grouped = filtered.groupBy { it.bookId }
            .mapValues { (_, quotes) -> quotes.sortedByDescending { it.createdAt } }
        
        _groupedQuotes.value = grouped
    }

    private fun extractAllTags(quotes: List<Quote>) {
        val tags = quotes.flatMap { it.tags }.distinct().sorted()
        _allTags.value = tags
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        loadQuotes()
    }

    fun setSelectedTag(tag: String?) {
        _selectedTag.value = tag
        loadQuotes()
    }

    fun setShowFavoritesOnly(show: Boolean) {
        _showFavoritesOnly.value = show
        loadQuotes()
    }

    fun toggleSearch() {
        isSearchExpanded.value = !isSearchExpanded.value
        if (!isSearchExpanded.value) {
            _searchQuery.value = ""
        }
    }

    fun toggleFilter() {
        isFilterExpanded.value = !isFilterExpanded.value
    }

    fun toggleFavorite(quote: Quote) {
        viewModelScope.launch {
            val result = toggleQuoteFavoriteUseCase(quote)
            result.fold(
                onSuccess = { loadQuotes() },
                onFailure = { _error.value = it.message }
            )
        }
    }

    fun shareQuote(context: android.content.Context, quote: Quote, book: com.epubreader.core.domain.Book) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                com.epubreader.core.util.QuoteImageGenerator.shareQuoteImage(
                    context = context,
                    quote = quote,
                    bookTitle = book.title,
                    bookAuthor = book.author
                )
            }
        }
    }

    fun editQuote(quote: Quote) {
        _editingQuote.value = quote
    }

    fun deleteQuote(quote: Quote) {
        viewModelScope.launch {
            val result = deleteQuoteWhileReadingUseCase(quote.id)
            result.fold(
                onSuccess = { loadQuotes() },
                onFailure = { _error.value = it.message }
            )
        }
    }

    fun clearEdit() {
        _editingQuote.value = null
    }

    fun navigateToBook(bookId: String) {
        onNavigateToBook?.invoke(bookId)
    }

    fun navigateToQuote(quote: Quote) {
        onNavigateToQuote?.invoke(quote)
    }

    suspend fun getBookById(bookId: String): com.epubreader.core.domain.Book? {
        return bookRepository.getBookById(bookId).getOrNull()
    }

    fun clearError() {
        _error.value = null
    }
}