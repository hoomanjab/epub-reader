package com.epubreader.ui.screen

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.content.Intent
import android.net.Uri
import android.widget.FrameLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollableState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularProgressIndicatorDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetValue
import androidx.compose.material3.ScrimProps
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.ViewFactory
import androidx.compose.ui.platform.androidView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.overriddenContentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.px
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.epubreader.core.domain.Annotation
import com.epubreader.core.domain.AnnotationColor
import com.epubreader.core.domain.EpubChapter
import com.epubreader.core.domain.Quote
import com.epubreader.core.domain.QuoteColor
import com.epubreader.core.domain.QuoteTheme
import com.epubreader.core.domain.ReadingSettings
import com.epubreader.core.domain.ReadingTheme
import com.epubreader.core.domain.RenderedChapter
import com.epubreader.core.domain.TocEntry
import com.epubreader.core.util.Result
import com.epubreader.reader.usecase.SearchResult
import com.epubreader.reader.viewmodel.ReaderViewModel
import com.epubreader.ui.component.ChapterListBottomSheet
import com.epubreader.ui.component.QuoteCreationBottomSheet
import com.epubreader.ui.component.ReadingSettingsBottomSheet
import com.epubreader.ui.component.ReaderScrim
import com.epubreader.ui.component.ReaderToolbar
import com.epubreader.ui.theme.ColorScheme
import com.epubreader.ui.theme.EpubReaderTheme
import com.epubreader.ui.theme.motion.ReaderMotion
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.delay
import javax.inject.Inject

// Data class for pending quote creation with precise location
data class QuoteCreationData(
    val selectedText: String,
    val chapterId: String,
    val chapterTitle: String,
    val chapterIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val cfi: String?,
    val startCfi: String?,
    val endCfi: String?,
    val domPath: String?,
    val textNodeIndex: Int?,
    val beforeContext: String?,
    val afterContext: String?
)

