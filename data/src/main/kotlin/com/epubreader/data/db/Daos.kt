package com.epubreader.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Update
import androidx.sqlite.db.SimpleSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY lastReadDate DESC")
    fun getAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id")
    fun getBookById(id: String): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' ORDER BY lastReadDate DESC")
    fun searchBooks(query: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE isFavorite = 1 ORDER BY lastReadDate DESC")
    fun getFavoriteBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE :tag IN (SELECT value FROM json_each(tags)) ORDER BY lastReadDate DESC")
    fun getBooksByTag(tag: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE author = :author ORDER BY lastReadDate DESC")
    fun getBooksByAuthor(author: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE series = :series ORDER BY seriesIndex ASC")
    fun getBooksBySeries(series: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE readingProgress > 0 AND readingProgress < 1 ORDER BY lastReadDate DESC LIMIT :limit")
    fun getRecentBooks(limit: Int): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE readingProgress = 0 ORDER BY dateAdded DESC LIMIT :limit")
    fun getUnreadBooks(limit: Int): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE readingProgress >= 1 ORDER BY lastReadDate DESC LIMIT :limit")
    fun getFinishedBooks(limit: Int): Flow<List<BookEntity>>

    // Pagination support
    @Query("SELECT * FROM books ORDER BY lastReadDate DESC LIMIT :limit OFFSET :offset")
    fun getBooksPaginated(limit: Int, offset: Int): Flow<List<BookEntity>>

    /** Filter books at SQL level for better performance with large libraries */
    @RawQuery
    fun getAllBooksFiltered(query: SimpleSQLiteQuery): Flow<List<BookEntity>>

    @RawQuery
    fun getBooksRaw(query: SimpleSQLiteQuery): Flow<List<BookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Update
    suspend fun updateBook(book: BookEntity)

    @Update
    suspend fun updateBooks(books: List<BookEntity>)

    @Delete
    suspend fun deleteBook(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteBookById(id: String)

    @Transaction
    suspend fun deleteBookWithRelations(id: String) {
        deleteBookById(id)
        // Foreign key cascade will handle annotations and bookmarks
    }

    @Query("DELETE FROM books")
    suspend fun deleteAllBooks()

    @Query("SELECT * FROM books WHERE id IN (:ids)")
    suspend fun getBooksByIds(ids: List<String>): List<BookEntity>

    @Query("SELECT COUNT(*) FROM books")
    suspend fun getBookCount(): Int

    @Query("SELECT COUNT(*) FROM books WHERE isFavorite = 1")
    suspend fun getFavoriteBookCount(): Int

    // Progress update without full object
    @Query("UPDATE books SET readingProgress = :progress, currentChapterIndex = :chapterIndex, currentPositionInChapter = :positionInChapter, lastReadDate = :lastReadDate WHERE id = :id")
    suspend fun updateReadingProgress(
        id: String,
        progress: Float,
        chapterIndex: Int,
        positionInChapter: Float,
        lastReadDate: Long // Stored as epoch millis for simplicity
    )
}

@Dao
interface AnnotationDao {
    @Query("SELECT * FROM annotations WHERE bookId = :bookId ORDER BY chapterIndex ASC, startOffset ASC")
    fun getAnnotationsForBook(bookId: String): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE bookId = :bookId AND chapterId = :chapterId ORDER BY startOffset ASC")
    fun getAnnotationsForChapter(bookId: String, chapterId: String): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE id = :id")
    suspend fun getAnnotationById(id: String): AnnotationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnotation(annotation: AnnotationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnotations(annotations: List<AnnotationEntity>)

    @Update
    suspend fun updateAnnotation(annotation: AnnotationEntity)

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun deleteAnnotation(id: String)

    @Query("DELETE FROM annotations WHERE bookId = :bookId")
    suspend fun deleteAnnotationsForBook(bookId: String)

    @Query("DELETE FROM annotations WHERE bookId = :bookId AND chapterId = :chapterId")
    suspend fun deleteAnnotationsForChapter(bookId: String, chapterId: String)

    @Query("SELECT COUNT(*) FROM annotations WHERE bookId = :bookId")
    suspend fun getAnnotationCountForBook(bookId: String): Int
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun getBookmarksForBook(bookId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId AND chapterId = :chapterId ORDER BY createdAt DESC")
    fun getBookmarksForChapter(bookId: String, chapterId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE id = :id")
    suspend fun getBookmarkById(id: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId")
    suspend fun deleteBookmarksForBook(bookId: String)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId AND chapterId = :chapterId")
    suspend fun deleteBookmarksForChapter(bookId: String, chapterId: String)

    @Query("SELECT COUNT(*) FROM bookmarks WHERE bookId = :bookId")
    suspend fun getBookmarkCountForBook(bookId: String): Int
}

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun getQuotesForBook(bookId: String): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE bookId = :bookId AND chapterId = :chapterId ORDER BY startOffset ASC")
    fun getQuotesForChapter(bookId: String, chapterId: String): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE id = :id")
    suspend fun getQuoteById(id: String): QuoteEntity?

    @Query("SELECT * FROM quotes WHERE bookId = :bookId AND isFavorite = 1 ORDER BY createdAt DESC")
    fun getFavoriteQuotesForBook(bookId: String): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE :tag IN (SELECT value FROM json_each(tags)) ORDER BY createdAt DESC")
    fun getQuotesByTag(tag: String): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun getAllFavoriteQuotes(): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
    fun getAllQuotesPaginated(limit: Int, offset: Int): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
    fun observeAllQuotesPaginated(limit: Int, offset: Int): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE selectedText LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchQuotes(query: String): Flow<List<QuoteEntity>>

    @Query("SELECT DISTINCT bookId FROM quotes ORDER BY createdAt DESC")
    suspend fun getBookIdsWithQuotes(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuote(quote: QuoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotes(quotes: List<QuoteEntity>)

    @Update
    suspend fun updateQuote(quote: QuoteEntity)

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteQuote(id: String)

    @Query("DELETE FROM quotes WHERE bookId = :bookId")
    suspend fun deleteQuotesForBook(bookId: String)

    @Query("DELETE FROM quotes WHERE bookId = :bookId AND chapterId = :chapterId")
    suspend fun deleteQuotesForChapter(bookId: String, chapterId: String)

    @Query("SELECT COUNT(*) FROM quotes WHERE bookId = :bookId")
    suspend fun getQuoteCountForBook(bookId: String): Int

    @Query("SELECT COUNT(*) FROM quotes")
    suspend fun getTotalQuoteCount(): Int
}

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE key = :key")
    suspend fun getSetting(key: String): String?

    @Query("SELECT * FROM settings WHERE key IN (:keys)")
    suspend fun getSettings(keys: List<String>): List<SettingsEntity>

    @Query("SELECT key, value FROM settings")
    fun getAllSettings(): Flow<List<SettingsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetting(setting: SettingsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: List<SettingsEntity>)

    @Query("DELETE FROM settings WHERE key = :key")
    suspend fun deleteSetting(key: String)

    @Query("DELETE FROM settings")
    suspend fun deleteAllSettings()
}