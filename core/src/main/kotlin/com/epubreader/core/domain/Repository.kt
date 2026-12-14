package com.epubreader.core.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerialName

interface BookRepository {
    suspend fun getAllBooks(filter: LibraryFilter = LibraryFilter()): Result<List<Book>>
    suspend fun getAllBooks(filter: LibraryFilter, offset: Int): Result<List<Book>>
    suspend fun getBookById(id: String): Result<Book?>
    suspend fun insertBook(book: Book): Result<Unit>
    suspend fun updateBook(book: Book): Result<Unit>
    suspend fun deleteBook(id: String): Result<Unit>
    suspend fun deleteAllBooks(): Result<Unit>
    suspend fun getBooksByIds(ids: List<String>): Result<List<Book>>
    fun observeBooks(filter: LibraryFilter = LibraryFilter()): Flow<List<Book>>
    fun observeBook(id: String): Flow<Book?>
    suspend fun searchBooks(query: String): Result<List<Book>>
    suspend fun getRecentBooks(limit: Int = 10): Result<List<Book>>
    suspend fun getFavoriteBooks(): Result<List<Book>>
    suspend fun getBooksByTag(tag: String): Result<List<Book>>
    suspend fun getBooksByAuthor(author: String): Result<List<Book>>
    suspend fun getBooksBySeries(series: String): Result<List<Book>>
    
    // New methods
    suspend fun getUnreadBooks(limit: Int = 10): Result<List<Book>>
    suspend fun getFinishedBooks(limit: Int = 10): Result<List<Book>>
    suspend fun getBooksPaginated(limit: Int, offset: Int): Result<List<Book>>
    suspend fun getBookCount(): Result<Int>
    suspend fun getFavoriteBookCount(): Result<Int>
    suspend fun updateReadingProgress(
        bookId: String,
        progress: Float,
        chapterIndex: Int,
        positionInChapter: Float
    ): Result<Unit>
}

interface AnnotationRepository {
    suspend fun getAnnotationsForBook(bookId: String): Result<List<Annotation>>
    suspend fun getAnnotationsForChapter(bookId: String, chapterId: String): Result<List<Annotation>>
    suspend fun insertAnnotation(annotation: Annotation): Result<Unit>
    suspend fun insertAnnotations(annotations: List<Annotation>): Result<Unit>
    suspend fun updateAnnotation(annotation: Annotation): Result<Unit>
    suspend fun deleteAnnotation(id: String): Result<Unit>
    suspend fun deleteAnnotationsForBook(bookId: String): Result<Unit>
    suspend fun deleteAnnotationsForChapter(bookId: String, chapterId: String): Result<Unit>
    fun observeAnnotations(bookId: String): Flow<List<Annotation>>
    fun observeAnnotationsForChapter(bookId: String, chapterId: String): Flow<List<Annotation>>
    suspend fun getAnnotationCountForBook(bookId: String): Result<Int>
}

interface BookmarkRepository {
    suspend fun getBookmarksForBook(bookId: String): Result<List<Bookmark>>
    suspend fun getBookmarksForChapter(bookId: String, chapterId: String): Result<List<Bookmark>>
    suspend fun insertBookmark(bookmark: Bookmark): Result<Unit>
    suspend fun insertBookmarks(bookmarks: List<Bookmark>): Result<Unit>
    suspend fun deleteBookmark(id: String): Result<Unit>
    suspend fun deleteBookmarksForBook(bookId: String): Result<Unit>
    suspend fun deleteBookmarksForChapter(bookId: String, chapterId: String): Result<Unit>
    fun observeBookmarks(bookId: String): Flow<List<Bookmark>>
    fun observeBookmarksForChapter(bookId: String, chapterId: String): Flow<List<Bookmark>>
    suspend fun getBookmarkCountForBook(bookId: String): Result<Int>
}