@Composable
fun ReaderScreen(
    bookId: String,
    quoteId: String? = null,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReaderViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    
    // Collect state from ViewModel
    val book by viewModel.book.observeAsState(null)
    val currentChapterIndex by viewModel.currentChapterIndex.observeAsState(0)
    val currentPositionInChapter by viewModel.currentPositionInChapter.observeAsState(0f)
    val totalProgress by viewModel.totalProgress.observeAsState(0f)
    val readingSettings by viewModel.readingSettings.observeAsState(ReadingSettings())
    val renderedChapter by viewModel.renderedChapter.observeAsState(Result.Failure(IllegalStateException("Not loaded")))
    val annotations by viewModel.annotations.observeAsState(emptyList())
    val bookmarks by viewModel.bookmarks.observeAsState(emptyList())
    val quotes by viewModel.quotes.observeAsState(emptyList())
    val isToolbarVisible by viewModel.isToolbarVisible.observeAsState(true)
    val isNightMode by viewModel.isNightMode.observeAsState(false)
    val showChapterList by viewModel.showChapterList.observeAsState(false)
    val showSettings by viewModel.showSettings.observeAsState(false)
    val searchQuery by viewModel.searchQuery.observeAsState("")
    val searchResults by viewModel.searchResults.observeAsState(emptyList())
    val isSearching by viewModel.isSearching.observeAsState(false)
    val isTtsPlaying by viewModel.isTtsPlaying.observeAsState(false)
    val tableOfContents by viewModel.tableOfContents.observeAsState(emptyList())
    val isLoading by viewModel.isLoading.observeAsState(false)
    val error by viewModel.error.observeAsState(null)
    val currentChapter = viewModel.currentChapter
    val totalChapters = viewModel.totalChapters
    val currentChapterNumber = viewModel.currentChapterNumber
    val progressPercentage = viewModel.progressPercentage

    // WebView state
    var webView by remember { mutableStateOf<ReaderWebView?>(null) }
    var isInitialized by remember { mutableStateOf(false) }

    // Chapter list bottom sheet state
    var chapterListSheetState by remember { 
        mutableStateOf(
            androidx.compose.material3.rememberModalBottomSheetState(
                initialValue = ModalBottomSheetValue.Hidden
            )
        )
    }
    var settingsSheetState by remember { 
        mutableStateOf(
            androidx.compose.material3.rememberModalBottomSheetState(
                initialValue = ModalBottomSheetValue.Hidden
            )
        )
    }
    var searchSheetState by remember { 
        mutableStateOf(
            androidx.compose.material3.rememberModalBottomSheetState(
                initialValue = ModalBottomSheetValue.Hidden
            )
        )
    }

    // Quote creation bottom sheet state
    var quoteCreationSheetState by remember { 
        mutableStateOf(
            androidx.compose.material3.rememberModalBottomSheetState(
                initialValue = ModalBottomSheetValue.Hidden
            )
        )
    }
    var pendingQuoteData by remember { mutableStateOf<QuoteCreationData?>(null) }

    // Toolbar visibility animation
    val toolbarAlpha = viewModel.isToolbarVisible
        .asStateFlow()
        .map { if (it) 1f else 0f }

    // Load book on start
    LaunchedEffect(Unit) {
        viewModel.loadBook(bookId)
    }

    // Navigate to quote if quoteId is provided
    LaunchedEffect(book, quoteId) {
        if (quoteId != null && book != null) {
            val quote = book.quotes?.find { it.id == quoteId } ?: quotes.find { it.id == quoteId }
            quote?.let {
                // Navigate to the quote's chapter and position
                viewModel.navigateToChapter(it.chapterIndex)
                // The WebView will scroll to the position via JavaScript
                viewModel.onNavigateToQuote?.invoke(it)
            }
        }
    }

    // Observe chapter list visibility
    LaunchedEffect(showChapterList) {
        if (showChapterList) {
            chapterListSheetState.show()
        } else {
            chapterListSheetState.hide()
        }
    }

    // Observe settings visibility
    LaunchedEffect(showSettings) {
        if (showSettings) {
            settingsSheetState.show()
        } else {
            settingsSheetState.hide()
        }
    }

    // Observe search visibility
    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) {
            searchSheetState.show()
        } else {
            searchSheetState.hide()
        }
    }

    // Handle chapter list dismissal
    LaunchedEffect(chapterListSheetState.currentValue) {
        if (chapterListSheetState.currentValue == ModalBottomSheetValue.Hidden) {
            viewModel.hideChapterList()
        }
    }

    // Handle settings dismissal
    LaunchedEffect(settingsSheetState.currentValue) {
        if (settingsSheetState.currentValue == ModalBottomSheetValue.Hidden) {
            viewModel.hideSettings()
        }
    }

    // Handle search dismissal
    LaunchedEffect(searchSheetState.currentValue) {
        if (searchSheetState.currentValue == ModalBottomSheetValue.Hidden) {
            viewModel.clearSearch()
        }
    }

    // Handle quote creation dismissal
    LaunchedEffect(quoteCreationSheetState.currentValue) {
        if (quoteCreationSheetState.currentValue == ModalBottomSheetValue.Hidden) {
            pendingQuoteData = null
        }
    }

    // Render chapter content in WebView
    LaunchedEffect(renderedChapter, currentChapterIndex, readingSettings, isNightMode) {
        if (renderedChapter is Result.Success && webView != null) {
            val rendered = renderedChapter.value
            webView?.loadRenderedChapter(rendered, readingSettings, isNightMode)
        }
    }

    // Scroll to position when chapter loads
    LaunchedEffect(currentChapterIndex) {
        if (currentPositionInChapter > 0f && webView != null) {
            coroutineScope.launch {
                // Wait for WebView to load
                try {
                    kotlinx.coroutines.delay(300)
                    webView?.scrollToPosition(currentPositionInChapter)
                } catch (e: Exception) {}
            }
        }
    }

    // Update progress from WebView scroll
    DisposableEffect(webView) {
        val progressListener = object : WebViewProgressListener {
            override fun onProgressChanged(view: WebView, progress: Float) {
                viewModel.onPositionChange(progress)
            }

            override fun onChapterChanged(newChapterIndex: Int) {
                if (newChapterIndex != currentChapterIndex) {
                    viewModel.navigateToChapter(newChapterIndex)
                }
            }
        }
        webView?.setProgressListener(progressListener)
        onDispose {
            webView?.setProgressListener(null)
        }
    }

    // Handle quote navigation - scroll to quote position when navigating from Quotes screen
    DisposableEffect(Unit) {
        viewModel.onNavigateToQuote = { quote ->
            coroutineScope.launch {
                // Small delay to ensure WebView has loaded the chapter
                delay(500)
                webView?.scrollToPosition(quote.positionInChapter)
            }
        }
        onDispose {
            viewModel.onNavigateToQuote = null
        }
    }

    // JavaScript interface for WebView
    val jsInterface = remember { 
        ReaderJavaScriptInterface(viewModel, coroutineScope) { text, chapterId, chapterTitle, startOffset, endOffset, cfi, startCfi, endCfi, domPath, textNodeIndex, beforeContext, afterContext ->
            // Find the chapter index from the book
            val chapterIndex = book?.chapters?.indexOfFirst { it.id == chapterId } ?? 0
            pendingQuoteData = QuoteCreationData(
                selectedText = text,
                chapterId = chapterId,
                chapterTitle = if (chapterTitle.isBlank()) "Chapter ${chapterIndex + 1}" else chapterTitle,
                chapterIndex = chapterIndex,
                startOffset = startOffset,
                endOffset = endOffset,
                cfi = cfi,
                startCfi = startCfi,
                endCfi = endCfi,
                domPath = domPath,
                textNodeIndex = textNodeIndex,
                beforeContext = beforeContext,
                afterContext = afterContext
            )
            quoteCreationSheetState.show()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopStart
    ) {
        // Background
        Box(modifier = Modifier.fillMaxSize().background(getBackgroundColor(readingSettings, isNightMode)))

        // WebView for EPUB content
        androidView(
            factory = { ctx ->
                val wv = ReaderWebView(ctx, jsInterface, readingSettings, isNightMode)
                webView = wv
                wv.layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                wv.setOnTouchListener { v, event ->
                    // Handle touch for page navigation
                    when (event.action) {
                        android.view.MotionEvent.ACTION_DOWN -> {
                            v.onTouchEvent(event)
                            true
                        }
                        else -> false
                    }
                }
                wv
            },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            handleTap(offset, webView, viewModel)
                        },
                        onDoubleTap = { offset ->
                            // Double tap for zoom or settings
                            viewModel.toggleSettings()
                        }
                    )
                }
                .onGloballyPositioned { coordinates ->
                    if (!isInitialized) {
                        viewModel.setScreenDimensions(
                            coordinates.size.width.toInt(),
                            coordinates.size.height.toInt()
                        )
                        isInitialized = true
                    }
                }
        )

        // Loading indicator
        AnimatedVisibility(
            visible = isLoading,
            enter = androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(ReaderMotion.DurationS)),
            exit = androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(ReaderMotion.DurationS))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = EpubReaderTheme.ColorScheme.primary,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        // Scrim for sheets
        if (showChapterList || showSettings || searchQuery.isNotBlank()) {
            ReaderScrim(
                alpha = 0.3f,
                onClick = {
                    viewModel.hideChapterList()
                    viewModel.hideSettings()
                    viewModel.clearSearch()
                }
            )
        }

        // Toolbar
        ReaderToolbar(
            show = isToolbarVisible,
            onAction = { action ->
                when (action) {
                    is ReaderToolbar.ToolbarAction.OnBackClick -> {
                        viewModel.stopTTS()
                        onBackClick()
                    }
                    is ReaderToolbar.ToolbarAction.OnToggleToolbar -> viewModel.toggleToolbar()
                    is ReaderToolbar.ToolbarAction.OnChapterListClick -> viewModel.showChapterList()
                    is ReaderToolbar.ToolbarAction.OnSettingsClick -> viewModel.toggleSettings()
                    is ReaderToolbar.ToolbarAction.OnBookmarkClick -> {
                        currentChapter?.let { chapter ->
                            viewModel.addBookmark(
                                chapterId = chapter.id,
                                chapterIndex = currentChapterIndex,
                                positionInChapter = currentPositionInChapter,
                                title = "Chapter ${currentChapterNumber}"
                            )
                        }
                    }
                    is ReaderToolbar.ToolbarAction.OnNightModeClick -> viewModel.toggleNightMode()
                    is ReaderToolbar.ToolbarAction.OnShareClick -> {
                        val context = LocalContext.current
                        val shareText = if (book != null) {
                            "📖 Reading: ${book.title} by ${book.author}\n\nChapter ${currentChapterNumber}/$totalChapters • ${progressPercentage}% complete"
                        } else {
                            "📖 Reading with EpubReader"
                        }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                    }
                    is ReaderToolbar.ToolbarAction.OnTtsClick -> viewModel.toggleTTS()
                    is ReaderToolbar.ToolbarAction.OnSearchClick -> {
                        viewModel.searchInBook(searchQuery)
                        if (searchQuery.isBlank()) {
                            searchSheetState.show()
                        }
                    }
                    is ReaderToolbar.ToolbarAction.OnAddAnnotationClick -> {
                        /* Handled via text selection */
                    }
                    is ReaderToolbar.ToolbarAction.OnSaveQuoteClick -> {
                        // Trigger quote creation from current text selection
                        // The quote creation flow is triggered by text selection in the WebView
                        if (pendingQuoteData != null) {
                            quoteCreationSheetState.show()
                        } else {
                            viewModel.setError("Select text in the book to save a quote")
                        }
                    }
                }
            },
            title = book?.title ?: currentChapter?.title ?: "Reading",
            author = book?.author ?: "Unknown Author",
            progress = totalProgress,
            currentChapter = currentChapterNumber,
            totalChapters = totalChapters,
            isBookmarked = bookmarks.any { 
                it.chapterIndex == currentChapterIndex 
            },
            isNightMode = isNightMode,
        )

        // Chapter List Bottom Sheet
        ChapterListBottomSheet(
            chapters = book?.chapters ?: emptyList(),
            currentIndex = currentChapterIndex,
            onChapterClick = { index ->
                viewModel.navigateToChapter(index)
                viewModel.hideChapterList()
            },
            onDismiss = { viewModel.hideChapterList() }
        )

        // Settings Bottom Sheet
        ReadingSettingsBottomSheet(
            settings = readingSettings,
            onSettingsChange = { viewModel.updateReadingSettings(it) },
            onDismiss = { viewModel.hideSettings() }
        )

        // Search Bottom Sheet
        SearchBottomSheet(
            query = searchQuery,
            onQueryChange = { viewModel.searchInBook(it) },
            results = searchResults,
            isSearching = isSearching,
            onResultClick = { result ->
                navigateToSearchResult(result)
            },
            onDismiss = { viewModel.clearSearch() }
        )

        // Quote Creation Bottom Sheet
        AnimatedVisibility(
            visible = quoteCreationSheetState.currentValue != ModalBottomSheetValue.Hidden,
            enter = androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(ReaderMotion.DurationS))
                + androidx.compose.animation.slideInVertically(
                    initialOffsetY = { size -> size.height },
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.2f, stiffness = 500f)
                ),
            exit = androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(ReaderMotion.DurationS))
                + androidx.compose.animation.slideOutVertically(
                    targetOffsetY = { size -> size.height },
                    animationSpec = androidx.compose.animation.core.tween(ReaderMotion.DurationS)
                )
        ) {
            pendingQuoteData?.let { quoteData ->
                QuoteCreationBottomSheet(
                    selectedText = quoteData.selectedText,
                    chapterTitle = quoteData.chapterTitle,
                    bookTitle = book?.title ?: "Unknown Book",
                    bookAuthor = book?.author ?: "Unknown Author",
                    bookCoverPath = book?.coverImagePath,
                    chapterIndex = quoteData.chapterIndex + 1,
                    startOffset = quoteData.startOffset,
                    endOffset = quoteData.endOffset,
                    cfi = quoteData.cfi,
                    startCfi = quoteData.startCfi,
                    endCfi = quoteData.endCfi,
                    domPath = quoteData.domPath,
                    textNodeIndex = quoteData.textNodeIndex,
                    beforeContext = quoteData.beforeContext,
                    afterContext = quoteData.afterContext,
                    onSave = { note, tags, color, themeName, cfi, startCfi, endCfi, domPath, textNodeIndex, beforeContext, afterContext ->
                        viewModel.addQuote(
                            chapterId = quoteData.chapterId,
                            chapterIndex = quoteData.chapterIndex,
                            chapterTitle = quoteData.chapterTitle,
                            startOffset = quoteData.startOffset,
                            endOffset = quoteData.endOffset,
                            selectedText = quoteData.selectedText,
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
                    },
                    onDismiss = {
                        quoteCreationSheetState.hide()
                        pendingQuoteData = null
                    }
                )
            }
        }

        // Error banner
        error?.let { errorMsg ->
            ErrorBanner(
                message = errorMsg,
                onDismiss = { viewModel.clearError() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.BottomCenter)
            )
        }

        // TTS indicator
        AnimatedVisibility(
            visible = isTtsPlaying,
            enter = androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(ReaderMotion.DurationS))
                + androidx.compose.animation.slideInVertically(
                    initialOffsetY = { size -> size.height },
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.2f, stiffness = 500f)
                ),
            exit = androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(ReaderMotion.DurationS))
                + androidx.compose.animation.slideOutVertically(
                    targetOffsetY = { size -> size.height },
                    animationSpec = androidx.compose.animation.core.tween(ReaderMotion.DurationS)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp, end = 32.dp),
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = EpubReaderTheme.ColorScheme.primaryContainer
                    )
                ) {
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.VolumeUp,
                                contentDescription = "TTS",
                                tint = EpubReaderTheme.ColorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Reading aloud...",
                                color = EpubReaderTheme.ColorScheme.onPrimaryContainer,
                                fontSize = 15.sp
                            )
                        }
                        IconButton(onClick = { viewModel.stopTTS() }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Stop,
                                contentDescription = "Stop TTS",
                                tint = EpubReaderTheme.ColorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

// JavaScript Interface for WebView
class ReaderJavaScriptInterface(
    private val viewModel: ReaderViewModel,
    private val coroutineScope: CoroutineScope,
    private val onTextSelectedForQuote: (String, String, String, Int, Int, String?, String?, String?, String?, Int?, String?, String?) -> Unit
) {
    @JavascriptInterface
    fun onTextSelected(
        text: String,
        startOffset: Int,
        endOffset: Int,
        chapterId: String,
        cfi: String?,
        startCfi: String?,
        endCfi: String?,
        domPath: String?,
        textNodeIndex: Int?,
        beforeContext: String?,
        afterContext: String?
    ) {
        coroutineScope.launch {
            // Get chapter title from the document
            val chapterTitle = getChapterTitleFromDocument()
            onTextSelectedForQuote(
                text, chapterId, chapterTitle,
                startOffset, endOffset,
                cfi, startCfi, endCfi,
                domPath, textNodeIndex,
                beforeContext, afterContext
            )
        }
    }

    @JavascriptInterface
    fun onPositionChanged(position: Float) {
        coroutineScope.launch {
            viewModel.onPositionChange(position)
        }
    }

    @JavascriptInterface
    fun onChapterChanged(chapterIndex: Int) {
        coroutineScope.launch {
            // This will trigger chapter navigation
        }
    }

    @JavascriptInterface
    fun onLinkClicked(href: String) {
        coroutineScope.launch {
            // Handle internal EPUB links
        }
    }

    @JavascriptInterface
    fun getChapterTitleFromDocument(): String {
        // This is called from JS, need to return chapter title
        // We'll use a different approach - pass chapter title from Android side
        return ""
    }
}

interface WebViewProgressListener {
    fun onProgressChanged(view: WebView, progress: Float)
    fun onChapterChanged(newChapterIndex: Int)
}

// Custom WebView for EPUB rendering
class ReaderWebView(
    context: Context,
    private val jsInterface: ReaderJavaScriptInterface,
    initialSettings: ReadingSettings,
    initialNightMode: Boolean
) : WebView(context) {

    private var progressListener: WebViewProgressListener? = null
    private var currentSettings = initialSettings
    private var isNightMode = initialNightMode
    private var currentChapterHtml = ""
    
    init {
        setupWebView()
    }

    private fun setupWebView() {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_NO_CACHE
            
            // Text rendering
            defaultFontSize = currentSettings.fontSize
            minimumFontSize = 8
            textZoom = 100
            
            // Layout
            layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
            builtInZoomControls = false
            displayZoomControls = false
            supportZoom()
        }

        addJavascriptInterface(jsInterface, "Android")

        webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectCSS(view!!)
                injectJS(view)
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url.toString() ?: ""
                if (url.startsWith("epub://") || url.startsWith("#")) {
                    return handleInternalLink(url)
                }
                return false
            }
        }

        webChromeClient = object : WebChromeClient()
        
        // Enable accessibility
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES)
        }
    }

    private fun injectCSS(view: WebView) {
        val css = buildCSS()
        val js = """
            (function() {
                var style = document.createElement('style');
                style.id = 'epub-reader-style';
                style.textContent = ${jsonEscape(css)};
                var oldStyle = document.getElementById('epub-reader-style');
                if (oldStyle) oldStyle.remove();
                document.head.appendChild(style);
            })();
        """.trimIndent()
        view.evaluateJavascript(js, null)
    }

    private fun injectJS(view: WebView) {
        val js = """
            (function() {
                // Track reading position
                window.Android = window.Android || {};
                
                // Scroll listener
                window.addEventListener('scroll', function() {
                    var scrollTop = window.scrollY;
                    var docHeight = document.documentElement.scrollHeight - window.innerHeight;
                    var progress = docHeight > 0 ? scrollTop / docHeight : 0;
                    if (window.Android.onPositionChanged) {
                        window.Android.onPositionChanged(progress);
                    }
                });

                // Text selection with precise location
                document.addEventListener('selectionchange', function() {
                    var selection = window.getSelection();
                    if (selection && selection.rangeCount > 0) {
                        var range = selection.getRangeAt(0);
                        var text = selection.toString().trim();
                        if (text.length > 0 && window.Android.onTextSelected) {
                            var chapterId = getCurrentChapterId();
                            
                            // Generate CFI for the selection
                            var cfi = generateCFI(range);
                            var startCfi = generateCFI(range.cloneRange());
                            startCfi.collapse(true);
                            var endCfi = generateCFI(range.cloneRange());
                            endCfi.collapse(false);
                            
                            // Get DOM path
                            var domPath = getDomPath(range.startContainer);
                            
                            // Get text node index
                            var textNodeIndex = getTextNodeIndex(range.startContainer);
                            
                            // Get surrounding context (100 chars before and after)
                            var beforeContext = getSurroundingText(range.startContainer, range.startOffset, -100);
                            var afterContext = getSurroundingText(range.endContainer, range.endOffset, 100);
                            
                            window.Android.onTextSelected(
                                text,
                                range.startOffset,
                                range.endOffset,
                                chapterId,
                                cfi,
                                startCfi.toString(),
                                endCfi.toString(),
                                domPath,
                                textNodeIndex,
                                beforeContext,
                                afterContext
                            );
                        }
                    }
                });

                // Link clicks
                document.addEventListener('click', function(e) {
                    var link = e.target.closest('a[href]');
                    if (link && window.Android.onLinkClicked) {
                        window.Android.onLinkClicked(link.href);
                    }
                });

                function getCurrentChapterId() {
                    var meta = document.querySelector('meta[name="chapter-id"]');
                    return meta ? meta.getAttribute('content') : '';
                }

                // Generate EPUB CFI for a range
                function generateCFI(range) {
                    var cfi = '';
                    var startContainer = range.startContainer;
                    var startOffset = range.startOffset;
                    
                    // Walk up to the body element
                    var path = [];
                    var node = startContainer;
                    while (node && node !== document.body) {
                        var parent = node.parentNode;
                        if (!parent) break;
                        
                        var index = Array.from(parent.childNodes).indexOf(node) + 1;
                        if (index >= 0) {
                            path.unshift(index);
                        }
                        node = parent;
                    }
                    
                    // Build CFI
                    cfi = 'epubcfi(/';
                    for (var i = 0; i < path.length; i++) {
                        cfi += path[i];
                        if (i < path.length - 1) cfi += '/';
                    }
                    
                    // Add text offset if it's a text node
                    if (startContainer.nodeType === Node.TEXT_NODE) {
                        cfi += ',' + startOffset;
                    }
                    
                    cfi += ')';
                    return cfi;
                }

                // Get DOM path as string
                function getDomPath(node) {
                    var path = [];
                    while (node && node !== document.body) {
                        var parent = node.parentNode;
                        if (!parent) break;
                        
                        var tagName = node.nodeName.toLowerCase();
                        var index = Array.from(parent.childNodes).indexOf(node) + 1;
                        path.unshift(tagName + '[' + index + ']');
                        node = parent;
                    }
                    return path.join('>');
                }

                // Get text node index within parent
                function getTextNodeIndex(node) {
                    if (!node.parentNode) return 0;
                    var textNodes = Array.from(node.parentNode.childNodes).filter(function(n) {
                        return n.nodeType === Node.TEXT_NODE;
                    });
                    return textNodes.indexOf(node);
                }

                // Get surrounding text context
                function getSurroundingText(container, offset, length) {
                    var text = '';
                    var node = container;
                    var currentOffset = offset;
                    
                    if (length > 0) {
                        // Get text after offset
                        if (node.nodeType === Node.TEXT_NODE) {
                            text = node.textContent.substring(offset, offset + length);
                        }
                        var remaining = length - text.length;
                        var nextNode = node.nextSibling;
                        while (remaining > 0 && nextNode) {
                            if (nextNode.nodeType === Node.TEXT_NODE) {
                                var add = nextNode.textContent.substring(0, remaining);
                                text += add;
                                remaining -= add.length;
                            }
                            nextNode = nextNode.nextSibling;
                        }
                    } else {
                        // Get text before offset
                        if (node.nodeType === Node.TEXT_NODE) {
                            var start = Math.max(0, offset + length);
                            text = node.textContent.substring(start, offset);
                        }
                        var remaining = -length - text.length;
                        var prevNode = node.previousSibling;
                        while (remaining > 0 && prevNode) {
                            if (prevNode.nodeType === Node.TEXT_NODE) {
                                var add = prevNode.textContent.substring(Math.max(0, prevNode.textContent.length + remaining));
                                text = add + text;
                                remaining += add.length;
                            }
                            prevNode = prevNode.previousSibling;
                        }
                    }
                    return text;
                }
            })();
        """.trimIndent()
        view.evaluateJavascript(js, null)
    }

    private fun buildCSS(): String {
        val colors = getThemeColors()
        val fontFamily = if (currentSettings.fontFamily == "System Default") "system-ui" else currentSettings.fontFamily
        
        return """
            @page {
                margin: ${currentSettings.marginVertical}px ${currentSettings.marginHorizontal}px;
            }
            
            html, body {
                margin: 0;
                padding: ${currentSettings.marginVertical}px ${currentSettings.marginHorizontal}px;
                font-family: '$fontFamily', serif;
                font-size: ${currentSettings.fontSize}px;
                line-height: ${currentSettings.lineHeight};
                color: ${colors.text};
                background-color: ${colors.background};
                text-align: ${currentSettings.textAlignment.name.lowercase()};
                -webkit-text-size-adjust: none;
                text-size-adjust: none;
            }
            
            * {
                box-sizing: border-box;
                hyphens: ${if (currentSettings.hyphenation) "auto" else "none"};
                word-wrap: break-word;
                overflow-wrap: break-word;
            }
            
            ::selection {
                background-color: ${colors.selectionBackground};
                color: ${colors.selectionText};
            }
            
            p {
                margin: 0 0 ${currentSettings.paragraphSpacing}px 0;
                text-indent: ${if (currentSettings.justifyText && currentSettings.paragraphIndent > 0) "${currentSettings.paragraphIndent}px" else "0"};
            }
            
            h1, h2, h3, h4, h5, h6 {
                color: ${colors.heading};
                margin-top: 1.5em;
                margin-bottom: 0.5em;
                line-height: 1.3;
                page-break-after: avoid;
            }
            
            img {
                max-width: 100%;
                height: auto;
                display: block;
                margin: 1em auto;
                page-break-inside: avoid;
            }
            
            blockquote {
                border-left: 3px solid ${colors.accent};
                padding-left: 1em;
                margin: 1em 0;
                color: ${colors.text};
                font-style: italic;
            }
            
            code, pre {
                font-family: monospace;
                font-size: 0.9em;
                background-color: ${colors.codeBackground};
                padding: 0.2em 0.4em;
                border-radius: 4px;
            }
            
            pre {
                padding: 1em;
                overflow-x: auto;
            }
            
            a {
                color: ${colors.link};
                text-decoration: none;
            }
            
            a:hover {
                text-decoration: underline;
            }
            
            table {
                width: 100%;
                border-collapse: collapse;
                margin: 1em 0;
            }
            
            th, td {
                border: 1px solid ${colors.border};
                padding: 0.5em;
            }
            
            hr {
                border: none;
                border-top: 1px solid ${colors.border};
                margin: 2em 0;
            }
            
            /* Annotation highlights */
            .epub-annotation {
                position: relative;
            }
            
            .epub-annotation-yellow { background-color: rgba(255, 255, 0, 0.4); }
            .epub-annotation-green { background-color: rgba(0, 255, 0, 0.4); }
            .epub-annotation-blue { background-color: rgba(0, 0, 255, 0.4); }
            .epub-annotation-pink { background-color: rgba(255, 0, 255, 0.4); }
            .epub-annotation-orange { background-color: rgba(255, 165, 0, 0.4); }
            .epub-annotation-red { background-color: rgba(255, 0, 0, 0.4); }
            
            /* Page turn animations */
            body.slide {
                transition: transform 0.3s ease;
            }
            
            body.curl {
                /* CSS page curl effect */
            }
            
            body.fade {
                transition: opacity 0.3s ease;
            }
            
            /* RTL support */
            [dir="rtl"] {
                direction: rtl;
                text-align: right;
            }
        """.trimIndent()
    }

    private fun getThemeColors(): ThemeColors {
        return when (currentSettings.theme) {
            ReadingTheme.Light -> ThemeColors(
                background = "#FFFFFF",
                text = "#000000",
                heading = "#000000",
                accent = "#0066CC",
                link = "#0066CC",
                selectionBackground = "#FFEB3B",
                selectionText = "#000000",
                codeBackground = "#F5F5F5",
                border = "#E0E0E0"
            )
            ReadingTheme.Dark -> ThemeColors(
                background = "#1A1A2E",
                text = "#E0E0E0",
                heading = "#FFFFFF",
                accent = "#64B5F6",
                link = "#64B5F6",
                selectionBackground = "#3355FF",
                selectionText = "#FFFFFF",
                codeBackground = "#2D2D44",
                border = "#3D3D5C"
            )
            ReadingTheme.Sepia -> ThemeColors(
                background = "#F4ECD8",
                text = "#5B4636",
                heading = "#3D2B1F",
                accent = "#8B6914",
                link = "#8B6914",
                selectionBackground = "#F9E79F",
                selectionText = "#3D2B1F",
                codeBackground = "#E8DCC8",
                border = "#D4C4A8"
            )
            ReadingTheme.System -> getThemeColors() // Will be overridden by night mode
            ReadingTheme.Custom -> ThemeColors(
                background = String.format("#%06X", (0xFFFFFF & currentSettings.customBackgroundColor)),
                text = String.format("#%06X", (0xFFFFFF & currentSettings.customTextColor)),
                heading = String.format("#%06X", (0xFFFFFF & currentSettings.customTextColor)),
                accent = String.format("#%06X", (0xFFFFFF & currentSettings.customAccentColor)),
                link = String.format("#%06X", (0xFFFFFF & currentSettings.customAccentColor)),
                selectionBackground = String.format("#%06X", (0xFFFFFF & currentSettings.customAccentColor)),
                selectionText = String.format("#%06X", (0xFFFFFF & currentSettings.customTextColor)),
                codeBackground = String.format("#%06X", (0xFFFFFF & currentSettings.customBackgroundColor)),
                border = String.format("#%06X", (0xFFFFFF & currentSettings.customBackgroundColor))
            )
        }
    }

    fun loadRenderedChapter(rendered: RenderedChapter, settings: ReadingSettings, nightMode: Boolean) {
        currentSettings = settings
        isNightMode = nightMode
        
        // Update theme colors based on night mode
        if (nightMode && settings.theme != ReadingTheme.Dark && settings.theme != ReadingTheme.Custom) {
            // Use dark theme colors
        }
        
        currentChapterHtml = rendered.htmlContent
        loadDataWithBaseURL(
            "file:///android_asset/",
            rendered.htmlContent,
            "text/html",
            "UTF-8",
            null
        )
    }

    fun scrollToPosition(position: Float) {
        val js = "window.scrollTo(0, document.documentElement.scrollHeight * $position);"
        evaluateJavascript(js, null)
    }

    fun setProgressListener(listener: WebViewProgressListener?) {
        progressListener = listener
    }

    private fun handleInternalLink(url: String): Boolean {
        // Handle epub:// links and anchor links
        if (url.startsWith("#")) {
            val js = "document.querySelector('$url')?.scrollIntoView();"
            evaluateJavascript(js, null)
            return true
        }
        return false
    }

    private fun jsonEscape(text: String): String {
        return text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        clearHistory()
        loadUrl("about:blank")
        stopLoading()
        destroy()
    }

    data class ThemeColors(
        val background: String,
        val text: String,
        val heading: String,
        val accent: String,
        val link: String,
        val selectionBackground: String,
        val selectionText: String,
        val codeBackground: String,
        val border: String
    )
}

