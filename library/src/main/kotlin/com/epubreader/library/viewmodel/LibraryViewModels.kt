package com.epubreader.library.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import com.epubreader.library.usecase.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val getBooksUseCase: GetBooksUseCase,
    private val searchBooksUseCase: SearchBooksUseCase,
    private val deleteBookUseCase: DeleteBookUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val addBookUseCase: AddBookUseCase,
    private val getBooksPaginatedUseCase: GetBooksPaginatedUseCase,
    private val getBookCountUseCase: GetBookCountUseCase
) : ViewModel() {

    private val _books = MutableStateFlow<List<Book>>(emptyList())
    val books = _books.asStateFlow()

    private val _filter = MutableStateFlow<LibraryFilter>(LibraryFilter())
    val filter = _filter.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow().distinctUntilChanged()

    // Pagination state
    private var currentPage = 0
    private val pageSize = 20
    private var hasMore = true
    private var totalBookCount = 0
    private var _currentFilter = LibraryFilter()

    fun loadBooks(filter: LibraryFilter = _filter.value, reset: Boolean = true) {
        if (reset) {
            currentPage = 0
            hasMore = true
            _books.value = emptyList()
            _currentFilter = filter
        } else {
            _currentFilter = filter
        }
        _isLoading.value = true
        _error.value = null
        viewModelScope.launch {
            val result = getBooksUseCase(_currentFilter)
            result.fold(
                onSuccess = { allBooks ->
                    // Only keep the first page in memory; loadMoreBooks() loads the rest
                    val firstPage = allBooks.take(pageSize)
                    _books.value = firstPage
                    hasMore = allBooks.size > pageSize
                    currentPage = 1
                },
                onFailure = { _error.value = it.message }
            )
            _isLoading.value = false
        }
    }

    fun loadMoreBooks() {
        if (_isLoading.value || _isLoadingMore.value || !hasMore) return

        _isLoadingMore.value = true
        viewModelScope.launch {
            val result = getBooksUseCase(
                _currentFilter.copy(),
                offset = currentPage * pageSize
            )
            result.fold(
                onSuccess = { moreBooks ->
                    if (moreBooks.isEmpty()) {
                        hasMore = false
                    } else {
                        _books.value = _books.value + moreBooks
                        currentPage++
                        hasMore = moreBooks.size >= pageSize
                    }
                },
                onFailure = { _error.value = it.message }
            )
            _isLoadingMore.value = false
        }
    }

    fun setFilter(newFilter: LibraryFilter) {
        _filter.value = newFilter
        loadBooks(newFilter, reset = true)
    }

    fun search(query: String) {
        val newFilter = _filter.value.copy(query = query)
        setFilter(newFilter)
    }

    fun sortBy(sortBy: SortBy) {
        val newFilter = _filter.value.copy(sortBy = sortBy)
        setFilter(newFilter)
    }

    fun toggleSortOrder() {
        val newOrder = if (_filter.value.sortOrder == SortOrder.Ascending) SortOrder.Descending else SortOrder.Ascending
        setFilter(_filter.value.copy(sortOrder = newOrder))
    }

    fun toggleFavoritesOnly() {
        setFilter(_filter.value.copy(favoritesOnly = !_filter.value.favoritesOnly))
    }

    fun deleteBook(book: Book) {
        viewModelScope.launch {
            val result = deleteBookUseCase(book)
            result.onFailure { _error.value = it.message }
            loadBooks(reset = true)
        }
    }

    fun toggleFavorite(book: Book) {
        viewModelScope.launch {
            val result = toggleFavoriteUseCase(book)
            result.fold(
                onSuccess = { updatedBook ->
                    _books.value = _books.value.map { if (it.id == book.id) updatedBook else it }
                },
                onFailure = { _error.value = it.message }
            )
        }
    }

    fun addBook(filePath: String, fileName: String) {
        _isLoading.value = true
        viewModelScope.launch {
            val result = addBookUseCase(filePath, fileName)
            result.fold(
                onSuccess = { loadBooks(reset = true) },
                onFailure = { _error.value = it.message; _isLoading.value = false }
            )
        }
    }

    fun clearError() {
        _error.value = null
    }
}

