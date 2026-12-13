package com.epubreader.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import com.epubreader.data.db.AppDatabase
import com.epubreader.data.db.Daos
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var database: AppDatabase
    private lateinit var daos: Daos

    @Before
    fun setup() {
        val context: Context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        daos = database.daos
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun createTestBook(id: String = "test-book-1"): Book {
        return Book(
            id = id,
            filePath = "/storage/books/$id.epub",
            fileName = "$id.epub",
            title = "Test Book",
            author = "Test Author",
            coverImagePath = "/storage/covers/$id.jpg",
            language = "en",
            publisher = "Test Publisher",
            publicationDate = "2023-01-01",
            description = "Test Description",
            isbn = "978-1234567890",
            tags = listOf("test", "fiction"),
            series = "Test Series",
            seriesIndex = 1.0,
            fileSize = 1024000,
            pageCount = 300,
            readingProgress = 0.5f,
            currentChapterIndex = 5,
            currentPositionInChapter = 0.3f,
            lastReadDate = LocalDateTime.now(),
            dateAdded = LocalDateTime.now(),
            isFavorite = false,
            readingSettings = ReadingSettings(),
            annotations = emptyList(),
            bookmarks = emptyList()
        )
    }

    @Test
    fun `insertAndGetBook`() = runBlocking {
        val book = createTestBook()
        val insertResult = daos.bookDao.insertBook(book)
        assertTrue(insertResult.isSuccess)

        val getResult = daos.bookDao.getBookById(book.id)
        assertTrue(getResult.isSuccess)
        assertNotNull(getResult.value)
        assertEquals(book.id, getResult.value?.id)
        assertEquals(book.title, getResult.value?.title)
        assertEquals(book.author, getResult.value?.author)
    }

    @Test
    fun `getAllBooks`() = runBlocking {
        val book1 = createTestBook("book-1")
        val book2 = createTestBook("book-2")
        val book3 = createTestBook("book-3")

        daos.bookDao.insertBook(book1)
        daos.bookDao.insertBook(book2)
        daos.bookDao.insertBook(book3)

        val result = daos.bookDao.getAllBooks()
        assertTrue(result.isSuccess)
        assertEquals(3, result.value?.size)
    }

    @Test
    fun `getBooksWithFilter`() = runBlocking {
        val book1 = createTestBook("book-1").copy(title = "The Great Gatsby", author = "F. Scott Fitzgerald", tags = listOf("classic"))
        val book2 = createTestBook("book-2").copy(title = "1984", author = "George Orwell", tags = listOf("dystopian"))
        val book3 = createTestBook("book-3").copy(title = "Dune", author = "Frank Herbert", tags = listOf("sci-fi"))

        daos.bookDao.insertBook(book1)
        daos.bookDao.insertBook(book2)
        daos.bookDao.insertBook(book3)

        // Filter by query
        val queryFilter = LibraryFilter(query = "gatsby")
        var result = daos.bookDao.getBooksWithFilter(queryFilter)
        assertTrue(result.isSuccess)
        assertEquals(1, result.value?.size)
        assertEquals("The Great Gatsby", result.value?.first()?.title)

        // Filter by tags
        val tagFilter = LibraryFilter(tags = listOf("sci-fi"))
        result = daos.bookDao.getBooksWithFilter(tagFilter)
        assertTrue(result.isSuccess)
        assertEquals(1, result.value?.size)
        assertEquals("Dune", result.value?.first()?.title)

        // Filter by favorites
        val favoriteBook = createTestBook("fav-1").copy(isFavorite = true)
        daos.bookDao.insertBook(favoriteBook)

        val favFilter = LibraryFilter(favoritesOnly = true)
        result = daos.bookDao.getBooksWithFilter(favFilter)
        assertTrue(result.isSuccess)
        assertEquals(1, result.value?.size)
        assertTrue(result.value?.first()?.isFavorite == true)
    }

    @Test
    fun `updateBook`() = runBlocking {
        val book = createTestBook()
        daos.bookDao.insertBook(book)

        val updatedBook = book.copy(
            title = "Updated Title",
            readingProgress = 0.75f,
            isFavorite = true
        )
        val updateResult = daos.bookDao.updateBook(updatedBook)
        assertTrue(updateResult.isSuccess)

        val getResult = daos.bookDao.getBookById(book.id)
        assertTrue(getResult.isSuccess)
        assertEquals("Updated Title", getResult.value?.title)
        assertEquals(0.75f, getResult.value?.readingProgress, 0.001f)
        assertTrue(getResult.value?.isFavorite == true)
    }

    @Test
    fun `deleteBook`() = runBlocking {
        val book = createTestBook()
        daos.bookDao.insertBook(book)

        val deleteResult = daos.bookDao.deleteBook(book.id)
        assertTrue(deleteResult.isSuccess)

        val getResult = daos.bookDao.getBookById(book.id)
        assertTrue(getResult.isSuccess)
        assertNull(getResult.value)
    }

    @Test
    fun `searchBooks`() = runBlocking {
        val book1 = createTestBook("book-1").copy(title = "The Great Gatsby", author = "F. Scott Fitzgerald")
        val book2 = createTestBook("book-2").copy(title = "1984", author = "George Orwell")
        val book3 = createTestBook("book-3").copy(title = "Animal Farm", author = "George Orwell")

        daos.bookDao.insertBook(book1)
        daos.bookDao.insertBook(book2)
        daos.bookDao.insertBook(book3)

        val result = daos.bookDao.searchBooks("orwell")
        assertTrue(result.isSuccess)
        assertEquals(2, result.value?.size)
        assertTrue(result.value?.all { it.author.contains("Orwell", ignoreCase = true) } == true)
    }

    @Test
    fun `getFavoriteBooks`() = runBlocking {
        val book1 = createTestBook("book-1").copy(isFavorite = true)
        val book2 = createTestBook("book-2").copy(isFavorite = false)
        val book3 = createTestBook("book-3").copy(isFavorite = true)

        daos.bookDao.insertBook(book1)
        daos.bookDao.insertBook(book2)
        daos.bookDao.insertBook(book3)

        val result = daos.bookDao.getFavoriteBooks()
        assertTrue(result.isSuccess)
        assertEquals(2, result.value?.size)
        assertTrue(result.value?.all { it.isFavorite } == true)
    }

    @Test
    fun `getRecentBooks`() = runBlocking {
        val book1 = createTestBook("book-1").copy(lastReadDate = LocalDateTime.now().minusDays(2))
        val book2 = createTestBook("book-2").copy(lastReadDate = LocalDateTime.now().minusDays(5))
        val book3 = createTestBook("book-3").copy(lastReadDate = LocalDateTime.now().minusDays(1))

        daos.bookDao.insertBook(book1)
        daos.bookDao.insertBook(book2)
        daos.bookDao.insertBook(book3)

        val result = daos.bookDao.getRecentBooks(limit = 2)
        assertTrue(result.isSuccess)
        assertEquals(2, result.value?.size)
        // Should be ordered by lastReadDate descending
        assertTrue(result.value!![0].lastReadDate >= result.value!![1].lastReadDate)
    }

    @Test
    fun `annotation CRUD`() = runBlocking {
        val annotation = Annotation(
            bookId = "book-1",
            chapterId = "ch1",
            chapterIndex = 1,
            startOffset = 100,
            endOffset = 200,
            selectedText = "Selected text",
            note = "My note",
            color = AnnotationColor.Yellow
        )

        // Insert
        val insertResult = daos.annotationDao.insertAnnotation(annotation)
        assertTrue(insertResult.isSuccess)
        val insertedId = insertResult.value!![0].toLong()

        // Get by book
        val getResult = daos.annotationDao.getAnnotationsForBook("book-1")
        assertTrue(getResult.isSuccess)
        assertEquals(1, getResult.value?.size)
        assertEquals(annotation.selectedText, getResult.value?.first()?.selectedText)
        assertEquals(annotation.note, getResult.value?.first()?.note)

        // Delete
        val deleteResult = daos.annotationDao.deleteAnnotation(insertedId)
        assertTrue(deleteResult.isSuccess)

        val getAfterDelete = daos.annotationDao.getAnnotationsForBook("book-1")
        assertTrue(getAfterDelete.isSuccess)
        assertEquals(0, getAfterDelete.value?.size)
    }

    @Test
    fun `bookmark CRUD`() = runBlocking {
        val bookmark = Bookmark(
            bookId = "book-1",
            chapterId = "ch1",
            chapterIndex = 1,
            positionInChapter = 0.5f,
            title = "Chapter 1"
        )

        // Insert
        val insertResult = daos.bookmarkDao.insertBookmark(bookmark)
        assertTrue(insertResult.isSuccess)
        val insertedId = insertResult.value!![0].toLong()

        // Get by book
        val getResult = daos.bookmarkDao.getBookmarksForBook("book-1")
        assertTrue(getResult.isSuccess)
        assertEquals(1, getResult.value?.size)
        assertEquals(bookmark.title, getResult.value?.first()?.title)

        // Delete
        val deleteResult = daos.bookmarkDao.deleteBookmark(insertedId)
        assertTrue(deleteResult.isSuccess)

        val getAfterDelete = daos.bookmarkDao.getBookmarksForBook("book-1")
        assertTrue(getAfterDelete.isSuccess)
        assertEquals(0, getAfterDelete.value?.size)
    }

    @Test
    fun `readingProgress CRUD`() = runBlocking {
        val progress = ReadingProgress(
            bookId = "book-1",
            chapterIndex = 5,
            positionInChapter = 0.75f,
            totalProgress = 0.45f,
            lastReadDate = LocalDateTime.now()
        )

        // Insert/Update
        val insertResult = daos.readingProgressDao.upsertReadingProgress(progress)
        assertTrue(insertResult.isSuccess)

        // Get
        val getResult = daos.readingProgressDao.getReadingProgress("book-1")
        assertTrue(getResult.isSuccess)
        assertNotNull(getResult.value)
        assertEquals(progress.chapterIndex, getResult.value?.chapterIndex)
        assertEquals(progress.positionInChapter, getResult.value?.positionInChapter, 0.001f)
        assertEquals(progress.totalProgress, getResult.value?.totalProgress, 0.001f)
    }

    @Test
    fun `librarySettings CRUD`() = runBlocking {
        val settings = LibrarySettings(
            defaultSortBy = SortBy.Author,
            defaultSortOrder = SortOrder.Ascending,
            showCoverThumbnails = false,
            gridColumnsPortrait = 3,
            gridColumnsLandscape = 5
        )

        val insertResult = daos.librarySettingsDao.insertLibrarySettings(settings)
        assertTrue(insertResult.isSuccess)

        val getResult = daos.librarySettingsDao.getLibrarySettings()
        assertTrue(getResult.isSuccess)
        assertNotNull(getResult.value)
        assertEquals(settings.defaultSortBy, getResult.value?.defaultSortBy)
        assertEquals(settings.defaultSortOrder, getResult.value?.defaultSortOrder)
        assertEquals(settings.showCoverThumbnails, getResult.value?.showCoverThumbnails)
        assertEquals(settings.gridColumnsPortrait, getResult.value?.gridColumnsPortrait)
    }
}