// Search Bottom Sheet
@Composable
fun SearchBottomSheet(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<SearchResult>,
    isSearching: Boolean,
    onResultClick: (SearchResult) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden
    )
    val searchQuery by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(query) }

    ModalBottomSheet(
        sheetState = sheetState,
        modifier = modifier,
        scrimProps = ScrimProps(
            dismissOnBackPress = true,
            dismissOnSemiExpandedPress = true,
            scrimColor = Color.Black.copy(alpha = 0.35f)
        ),
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetBackgroundColor = EpubReaderTheme.ColorScheme.surface,
        sheetElevation = ModalBottomSheetDefaults.SheetElevation(
            collapsed = 8.dp,
            halfExpanded = 8.dp,
            expanded = 8.dp
        ),
        sheetContent = {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, top = 20.dp, bottom = 40.dp)
            ) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Search in Book",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = EpubReaderTheme.ColorScheme.onSurface
                    )
                    IconButton(
                        onClick = { 
                            sheetState.hide() 
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Close,
                            contentDescription = "Close",
                            tint = EpubReaderTheme.ColorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                TextField(
                    value = searchQuery,
                    onValueChange = { 
                        searchQuery = it
                        onQueryChange(it)
                    },
                    label = { Text("Search...") },
                    leadingIcon = {
                        Icon(androidx.compose.material.icons.Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = ""; onQueryChange("") }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = EpubReaderTheme.ColorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (isSearching) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EpubReaderTheme.ColorScheme.primary)
                    }
                } else if (results.isEmpty()) {
                    Text(
                        text = if (searchQuery.isBlank()) "Enter a search term" else "No results found",
                        fontSize = 15.sp,
                        color = EpubReaderTheme.ColorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp)
                    )
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.foundation.lazy.items(results) { result ->
                            SearchResultItem(
                                result = result,
                                query = searchQuery,
                                onClick = { 
                                    onResultClick(result)
                                    sheetState.hide()
                                    onDismiss()
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    )
}

@Composable
fun SearchResultItem(
    result: SearchResult,
    query: String,
    onClick: () -> Unit
) {
    androidx.compose.material3.Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = EpubReaderTheme.ColorScheme.surfaceVariant
        )
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = result.chapterTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = EpubReaderTheme.ColorScheme.onSurfaceVariant
            )
            
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                result.snippets.forEach { snippet ->
                    val highlighted = highlightQuery(snippet, query)
                    androidx.compose.material3.Text(
                        modifier = Modifier.weight(1f),
                        text = highlighted,
                        fontSize = 13.sp,
                        color = EpubReaderTheme.ColorScheme.onSurface
                    )
                }
            }
        }
    }
}

