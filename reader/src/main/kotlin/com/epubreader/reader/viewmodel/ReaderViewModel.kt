package com.epubreader.reader.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import com.epubreader.reader.usecase.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val getBookForReadingUseCase: GetBookForReadingUseCase,
    private val getChaptersForBookUseCase: GetChaptersForBookUseCase,
    private val renderChapterUseCase: RenderChapterUseCase,
    private val updateReadingProgressUseCase: UpdateReadingProgressUseCase,
    private val getAnnotationsForReadingUseCase: GetAnnotationsForReadingUseCase,
    private val addAnnotationWhileReadingUseCase: AddAnnotationWhileReadingUseCase,
    private val updateAnnotationWhileReadingUseCase: UpdateAnnotationWhileReadingUseCase,
    private val deleteAnnotationWhileReadingUseCase: DeleteAnnotationWhileReadingUseCase,
    private val getBookmarksForReadingUseCase: GetBookmarksForReadingUseCase,
    private val addBookmarkWhileReadingUseCase: AddBookmarkWhileReadingUseCase,
    private val deleteBookmarkWhileReadingUseCase: DeleteBookmarkWhileReadingUseCase,
    private val getQuotesForReadingUseCase: GetQuotesForReadingUseCase,
    private val addQuoteWhileReadingUseCase: AddQuoteWhileReadingUseCase,
    private val updateQuoteWhileReadingUseCase: UpdateQuoteWhileReadingUseCase,
    private val deleteQuoteWhileReadingUseCase: DeleteQuoteWhileReadingUseCase,
    private val searchInBookUseCase: SearchInBookUseCase,
    private val getTableOfContentsUseCase: GetTableOfContentsUseCase,
    private val toggleNightModeUseCase: ToggleNightModeUseCase,
    private val getReadingSettingsUseCase: GetReadingSettingsUseCase,
    private val updateReadingSettingsUseCase: UpdateReadingSettingsUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    // Debounce job for progress writes - avoids writing to DB on every scroll event
    private var progressWriteJob: Job? = null
    private val progressWriteDelayMs = 2000L // 2 second debounce

    // Book state
    private val _book = MutableStateFlow<Book?>(null)
    val book = _book.asStateFlow()

    // Chapter state
    private val _currentChapterIndex = MutableStateFlow(0)
    val currentChapterIndex = _currentChapterIndex.asStateFlow()

    private val _currentPositionInChapter = MutableStateFlow(0f)
    val currentPositionInChapter = _currentPositionInChapter.asStateFlow()

    private val _totalProgress = MutableStateFlow(0f)
    val totalProgress = _totalProgress.asStateFlow()

    // Rendered chapter content
    private val _renderedChapter = MutableStateFlow<Result<RenderedChapter>>(Result.Failure(IllegalStateException("Not loaded")))
    val renderedChapter = _renderedChapter.asStateFlow()

    // Reading settings (from repository)
    private val _readingSettings = MutableStateFlow<ReadingSettings>(ReadingSettings())
    val readingSettings = _readingSettings.asStateFlow()

    // Annotations
    private val _annotations = MutableStateFlow<List<Annotation>>(emptyList())
    val annotations = _annotations.asStateFlow()

    // Bookmarks
    private val _bookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    val bookmarks = _bookmarks.asStateFlow()

    // Quotes
    private val _quotes = MutableStateFlow<List<Quote>>(emptyList())
    val quotes = _quotes.asStateFlow()

    // UI state
    private val _isToolbarVisible = MutableStateFlow(true)
    val isToolbarVisible = _isToolbarVisible.asStateFlow()

    private val _isNightMode = MutableStateFlow(false)
    val isNightMode = _isNightMode.asStateFlow()

    private val _showChapterList = MutableStateFlow(false)
    val showChapterList = _showChapterList.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings = _showSettings.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SearchResult>>(emptyList())
    val searchResults = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching = _isSearching.asStateFlow()

    // TTS state
    private val _isTtsPlaying = MutableStateFlow(false)
    val isTtsPlaying = _isTtsPlaying.asStateFlow()

    // Table of contents
    private val _tableOfContents = MutableStateFlow<List<TocEntry>>(emptyList())
    val tableOfContents = _tableOfContents.asStateFlow()

    // Loading/Error states
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow().distinctUntilChanged()

    // Screen dimensions for rendering
    private var screenWidth = 0
    private var screenHeight = 0

    // Navigation callback for quote navigation
    var onNavigateToQuote: ((Quote) -> Unit)? = null

    init {
        observeReadingSettings()
    }

    private fun observeReadingSettings() {
        viewModelScope.launch {
            settingsRepository.observeReadingSettings().collect { globalSettings ->
                val newSettings = ReadingSettings(
                    fontFamily = globalSettings.defaultFontFamily,
                    fontSize = globalSettings.defaultFontSize,
                    lineHeight = globalSettings.defaultLineHeight,
                    marginHorizontal = globalSettings.defaultMarginHorizontal,
                    marginVertical = globalSettings.defaultMarginVertical,
                    theme = globalSettings.defaultTheme,
                    textAlignment = globalSettings.defaultTextAlignment,
                    pageTurnAnimation = globalSettings.defaultPageTurnAnimation,
                    keepScreenOn = globalSettings.defaultKeepScreenOn,
                    showPageNumbers = globalSettings.defaultShowPageNumbers,
                    showProgressBar = globalSettings.defaultShowProgressBar,
                    enableSwipeNavigation = globalSettings.defaultEnableSwipeNavigation,
                    enableTapNavigation = globalSettings.defaultEnableTapNavigation,
                    hyphenation = globalSettings.defaultHyphenation,
                    justifyText = globalSettings.defaultJustifyText
                )
                _readingSettings.value = newSettings
                // Re-render current chapter with new settings
                if (_book.value != null) {
                    renderCurrentChapter()
                }
            }
        }
    }

    fun setScreenDimensions(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        if (_book.value != null) {
            renderCurrentChapter()
        }
    }

    fun loadBook(bookId: String) {
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            val result = getBookForReadingUseCase(bookId)
            result.fold(
                onSuccess = { book ->
                    book?.let { book ->
                        // Load chapters from EPUB parser
                        val chaptersResult = getChaptersForBookUseCase(book.filePath)
                        chaptersResult.fold(
                            onSuccess = { chapters ->
                                val bookWithChapters = book.copy(chapters = chapters)
                                _book.value = bookWithChapters
                                _currentChapterIndex.value = bookWithChapters.currentChapterIndex.coerceIn(0, chapters.size - 1)
                                _currentPositionInChapter.value = bookWithChapters.currentPositionInChapter
                                _totalProgress.value = bookWithChapters.readingProgress
                                _isNightMode.value = bookWithChapters.readingSettings.theme == ReadingTheme.Dark
                                
                                loadAnnotations(bookWithChapters.id)
                                loadBookmarks(bookWithChapters.id)
                                loadQuotes(bookWithChapters.id)
                                loadTableOfContents(bookWithChapters.filePath)
                                renderCurrentChapter()
                            },
                            onFailure = {
                                // Fall back to book without chapters
                                _book.value = book
                                _currentChapterIndex.value = book.currentChapterIndex
                                _currentPositionInChapter.value = book.currentPositionInChapter
                                _totalProgress.value = book.readingProgress
                                _isNightMode.value = book.readingSettings.theme == ReadingTheme.Dark
                                
                                loadAnnotations(book.id)
                                loadBookmarks(book.id)
                                loadQuotes(book.id)
                                loadTableOfContents(book.filePath)
                                renderCurrentChapter()
                            }
                        )
                    } ?: run {
                        _error.value = "Book not found: $bookId"
                    }
                },
                onFailure = { 
                    _error.value = it.message ?: "Failed to load book"
                }
            )
            _isLoading.value = false
        }
    }

    private fun renderCurrentChapter() {
        _book.value?.let { book ->
            val chapters = book.chapters
            if (chapters.isNotEmpty() && screenWidth > 0 && screenHeight > 0) {
                val chapterIndex = _currentChapterIndex.value.coerceIn(0, chapters.size - 1)
                val chapter = chapters[chapterIndex]
                
                val result = renderChapterUseCase(chapter, _readingSettings.value, screenWidth, screenHeight)
                _renderedChapter.value = result
            }
        }
    }

    private fun loadAnnotations(bookId: String) {
        viewModelScope.launch {
            val result = getAnnotationsForReadingUseCase(bookId)
            result.onSuccess { _annotations.value = it }
        }
    }

    private fun loadBookmarks(bookId: String) {
        viewModelScope.launch {
            val result = getBookmarksForReadingUseCase(bookId)
            result.onSuccess { _bookmarks.value = it }
        }
    }

    private fun loadQuotes(bookId: String) {
        viewModelScope.launch {
            val result = getQuotesForReadingUseCase(bookId)
            result.onSuccess { _quotes.value = it }
        }
    }

    private fun loadTableOfContents(filePath: String) {
        viewModelScope.launch {
            val result = getTableOfContentsUseCase(filePath)
            result.onSuccess { _tableOfContents.value = it }
        }
    }

    fun navigateToChapter(chapterIndex: Int) {
        _book.value?.let { book ->
            if (chapterIndex in 0 until book.chapters.size) {
                _currentChapterIndex.value = chapterIndex
                _currentPositionInChapter.value = 0f
                renderCurrentChapter()
                updateProgress()
            }
        }
    }

    fun nextChapter() {
        _book.value?.let { book ->
            val nextIndex = (_currentChapterIndex.value + 1).coerceAtMost(book.chapters.size - 1)
            if (nextIndex != _currentChapterIndex.value) {
                navigateToChapter(nextIndex)
            }
        }
    }

    fun previousChapter() {
        val prevIndex = (_currentChapterIndex.value - 1).coerceAtLeast(0)
        if (prevIndex != _currentChapterIndex.value) {
            navigateToChapter(prevIndex)
        }
    }

    fun updateProgress(positionInChapter: Float? = null) {
        _book.value?.let { book ->
            val chapterIndex = _currentChapterIndex.value
            val posInChapter = positionInChapter ?: _currentPositionInChapter.value
            _currentPositionInChapter.value = posInChapter
            
            // Calculate total progress based on chapters read
            val totalChapters = book.chapters.size
            val progress = if (totalChapters > 0) {
                (chapterIndex + posInChapter) / totalChapters
            } else 0f
            
            _totalProgress.value = progress.coerceIn(0f, 1f)
            
            // Debounce progress writes to avoid DB writes on every scroll event
            progressWriteJob?.cancel()
            progressWriteJob = viewModelScope.launch {
                delay(progressWriteDelayMs)
                updateReadingProgressUseCase(
                    book.id,
                    _totalProgress.value,
                    chapterIndex,
                    posInChapter
                ).onFailure { _error.value = it.message ?: "Failed to update progress" }
            }
        }
    }

    fun onPositionChange(positionInChapter: Float) {
        _currentPositionInChapter.value = positionInChapter.coerceIn(0f, 1f)
        // Trigger debounced progress write
        updateProgress()
    }

    fun toggleToolbar() {
        _isToolbarVisible.value = !_isToolbarVisible.value
    }

    fun toggleNightMode() {
        val newTheme = toggleNightModeUseCase(_readingSettings.value.theme)
        _isNightMode.value = newTheme == ReadingTheme.Dark
        
        val newSettings = _readingSettings.value.copy(theme = newTheme)
        _readingSettings.value = newSettings
        
        updateReadingSettingsUseCase(
            GlobalReadingSettings().copy(defaultTheme = newTheme)
        ).onFailure { _error.value = it.message }
        
        renderCurrentChapter()
    }

    fun showChapterList() {
        _showChapterList.value = true
    }

    fun hideChapterList() {
        _showChapterList.value = false
    }

    fun toggleChapterList() {
        _showChapterList.value = !_showChapterList.value
    }

    fun showSettings() {
        _showSettings.value = true
    }

    fun hideSettings() {
        _showSettings.value = false
    }

    fun toggleSettings() {
        _showSettings.value = !_showSettings.value
    }

    fun updateReadingSettings(settings: ReadingSettings) {
        _readingSettings.value = settings
        updateReadingSettingsUseCase(
            GlobalReadingSettings().copy(
                defaultFontFamily = settings.fontFamily,
                defaultFontSize = settings.fontSize,
                defaultLineHeight = settings.lineHeight,
                defaultMarginHorizontal = settings.marginHorizontal,
                defaultMarginVertical = settings.marginVertical,
                defaultTheme = settings.theme,
                defaultTextAlignment = settings.textAlignment,
                defaultPageTurnAnimation = settings.pageTurnAnimation,
                defaultKeepScreenOn = settings.keepScreenOn,
                defaultShowPageNumbers = settings.showPageNumbers,
                defaultShowProgressBar = settings.showProgressBar,
                defaultEnableSwipeNavigation = settings.enableSwipeNavigation,
                defaultEnableTapNavigation = settings.enableTapNavigation,
                defaultHyphenation = settings.hyphenation,
                defaultJustifyText = settings.justifyText
            )
        ).onFailure { _error.value = it.message }
        renderCurrentChapter()
    }

    fun searchInBook(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        
        _isSearching.value = true
        _book.value?.let { book ->
            viewModelScope.launch {
                val result = searchInBookUseCase(book.filePath, query)
                result.fold(
                    onSuccess = { _searchResults.value = it },
                    onFailure = { _error.value = it.message }
                )
                _isSearching.value = false
            }
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }

    fun addAnnotation(
        chapterId: String,
        chapterIndex: Int,
        startOffset: Int,
        endOffset: Int,
        selectedText: String,
        note: String?,
        color: AnnotationColor
    ) {
        _book.value?.let { book ->
            val annotation = Annotation(
                bookId = book.id,
                chapterId = chapterId,
                chapterIndex = chapterIndex,
                startOffset = startOffset,
                endOffset = endOffset,
                selectedText = selectedText,
                note = note,
                color = color
            )
            viewModelScope.launch {
                val result = addAnnotationWhileReadingUseCase(annotation)
                result.fold(
                    onSuccess = { loadAnnotations(book.id) },
                    onFailure = { _error.value = it.message }
                )
            }
        }
    }

    fun updateAnnotation(annotation: Annotation) {
        viewModelScope.launch {
            val result = updateAnnotationWhileReadingUseCase(annotation)
            result.onFailure { _error.value = it.message }
        }
    }

    fun deleteAnnotation(annotationId: String) {
        _book.value?.let { book ->
            viewModelScope.launch {
                val result = deleteAnnotationWhileReadingUseCase(annotationId)
                result.fold(
                    onSuccess = { loadAnnotations(book.id) },
                    onFailure = { _error.value = it.message }
                )
            }
        }
    }

    fun addBookmark(
        chapterId: String,
        chapterIndex: Int,
        positionInChapter: Float,
        title: String?
    ) {
        _book.value?.let { book ->
            val bookmark = Bookmark(
                bookId = book.id,
                chapterId = chapterId,
                chapterIndex = chapterIndex,
                positionInChapter = positionInChapter,
                title = title
            )
            viewModelScope.launch {
                val result = addBookmarkWhileReadingUseCase(bookmark)
                result.fold(
                    onSuccess = { loadBookmarks(book.id) },
                    onFailure = { _error.value = it.message }
                )
            }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        _book.value?.let { book ->
            viewModelScope.launch {
                val result = deleteBookmarkWhileReadingUseCase(bookmarkId)
                result.fold(
                    onSuccess = { loadBookmarks(book.id) },
                    onFailure = { _error.value = it.message }
                )
            }
        }
    }

    fun addQuote(
        chapterId: String,
        chapterIndex: Int,
        chapterTitle: String,
        startOffset: Int,
        endOffset: Int,
        selectedText: String,
        note: String?,
        tags: List<String>,
        color: QuoteColor,
        themeName: String,
        cfi: String?,
        startCfi: String?,
        endCfi: String?,
        domPath: String?,
        textNodeIndex: Int?,
        beforeContext: String?,
        afterContext: String?
    ) {
        _book.value?.let { book ->
            // Calculate position in chapter based on the chapter's total length
            val chapter = book.chapters.getOrNull(chapterIndex)
            val chapterLength = chapter?.plainTextContent?.length ?: selectedText.length
            val positionInChapter = if (chapterLength > 0) {
                (startOffset.toFloat() / chapterLength).coerceIn(0f, 1f)
            } else 0f
            
            val quote = Quote(
                bookId = book.id,
                chapterId = chapterId,
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
                startOffset = startOffset,
                endOffset = endOffset,
                positionInChapter = positionInChapter,
                selectedText = selectedText,
                note = note,
                tags = tags,
                color = color,
                themeName = themeName,
                cfi = cfi,
                startCfi = startCfi,
                endCfi = endCfi,
                domPath = domPath,
                textNodeIndex = textNodeIndex,
                beforeContext = beforeContext,
                afterContext = afterContext
            )
            viewModelScope.launch {
                val result = addQuoteWhileReadingUseCase(quote)
                result.fold(
                    onSuccess = { loadQuotes(book.id) },
                    onFailure = { _error.value = it.message }
                )
            }
        }
    }

    fun updateQuote(quote: Quote) {
        viewModelScope.launch {
            val result = updateQuoteWhileReadingUseCase(quote)
            result.onFailure { _error.value = it.message }
        }
    }

    fun deleteQuote(quoteId: String) {
        _book.value?.let { book ->
            viewModelScope.launch {
                val result = deleteQuoteWhileReadingUseCase(quoteId)
                result.fold(
                    onSuccess = { loadQuotes(book.id) },
                    onFailure = { _error.value = it.message }
                )
            }
        }
    }

    fun getQuotesForChapter(chapterId: String): List<Quote> {
        return _quotes.value.filter { it.chapterId == chapterId }
    }

    fun isBookmarked(chapterId: String, chapterIndex: Int): Boolean {
        return _bookmarks.value.any { 
            it.chapterId == chapterId && it.chapterIndex == chapterIndex 
        }
    }

    fun getAnnotationsForChapter(chapterId: String): List<Annotation> {
        return _annotations.value.filter { it.chapterId == chapterId }
    }

    fun startTTS() {
        // Offline TTS implementation would use Android's TextToSpeech
        _isTtsPlaying.value = true
    }

    fun stopTTS() {
        _isTtsPlaying.value = false
    }

    fun toggleTTS() {
        if (_isTtsPlaying.value) stopTTS() else startTTS()
    }

    fun clearError() {
        _error.value = null
    }

    fun setError(message: String?) {
        _error.value = message
    }

    val currentChapter: EpubChapter?
        get() = _book.value?.chapters?.getOrNull(_currentChapterIndex.value)

    val totalChapters: Int
        get() = _book.value?.chapters?.size ?: 0

    val currentChapterNumber: Int
        get() = _currentChapterIndex.value + 1

    val progressPercentage: Int
        get() = (_totalProgress.value * 100).toInt()

    /**
     * Navigate to a specific quote position in the current book.
     * This should be called when the user taps on a quote from the Quotes screen.
     */
    fun navigateToQuote(quote: Quote) {
        _book.value?.let { book ->
            // Check if the quote belongs to the currently loaded book
            if (book.id == quote.bookId) {
                navigateToChapter(quote.chapterIndex)
                // Scroll to the saved position in the chapter
                _currentPositionInChapter.value = quote.positionInChapter
                
                // Trigger the navigation callback to inform the WebView with precise location
                onNavigateToQuote?.invoke(quote)
            } else {
                // Quote belongs to a different book - the navigation should be handled
                // by the caller (e.g., QuotesScreen) which should navigate to the reader
                // with the correct book ID first
                _error.value = "Quote belongs to a different book"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        progressWriteJob?.cancel()
    }
}