@HiltViewModel
class BookDetailViewModel @Inject constructor(
    private val getBookUseCase: GetBookUseCase,
    private val getChaptersForBookUseCase: GetChaptersForBookUseCase,
    private val updateBookProgressUseCase: UpdateBookProgressUseCase,
    private val getAnnotationsUseCase: GetAnnotationsUseCase,
    private val addAnnotationUseCase: AddAnnotationUseCase,
    private val deleteAnnotationUseCase: DeleteAnnotationUseCase,
    private val getBookmarksUseCase: GetBookmarksUseCase,
    private val addBookmarkUseCase: AddBookmarkUseCase,
    private val deleteBookmarkUseCase: DeleteBookmarkUseCase
) : ViewModel() {

    private val _book = MutableStateFlow<Book?>(null)
    val book = _book.asStateFlow()

    private val _annotations = MutableStateFlow<List<Annotation>>(emptyList())
    val annotations = _annotations.asStateFlow()

    private val _bookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    val bookmarks = _bookmarks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    fun loadBook(bookId: String) {
        _isLoading.value = true
        viewModelScope.launch {
            val bookResult = getBookUseCase(bookId)
            bookResult.fold(
                onSuccess = { book ->
                    book?.let { book ->
                        // Load chapters from EPUB parser
                        val chaptersResult = getChaptersForBookUseCase(book.filePath)
                        chaptersResult.fold(
                            onSuccess = { chapters ->
                                val bookWithChapters = book.copy(chapters = chapters)
                                _book.value = bookWithChapters
                                loadAnnotations(bookWithChapters.id)
                                loadBookmarks(bookWithChapters.id)
                            },
                            onFailure = {
                                // Fall back to book without chapters
                                _book.value = book
                                loadAnnotations(book.id)
                                loadBookmarks(book.id)
                            }
                        )
                    } ?: run {
                        _error.value = null // Book not found is not an error state for detail screen
                    }
                },
                onFailure = { /* handle error */ }
            )
            _isLoading.value = false
        }
    }

    fun updateProgress(chapterIndex: Int, positionInChapter: Float, totalProgress: Float) {
        _book.value?.let { book ->
            viewModelScope.launch {
                val result = updateBookProgressUseCase(book, chapterIndex, positionInChapter, totalProgress)
                result.onSuccess { updatedBook -> _book.value = updatedBook }
            }
        }
    }

    fun addAnnotation(annotation: Annotation) {
        viewModelScope.launch {
            val result = addAnnotationUseCase(annotation)
            result.onSuccess { loadAnnotations(annotation.bookId) }
        }
    }

    fun deleteAnnotation(annotationId: String, bookId: String) {
        viewModelScope.launch {
            val result = deleteAnnotationUseCase(annotationId)
            result.onSuccess { loadAnnotations(bookId) }
        }
    }

    fun addBookmark(bookmark: Bookmark) {
        viewModelScope.launch {
            val result = addBookmarkUseCase(bookmark)
            result.onSuccess { loadBookmarks(bookmark.bookId) }
        }
    }

    fun deleteBookmark(bookmarkId: String, bookId: String) {
        viewModelScope.launch {
            val result = deleteBookmarkUseCase(bookmarkId)
            result.onSuccess { loadBookmarks(bookId) }
        }
    }

    private fun loadAnnotations(bookId: String) {
        viewModelScope.launch {
            val result = getAnnotationsUseCase(bookId)
            result.onSuccess { _annotations.value = it }
        }
    }

    private fun loadBookmarks(bookId: String) {
        viewModelScope.launch {
            val result = getBookmarksUseCase(bookId)
            result.onSuccess { _bookmarks.value = it }
        }
    }
}