fun highlightQuery(text: String, query: String): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    
    val builder = AnnotatedString.Builder()
    val lowerText = text.lowercase()
    val lowerQuery = query.lowercase()
    var lastIndex = 0
    var index = lowerText.indexOf(lowerQuery)
    
    while (index != -1) {
        if (index > lastIndex) {
            builder.append(text.substring(lastIndex, index))
        }
        builder.withStyle(SpanStyle(
            backgroundColor = Color.Yellow,
            color = Color.Black,
            fontWeight = FontWeight.Bold
        )) {
            builder.append(text.substring(index, index + query.length))
        }
        lastIndex = index + query.length
        index = lowerText.indexOf(lowerQuery, index + 1)
    }
    
    if (lastIndex < text.length) {
        builder.append(text.substring(lastIndex))
    }
    
    return builder.toAnnotatedString()
}

@Composable
fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Card(
        modifier = modifier.background(EpubReaderTheme.ColorScheme.errorContainer),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = EpubReaderTheme.ColorScheme.errorContainer
        )
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = EpubReaderTheme.ColorScheme.onErrorContainer
            )
            Text(
                text = message,
                fontSize = 13.sp,
                color = EpubReaderTheme.ColorScheme.onErrorContainer,
                maxLines = 2
            )
            Spacer(modifier = Modifier.weight(1f))
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}

