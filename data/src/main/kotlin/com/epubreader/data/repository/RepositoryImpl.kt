package com.epubreader.data.repository

import com.epubreader.core.domain.*
import com.epubreader.data.db.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import androidx.sqlite.db.SimpleSQLiteQuery
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookRepositoryImpl @Inject constructor(
    private val bookDao: BookDao,
    private val annotationDao: AnnotationDao,
    private val bookmarkDao: BookmarkDao
) : BookRepository {

    override suspend fun getAllBooks(filter: LibraryFilter = LibraryFilter()): Result<List<Book>> {
        return try {
            val (sql, args) = buildFilteredQuery(filter)
            val books = if (filter.query.isNotEmpty() || filter.readingStatus != null || filter.favoritesOnly || filter.tags.isNotEmpty()) {
                // Push filtering to SQL level with parameterized query
                bookDao.getAllBooksFiltered(SimpleSQLiteQuery(sql, args)).first().map { it.toDomain() }
            } else {
                bookDao.getAllBooks().first().map { it.toDomain() }
            }
            Result.Success(applyInMemoryFilter(books, filter))
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getAllBooks(filter: LibraryFilter, offset: Int): Result<List<Book>> {
        return try {
            val (sql, args) = buildFilteredQuery(filter)
            val books = if (filter.query.isNotEmpty() || filter.readingStatus != null || filter.favoritesOnly || filter.tags.isNotEmpty()) {
                // Push filtering to SQL level with parameterized query and offset
                val offsetSql = "$sql LIMIT -1 OFFSET $offset"
                bookDao.getAllBooksFiltered(SimpleSQLiteQuery(offsetSql, args)).first().map { it.toDomain() }
            } else {
                bookDao.getAllBooks().first().map { it.toDomain() }
            }
            Result.Success(applyInMemoryFilter(books, filter))
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBookById(id: String): Result<Book?> {
        return try {
            val bookEntity = bookDao.getBookById(id).first()
            if (bookEntity == null) return Result.Success(null)
            
            // Annotations and bookmarks are loaded separately via their repositories
            val book = bookEntity.toDomain()
            Result.Success(book)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun insertBook(book: Book): Result<Unit> {
        return try {
            bookDao.insertBook(BookEntity.fromDomain(book))
            // Note: annotations and bookmarks are managed separately via their repositories
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun updateBook(book: Book): Result<Unit> {
        return try {
            bookDao.updateBook(BookEntity.fromDomain(book))
            // Note: annotations and bookmarks are managed separately via their repositories
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteBook(id: String): Result<Unit> {
        return try {
            // Foreign key cascade will delete annotations and bookmarks
            bookDao.deleteBookById(id)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteAllBooks(): Result<Unit> {
        return try {
            bookDao.deleteAllBooks()
            // Annotations and bookmarks will be cascade deleted
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBooksByIds(ids: List<String>): Result<List<Book>> {
        return try {
            val bookEntities = bookDao.getBooksByIds(ids)
            val books = bookEntities.map { entity ->
                val annotations = annotationDao.getAnnotationsForBook(entity.id).first().map { it.toDomain() }
                val bookmarks = bookmarkDao.getBookmarksForBook(entity.id).first().map { it.toDomain() }
                entity.toDomain().copy(annotations = annotations, bookmarks = bookmarks)
            }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override fun observeBooks(filter: LibraryFilter = LibraryFilter()): Flow<List<Book>> {
        return bookDao.getAllBooks()
            .map { books ->
                val domainBooks = books.map { it.toDomain() }
                applyFilter(domainBooks, filter)
            }
    }

    override fun observeBook(id: String): Flow<Book?> {
        return bookDao.getBookById(id).map { it?.toDomain() }
            .flatMapLatest { book ->
                if (book == null) return@flatMapLatest kotlinx.coroutines.flow.flowOf(null)
                
                val annotationsFlow = annotationDao.getAnnotationsForBook(id)
                    .map { it.map { it.toDomain() } }
                val bookmarksFlow = bookmarkDao.getBookmarksForBook(id)
                    .map { it.map { it.toDomain() } }
                
                kotlinx.coroutines.flow.combine(annotationsFlow, bookmarksFlow) { annotations, bookmarks ->
                    book?.copy(annotations = annotations, bookmarks = bookmarks)
                }
            }
    }

    override suspend fun searchBooks(query: String): Result<List<Book>> {
        return try {
            val books = bookDao.searchBooks(query).first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getRecentBooks(limit: Int = 10): Result<List<Book>> {
        return try {
            val books = bookDao.getRecentBooks(limit).first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getFavoriteBooks(): Result<List<Book>> {
        return try {
            val books = bookDao.getFavoriteBooks().first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBooksByTag(tag: String): Result<List<Book>> {
        return try {
            val books = bookDao.getBooksByTag(tag).first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBooksByAuthor(author: String): Result<List<Book>> {
        return try {
            val books = bookDao.getBooksByAuthor(author).first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBooksBySeries(series: String): Result<List<Book>> {
        return try {
            val books = bookDao.getBooksBySeries(series).first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    // New methods
    override suspend fun getUnreadBooks(limit: Int = 10): Result<List<Book>> {
        return try {
            val books = bookDao.getUnreadBooks(limit).first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getFinishedBooks(limit: Int = 10): Result<List<Book>> {
        return try {
            val books = bookDao.getFinishedBooks(limit).first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBooksPaginated(limit: Int, offset: Int): Result<List<Book>> {
        return try {
            val books = bookDao.getBooksPaginated(limit, offset).first().map { it.toDomain() }
            Result.Success(books)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBookCount(): Result<Int> {
        return try {
            val count = bookDao.getBookCount()
            Result.Success(count)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getFavoriteBookCount(): Result<Int> {
        return try {
            val count = bookDao.getFavoriteBookCount()
            Result.Success(count)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun updateReadingProgress(
        bookId: String,
        progress: Float,
        chapterIndex: Int,
        positionInChapter: Float
    ): Result<Unit> {
        return try {
            bookDao.updateReadingProgress(
                bookId,
                progress.coerceIn(0f, 1f),
                chapterIndex,
                positionInChapter.coerceIn(0f, 1f),
                System.currentTimeMillis()
            )
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    /** Build SQL query with WHERE clause for server-side filtering using parameterized queries */
    private fun buildFilteredQuery(filter: LibraryFilter): Pair<String, Array<Any>> {
        val conditions = mutableListOf<String>()
        val args = mutableListOf<Any>()

        if (filter.query.isNotEmpty()) {
            val likeQuery = "%${filter.query}%"
            conditions.add("(title LIKE ? OR author LIKE ? OR tags LIKE ?)")
            args.add(likeQuery)
            args.add(likeQuery)
            args.add(likeQuery)
        }

        if (filter.favoritesOnly) {
            conditions.add("isFavorite = 1")
        }

        filter.readingStatus?.let { status ->
            when (status) {
                ReadingStatus.Unread -> conditions.add("readingProgress = 0")
                ReadingStatus.Reading -> conditions.add("readingProgress > 0 AND readingProgress < 1")
                ReadingStatus.Finished -> conditions.add("readingProgress >= 1")
            }
        }

        val orderBy = when (filter.sortBy) {
            SortBy.Title -> "title"
            SortBy.Author -> "author"
            SortBy.RecentlyRead -> "lastReadDate"
            SortBy.DateAdded -> "dateAdded"
            SortBy.Progress -> "readingProgress"
            SortBy.FileSize -> "fileSize"
            SortBy.Series -> "series"
        }

        val orderDirection = if (filter.sortOrder == SortOrder.Ascending) "ASC" else "DESC"

        val whereClause = if (conditions.isNotEmpty()) "WHERE " + conditions.joinToString(" AND ") else ""
        val sql = "SELECT * FROM books $whereClause ORDER BY $orderBy $orderDirection"
        return Pair(sql, args.toTypedArray())
    }

    /** Apply remaining in-memory filters that are complex to express in SQL */
    private fun applyInMemoryFilter(books: List<Book>, filter: LibraryFilter): List<Book> {
        return books.filter { book ->
            val matchesTags = filter.tags.isEmpty() || filter.tags.any { tag -> book.tags.contains(tag, ignoreCase = true) }
            val matchesAuthors = filter.authors.isEmpty() || filter.authors.any { author -> book.author.contains(author, ignoreCase = true) }
            val matchesSeries = filter.series.isEmpty() || filter.series.any { series -> book.series?.contains(series, ignoreCase = true) == true }
            matchesTags && matchesAuthors && matchesSeries
        }.sortedWith { a, b ->
            val comparator = when (filter.sortBy) {
                SortBy.Title -> compareValues(a.title, b.title)
                SortBy.Author -> compareValues(a.author, b.author)
                SortBy.RecentlyRead -> compareValues(b.lastReadDate, a.lastReadDate)
                SortBy.DateAdded -> compareValues(b.dateAdded, a.dateAdded)
                SortBy.Progress -> compareValues(a.readingProgress, b.readingProgress)
                SortBy.FileSize -> compareValues(a.fileSize, b.fileSize)
                SortBy.Series -> compareValues(a.series.orEmpty(), b.series.orEmpty())
            }
            if (filter.sortOrder == SortOrder.Ascending) comparator else -comparator
        }
    }
}

@Singleton
class AnnotationRepositoryImpl @Inject constructor(
    private val annotationDao: AnnotationDao
) : AnnotationRepository {

    override suspend fun getAnnotationsForBook(bookId: String): Result<List<Annotation>> {
        return try {
            val annotations = annotationDao.getAnnotationsForBook(bookId).first().map { it.toDomain() }
            Result.Success(annotations)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getAnnotationsForChapter(bookId: String, chapterId: String): Result<List<Annotation>> {
        return try {
            val annotations = annotationDao.getAnnotationsForChapter(bookId, chapterId).first().map { it.toDomain() }
            Result.Success(annotations)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun insertAnnotation(annotation: Annotation): Result<Unit> {
        return try {
            annotationDao.insertAnnotation(AnnotationEntity.fromDomain(annotation))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun insertAnnotations(annotations: List<Annotation>): Result<Unit> {
        return try {
            annotationDao.insertAnnotations(annotations.map { AnnotationEntity.fromDomain(it) })
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun updateAnnotation(annotation: Annotation): Result<Unit> {
        return try {
            annotationDao.updateAnnotation(AnnotationEntity.fromDomain(annotation.copy(updatedAt = kotlinx.datetime.LocalDateTime.now())))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteAnnotation(id: String): Result<Unit> {
        return try {
            annotationDao.deleteAnnotation(id)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteAnnotationsForBook(bookId: String): Result<Unit> {
        return try {
            annotationDao.deleteAnnotationsForBook(bookId)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteAnnotationsForChapter(bookId: String, chapterId: String): Result<Unit> {
        return try {
            annotationDao.deleteAnnotationsForChapter(bookId, chapterId)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override fun observeAnnotations(bookId: String): Flow<List<Annotation>> {
        return annotationDao.getAnnotationsForBook(bookId).map { it.map { it.toDomain() } }
    }

    override fun observeAnnotationsForChapter(bookId: String, chapterId: String): Flow<List<Annotation>> {
        return annotationDao.getAnnotationsForChapter(bookId, chapterId).map { it.map { it.toDomain() } }
    }

    override suspend fun getAnnotationCountForBook(bookId: String): Result<Int> {
        return try {
            val count = annotationDao.getAnnotationCountForBook(bookId)
            Result.Success(count)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }
}

@Singleton
class BookmarkRepositoryImpl @Inject constructor(
    private val bookmarkDao: BookmarkDao
) : BookmarkRepository {

    override suspend fun getBookmarksForBook(bookId: String): Result<List<Bookmark>> {
        return try {
            val bookmarks = bookmarkDao.getBookmarksForBook(bookId).first().map { it.toDomain() }
            Result.Success(bookmarks)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBookmarksForChapter(bookId: String, chapterId: String): Result<List<Bookmark>> {
        return try {
            val bookmarks = bookmarkDao.getBookmarksForChapter(bookId, chapterId).first().map { it.toDomain() }
            Result.Success(bookmarks)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun insertBookmark(bookmark: Bookmark): Result<Unit> {
        return try {
            bookmarkDao.insertBookmark(BookmarkEntity.fromDomain(bookmark))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun insertBookmarks(bookmarks: List<Bookmark>): Result<Unit> {
        return try {
            bookmarkDao.insertBookmarks(bookmarks.map { BookmarkEntity.fromDomain(it) })
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteBookmark(id: String): Result<Unit> {
        return try {
            bookmarkDao.deleteBookmark(id)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteBookmarksForBook(bookId: String): Result<Unit> {
        return try {
            bookmarkDao.deleteBookmarksForBook(bookId)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteBookmarksForChapter(bookId: String, chapterId: String): Result<Unit> {
        return try {
            bookmarkDao.deleteBookmarksForChapter(bookId, chapterId)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override fun observeBookmarks(bookId: String): Flow<List<Bookmark>> {
        return bookmarkDao.getBookmarksForBook(bookId).map { it.map { it.toDomain() } }
    }

    override fun observeBookmarksForChapter(bookId: String, chapterId: String): Flow<List<Bookmark>> {
        return bookmarkDao.getBookmarksForChapter(bookId, chapterId).map { it.map { it.toDomain() } }
    }

    override suspend fun getBookmarkCountForBook(bookId: String): Result<Int> {
        return try {
            val count = bookmarkDao.getBookmarkCountForBook(bookId)
            Result.Success(count)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }
}

@Singleton
class QuoteRepositoryImpl @Inject constructor(
    private val quoteDao: QuoteDao
) : QuoteRepository {

    override suspend fun getQuotesForBook(bookId: String): Result<List<Quote>> {
        return try {
            val quotes = quoteDao.getQuotesForBook(bookId).first().map { it.toDomain() }
            Result.Success(quotes)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getQuotesForChapter(bookId: String, chapterId: String): Result<List<Quote>> {
        return try {
            val quotes = quoteDao.getQuotesForChapter(bookId, chapterId).first().map { it.toDomain() }
            Result.Success(quotes)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getQuoteById(id: String): Result<Quote?> {
        return try {
            val quote = quoteDao.getQuoteById(id)?.toDomain()
            Result.Success(quote)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getFavoriteQuotesForBook(bookId: String): Result<List<Quote>> {
        return try {
            val quotes = quoteDao.getFavoriteQuotesForBook(bookId).first().map { it.toDomain() }
            Result.Success(quotes)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getQuotesByTag(tag: String): Result<List<Quote>> {
        return try {
            val quotes = quoteDao.getQuotesByTag(tag).first().map { it.toDomain() }
            Result.Success(quotes)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getAllFavoriteQuotes(): Result<List<Quote>> {
        return try {
            val quotes = quoteDao.getAllFavoriteQuotes().first().map { it.toDomain() }
            Result.Success(quotes)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getAllQuotesPaginated(limit: Int, offset: Int): Result<List<Quote>> {
        return try {
            val quotes = quoteDao.getAllQuotesPaginated(limit, offset).first().map { it.toDomain() }
            Result.Success(quotes)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun searchQuotes(query: String): Result<List<Quote>> {
        return try {
            val quotes = quoteDao.searchQuotes(query).first().map { it.toDomain() }
            Result.Success(quotes)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getBookIdsWithQuotes(): Result<List<String>> {
        return try {
            val bookIds = quoteDao.getBookIdsWithQuotes()
            Result.Success(bookIds)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun insertQuote(quote: Quote): Result<Unit> {
        return try {
            quoteDao.insertQuote(QuoteEntity.fromDomain(quote))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun insertQuotes(quotes: List<Quote>): Result<Unit> {
        return try {
            quoteDao.insertQuotes(quotes.map { QuoteEntity.fromDomain(it) })
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun updateQuote(quote: Quote): Result<Unit> {
        return try {
            quoteDao.updateQuote(QuoteEntity.fromDomain(quote.copy(updatedAt = kotlinx.datetime.LocalDateTime.now())))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteQuote(id: String): Result<Unit> {
        return try {
            quoteDao.deleteQuote(id)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteQuotesForBook(bookId: String): Result<Unit> {
        return try {
            quoteDao.deleteQuotesForBook(bookId)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteQuotesForChapter(bookId: String, chapterId: String): Result<Unit> {
        return try {
            quoteDao.deleteQuotesForChapter(bookId, chapterId)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getQuoteCountForBook(bookId: String): Result<Int> {
        return try {
            val count = quoteDao.getQuoteCountForBook(bookId)
            Result.Success(count)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getTotalQuoteCount(): Result<Int> {
        return try {
            val count = quoteDao.getTotalQuoteCount()
            Result.Success(count)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override fun observeQuotesForBook(bookId: String): Flow<List<Quote>> {
        return quoteDao.getQuotesForBook(bookId).map { it.map { it.toDomain() } }
    }

    override fun observeQuotesForChapter(bookId: String, chapterId: String): Flow<List<Quote>> {
        return quoteDao.getQuotesForChapter(bookId, chapterId).map { it.map { it.toDomain() } }
    }

    override fun observeFavoriteQuotesForBook(bookId: String): Flow<List<Quote>> {
        return quoteDao.getFavoriteQuotesForBook(bookId).map { it.map { it.toDomain() } }
    }

    override fun observeAllQuotes(): Flow<List<Quote>> {
        // Use a reasonable page size instead of Int.MAX_VALUE to avoid loading all quotes at once
        return quoteDao.observeAllQuotesPaginated(100, 0).map { it.map { it.toDomain() } }
    }

    override fun observeAllQuotesPaginated(limit: Int, offset: Int): Flow<List<Quote>> {
        return quoteDao.observeAllQuotesPaginated(limit, offset).map { it.map { it.toDomain() } }
    }

    override fun observeQuotesByTag(tag: String): Flow<List<Quote>> {
        return quoteDao.getQuotesByTag(tag).map { it.map { it.toDomain() } }
    }
}