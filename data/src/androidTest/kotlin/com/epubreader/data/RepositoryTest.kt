package com.epubreader.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import com.epubreader.data.db.AppDatabase
import com.epubreader.data.repository.RepositoryImpl
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RepositoryImpl

    @Before
    fun setup() {
        val context: Context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RepositoryImpl(database.daos)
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
    fun `getAllBooks delegates to DAO`() = runBlocking {
        val book1 = createTestBook("book-1")
        val book2 = createTestBook("book-2")
        database.daos.bookDao.insertBook(book1)
        database.daos.bookDao.insertBook(book2)

        val result = repository.getAllBooks(LibraryFilter())
        assertTrue(result.isSuccess)
        assertEquals(2, result.value?.size)
    }

    @Test
    fun `getBookById delegates to DAO`() = runBlocking {
        val book = createTestBook()
        database.daos.bookDao.insertBook(book)

        val result = repository.getBookById(book.id)
        assertTrue(result.isSuccess)
        assertNotNull(result.value)
        assertEquals(book.id, result.value?.id)
    }

    @Test
    fun `insertBook delegates to DAO`() = runBlocking {
        val book = createTestBook()

        val result = repository.insertBook(book)
        assertTrue(result.isSuccess)

        val getResult = repository.getBookById(book.id)
        assertTrue(getResult.isSuccess)
        assertEquals(book.title, getResult.value?.title)
    }

    @Test
    fun `updateBook delegates to DAO`() = runBlocking {
        val book = createTestBook()
        database.daos.bookDao.insertBook(book)

        val updatedBook = book.copy(title = "Updated Title", isFavorite = true)
        val result = repository.updateBook(updatedBook)
        assertTrue(result.isSuccess)

        val getResult = repository.getBookById(book.id)
        assertTrue(getResult.isSuccess)
        assertEquals("Updated Title", getResult.value?.title)
        assertTrue(getResult.value?.isFavorite == true)
    }

    @Test
    fun `deleteBook delegates to DAO`() = runBlocking {
        val book = createTestBook()
        database.daos.bookDao.insertBook(book)

        val result = repository.deleteBook(book.id)
        assertTrue(result.isSuccess)

        val getResult = repository.getBookById(book.id)
        assertTrue(getResult.isSuccess)
        assertNull(getResult.value)
    }

    @Test
    fun `searchBooks delegates to DAO`() = runBlocking {
        val book1 = createTestBook("book-1").copy(title = "The Great Gatsby", author = "F. Scott Fitzgerald")
        val book2 = createTestBook("book-2").copy(title = "1984", author = "George Orwell")
        database.daos.bookDao.insertBook(book1)
        database.daos.bookDao.insertBook(book2)

        val result = repository.searchBooks("orwell")
        assertTrue(result.isSuccess)
        assertEquals(1, result.value?.size)
        assertEquals("1984", result.value?.first()?.title)
    }
}