fun getBackgroundColor(settings: ReadingSettings, isNightMode: Boolean): Color {
    return when (settings.theme) {
        ReadingTheme.Light -> Color.White
        ReadingTheme.Dark -> if (isNightMode) Color.Black else Color(0xFF1A1A2E)
        ReadingTheme.Sepia -> Color(0xFFF4ECD8)
        ReadingTheme.System -> if (isNightMode) Color.Black else Color.White
        ReadingTheme.Custom -> Color(settings.customBackgroundColor)
    }
}

private fun navigateToSearchResult(result: SearchResult) {
    // This would be handled by the ViewModel
}

fun handleTap(offset: androidx.compose.ui.geometry.Offset, webView: ReaderWebView?, viewModel: ReaderViewModel) {
    // Handle tap on reader - toggle toolbar or page navigation
    val screenWidth = webView?.width ?: 0
    if (screenWidth > 0) {
        val tapX = offset.x
        val leftThreshold = screenWidth * 0.25
        val rightThreshold = screenWidth * 0.75
        
        if (tapX < leftThreshold) {
            // Left side - previous page/chapter
            viewModel.previousChapter()
        } else if (tapX > rightThreshold) {
            // Right side - next page/chapter
            viewModel.nextChapter()
        } else {
            // Center - toggle toolbar
            viewModel.toggleToolbar()
        }
    } else {
        viewModel.toggleToolbar()
    }
}