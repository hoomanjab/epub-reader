package com.epubreader.app

import com.epubreader.core.domain.*
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class BookEntityTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `Book to JSON and back preserves all fields`() {
        val originalBook = Book(
            id = "test-id-123",
            filePath = "/storage/books/test.epub",
            fileName = "test.epub",
            title = "Test Book",
            author = "Test Author",
            coverImagePath = "/storage/covers/test.jpg",
            language = "en",
            publisher = "Test Publisher",
            publicationDate = "2023-01-15",
            description = "A test book description",
            isbn = "978-1234567890",
            tags = listOf("fiction", "sci-fi"),
            series = "Test Series",
            seriesIndex = 1.0,
            fileSize = 1024000,
            pageCount = 300,
            readingProgress = 0.5f,
            currentChapterIndex = 5,
            currentPositionInChapter = 0.3f,
            lastReadDate = LocalDateTime.parse("2024-01-15T10:30:00"),
            dateAdded = LocalDateTime.parse("2023-06-01T12:00:00"),
            isFavorite = true,
            readingSettings = ReadingSettings(
                fontFamily = "Roboto",
                fontSize = 20,
                theme = ReadingTheme.Dark
            )
        )

        // Serialize to JSON
        val jsonString = json.encodeToString(originalBook)

        // Deserialize from JSON
        val decodedBook = json.decodeFromString<Book>(jsonString)

        // Verify all fields
        assertEquals(originalBook.id, decodedBook.id)
        assertEquals(originalBook.filePath, decodedBook.filePath)
        assertEquals(originalBook.fileName, decodedBook.fileName)
        assertEquals(originalBook.title, decodedBook.title)
        assertEquals(originalBook.author, decodedBook.author)
        assertEquals(originalBook.coverImagePath, decodedBook.coverImagePath)
        assertEquals(originalBook.language, decodedBook.language)
        assertEquals(originalBook.publisher, decodedBook.publisher)
        assertEquals(originalBook.publicationDate, decodedBook.publicationDate)
        assertEquals(originalBook.description, decodedBook.description)
        assertEquals(originalBook.isbn, decodedBook.isbn)
        assertEquals(originalBook.tags, decodedBook.tags)
        assertEquals(originalBook.series, decodedBook.series)
        assertEquals(originalBook.seriesIndex, decodedBook.seriesIndex)
        assertEquals(originalBook.fileSize, decodedBook.fileSize)
        assertEquals(originalBook.pageCount, decodedBook.pageCount)
        assertEquals(originalBook.readingProgress, decodedBook.readingProgress, 0.001f)
        assertEquals(originalBook.currentChapterIndex, decodedBook.currentChapterIndex)
        assertEquals(originalBook.currentPositionInChapter, decodedBook.currentPositionInChapter, 0.001f)
        assertEquals(originalBook.lastReadDate, decodedBook.lastReadDate)
        assertEquals(originalBook.dateAdded, decodedBook.dateAdded)
        assertEquals(originalBook.isFavorite, decodedBook.isFavorite)
        assertEquals(originalBook.readingSettings.fontFamily, decodedBook.readingSettings.fontFamily)
        assertEquals(originalBook.readingSettings.fontSize, decodedBook.readingSettings.fontSize)
        assertEquals(originalBook.readingSettings.theme, decodedBook.readingSettings.theme)
    }

    @Test
    fun `Book with default values serializes correctly`() {
        val book = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Default Book"
        )

        val jsonString = json.encodeToString(book)
        val decoded = json.decodeFromString<Book>(jsonString)

        assertEquals(book.id, decoded.id)
        assertEquals("Unknown Author", decoded.author)
        assertEquals("en", decoded.language)
        assertEquals(emptyList(), decoded.tags)
        assertEquals(0L, decoded.fileSize)
        assertEquals(0, decoded.pageCount)
        assertEquals(0f, decoded.readingProgress, 0.001f)
        assertEquals(0, decoded.currentChapterIndex)
        assertEquals(0f, decoded.currentPositionInChapter, 0.001f)
        assertFalse(decoded.isFavorite)
        assertEquals(ReadingSettings(), decoded.readingSettings)
    }

    @Test
    fun `copyWithProgress creates new book with updated progress`() {
        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            currentChapterIndex = 2,
            currentPositionInChapter = 0.2f,
            readingProgress = 0.1f
        )

        val updated = original.copyWithProgress(5, 0.6f, 0.45f)

        assertEquals(5, updated.currentChapterIndex)
        assertEquals(0.6f, updated.currentPositionInChapter, 0.001f)
        assertEquals(0.45f, updated.readingProgress, 0.001f)
        assertNotEquals(original.lastReadDate, updated.lastReadDate)
        assertEquals(original.id, updated.id)
        assertEquals(original.title, updated.title)
    }

    @Test
    fun `copyWithFavorite toggles favorite status`() {
        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            isFavorite = false
        )

        val updated = original.copyWithFavorite(true)

        assertTrue(updated.isFavorite)
        assertEquals(original.id, updated.id)
        assertEquals(original.title, updated.title)
    }

    @Test
    fun `copyWithTags updates tags list`() {
        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            tags = listOf("fiction")
        )

        val updated = original.copyWithTags(listOf("fiction", "sci-fi", "fantasy"))

        assertEquals(3, updated.tags.size)
        assertTrue(updated.tags.contains("fantasy"))
    }

    @Test
    fun `copyWithSeries updates series info`() {
        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            series = null,
            seriesIndex = null
        )

        val updated = original.copyWithSeries("Test Series", 2.0)

        assertEquals("Test Series", updated.series)
        assertEquals(2.0, updated.seriesIndex)
    }

    @Test
    fun `copyWithReadingSettings updates reading settings`() {
        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            readingSettings = ReadingSettings()
        )

        val newSettings = ReadingSettings(fontSize = 24, theme = ReadingTheme.Sepia)
        val updated = original.copyWithReadingSettings(newSettings)

        assertEquals(24, updated.readingSettings.fontSize)
        assertEquals(ReadingTheme.Sepia, updated.readingSettings.theme)
    }

    @Test
    fun `isReading returns true for in-progress books`() {
        val book = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            readingProgress = 0.5f
        )

        assertTrue(book.isReading)
        assertFalse(book.isFinished)
        assertFalse(book.isUnread)
    }

    @Test
    fun `isFinished returns true for completed books`() {
        val book = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            readingProgress = 1.0f
        )

        assertTrue(book.isFinished)
        assertFalse(book.isReading)
        assertFalse(book.isUnread)
    }

    @Test
    fun `isUnread returns true for new books`() {
        val book = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            readingProgress = 0.0f
        )

        assertTrue(book.isUnread)
        assertFalse(book.isReading)
        assertFalse(book.isFinished)
    }

    @Test
    fun `progressPercentage returns correct percentage`() {
        val book = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            readingProgress = 0.75f
        )

        assertEquals(75, book.progressPercentage)
    }
}