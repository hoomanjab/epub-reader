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
            ),
            annotations = listOf(
                Annotation(
                    id = "ann-1",
                    bookId = "test-id-123",
                    chapterId = "ch1",
                    chapterIndex = 1,
                    startOffset = 100,
                    endOffset = 200,
                    selectedText = "Selected text",
                    note = "My note",
                    color = AnnotationColor.Yellow
                )
            ),
            bookmarks = listOf(
                Bookmark(
                    id = "bm-1",
                    bookId = "test-id-123",
                    chapterId = "ch1",
                    chapterIndex = 1,
                    positionInChapter = 0.5f,
                    title = "Chapter 1 Bookmark"
                )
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
        assertEquals(originalBook.annotations.size, decodedBook.annotations.size)
        assertEquals(originalBook.bookmarks.size, decodedBook.bookmarks.size)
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
        assertEquals(emptyList(), decoded.annotations)
        assertEquals(emptyList(), decoded.bookmarks)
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
    fun `copyWithAnnotation adds annotation to list`() {
        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            annotations = emptyList()
        )

        val annotation = Annotation(
            bookId = original.id,
            chapterId = "ch1",
            chapterIndex = 1,
            startOffset = 0,
            endOffset = 10,
            selectedText = "Test"
        )

        val updated = original.copyWithAnnotation(annotation)

        assertEquals(1, updated.annotations.size)
        assertEquals(annotation.id, updated.annotations[0].id)
    }

    @Test
    fun `copyWithBookmark adds bookmark to list`() {
        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            bookmarks = emptyList()
        )

        val bookmark = Bookmark(
            bookId = original.id,
            chapterId = "ch1",
            chapterIndex = 1,
            positionInChapter = 0.5f
        )

        val updated = original.copyWithBookmark(bookmark)

        assertEquals(1, updated.bookmarks.size)
        assertEquals(bookmark.id, updated.bookmarks[0].id)
    }

    @Test
    fun `removeBookmark filters out bookmark by id`() {
        val bookmark1 = Bookmark(
            id = "bm-1",
            bookId = "book-1",
            chapterId = "ch1",
            chapterIndex = 1,
            positionInChapter = 0.5f
        )
        val bookmark2 = Bookmark(
            id = "bm-2",
            bookId = "book-1",
            chapterId = "ch2",
            chapterIndex = 2,
            positionInChapter = 0.3f
        )

        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            bookmarks = listOf(bookmark1, bookmark2)
        )

        val updated = original.removeBookmark("bm-1")

        assertEquals(1, updated.bookmarks.size)
        assertEquals("bm-2", updated.bookmarks[0].id)
    }

    @Test
    fun `removeAnnotation filters out annotation by id`() {
        val annotation1 = Annotation(
            id = "ann-1",
            bookId = "book-1",
            chapterId = "ch1",
            chapterIndex = 1,
            startOffset = 0,
            endOffset = 10,
            selectedText = "Test 1"
        )
        val annotation2 = Annotation(
            id = "ann-2",
            bookId = "book-1",
            chapterId = "ch2",
            chapterIndex = 2,
            startOffset = 0,
            endOffset = 10,
            selectedText = "Test 2"
        )

        val original = Book(
            filePath = "/test.epub",
            fileName = "test.epub",
            title = "Test",
            annotations = listOf(annotation1, annotation2)
        )

        val updated = original.removeAnnotation("ann-1")

        assertEquals(1, updated.annotations.size)
        assertEquals("ann-2", updated.annotations[0].id)
    }
}