interface QuoteRepository {
    suspend fun getQuotesForBook(bookId: String): Result<List<Quote>>
    suspend fun getQuotesForChapter(bookId: String, chapterId: String): Result<List<Quote>>
    suspend fun getQuoteById(id: String): Result<Quote?>
    suspend fun getFavoriteQuotesForBook(bookId: String): Result<List<Quote>>
    suspend fun getQuotesByTag(tag: String): Result<List<Quote>>
    suspend fun getAllFavoriteQuotes(): Result<List<Quote>>
    suspend fun getAllQuotesPaginated(limit: Int, offset: Int): Result<List<Quote>>
    suspend fun searchQuotes(query: String): Result<List<Quote>>
    suspend fun getBookIdsWithQuotes(): Result<List<String>>
    suspend fun insertQuote(quote: Quote): Result<Unit>
    suspend fun insertQuotes(quotes: List<Quote>): Result<Unit>
    suspend fun updateQuote(quote: Quote): Result<Unit>
    suspend fun deleteQuote(id: String): Result<Unit>
    suspend fun deleteQuotesForBook(bookId: String): Result<Unit>
    suspend fun deleteQuotesForChapter(bookId: String, chapterId: String): Result<Unit>
    suspend fun getQuoteCountForBook(bookId: String): Result<Int>
    suspend fun getTotalQuoteCount(): Result<Int>
    fun observeQuotesForBook(bookId: String): Flow<List<Quote>>
    fun observeQuotesForChapter(bookId: String, chapterId: String): Flow<List<Quote>>
    fun observeFavoriteQuotesForBook(bookId: String): Flow<List<Quote>>
    fun observeAllQuotes(): Flow<List<Quote>>
    fun observeAllQuotesPaginated(limit: Int, offset: Int): Flow<List<Quote>>
    fun observeQuotesByTag(tag: String): Flow<List<Quote>>
}

interface SettingsRepository {
    suspend fun getReadingSettings(): Result<GlobalReadingSettings>
    suspend fun updateReadingSettings(settings: GlobalReadingSettings): Result<Unit>
    suspend fun getLibrarySettings(): Result<LibrarySettings>
    suspend fun updateLibrarySettings(settings: LibrarySettings): Result<Unit>
    suspend fun getAppSettings(): Result<AppSettings>
    suspend fun updateAppSettings(settings: AppSettings): Result<Unit>
    fun observeReadingSettings(): Flow<GlobalReadingSettings>
    fun observeLibrarySettings(): Flow<LibrarySettings>
    fun observeAppSettings(): Flow<AppSettings>
}

@Serializable
data class GlobalReadingSettings(
    val defaultFontFamily: String = "System Default",
    val defaultFontSize: Int = 18,
    val defaultLineHeight: Float = 1.5f,
    val defaultMarginHorizontal: Int = 24,
    val defaultMarginVertical: Int = 16,
    val defaultTheme: ReadingTheme = ReadingTheme.System,
    val defaultTextAlignment: TextAlignment = TextAlignment.Justified,
    val defaultPageTurnAnimation: PageTurnAnimation = PageTurnAnimation.Slide,
    val defaultKeepScreenOn: Boolean = true,
    val defaultShowPageNumbers: Boolean = true,
    val defaultShowProgressBar: Boolean = true,
    val defaultEnableSwipeNavigation: Boolean = true,
    val defaultEnableTapNavigation: Boolean = true,
    val defaultHyphenation: Boolean = false,
    val defaultJustifyText: Boolean = true,
    val syncSettingsAcrossDevices: Boolean = false
)

@Serializable
data class LibrarySettings(
    val defaultSortBy: SortBy = SortBy.RecentlyRead,
    val defaultSortOrder: SortOrder = SortOrder.Descending,
    val showCoverThumbnails: Boolean = true,
    val gridColumnsPortrait: Int = 2,
    val gridColumnsLandscape: Int = 4,
    val groupBySeries: Boolean = true,
    val showReadingProgress: Boolean = true,
    val showFileSize: Boolean = false,
    val showPageCount: Boolean = false
)

@Serializable
data class AppSettings(
    val theme: AppTheme = AppTheme.System,
    val language: String = "en",
    val enableAnalytics: Boolean = false,
    val enableCrashReporting: Boolean = true,
    val autoBackup: Boolean = true,
    val backupFrequency: BackupFrequency = BackupFrequency.Weekly,
    val maxBackupCount: Int = 5
)

enum class AppTheme {
    @SerialName("Light") Light,
    @SerialName("Dark") Dark,
    @SerialName("Sepia") Sepia,
    @SerialName("System") System,
    @SerialName("Custom") Custom,
    @SerialName("Dynamic") Dynamic
}

enum class BackupFrequency {
    @SerialName("Daily") Daily,
    @SerialName("Weekly") Weekly,
    @SerialName("Monthly") Monthly,
    @SerialName("Manual") Manual
}