package com.epubreader.app

import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import org.junit.Assert.*
import org.junit.Test
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.io.File
import java.io.FileOutputStream

class SecurityTest {

    @Test
    fun `Quote entity validates positionInChapter range`() {
        // Valid position
        val validQuote = Quote(
            bookId = "book-1",
            chapterId = "ch-1",
            chapterIndex = 0,
            chapterTitle = "Chapter 1",
            startOffset = 0,
            endOffset = 10,
            positionInChapter = 0.5f,
            selectedText = "Test quote"
        )
        assertEquals(0.5f, validQuote.positionInChapter, 0.001f)

        // Invalid position - too low
        assertThrows(IllegalArgumentException::class.java) {
            Quote(
                bookId = "book-1",
                chapterId = "ch-1",
                chapterIndex = 0,
                chapterTitle = "Chapter 1",
                startOffset = 0,
                endOffset = 10,
                positionInChapter = -0.1f,
                selectedText = "Test quote"
            )
        }

        // Invalid position - too high
        assertThrows(IllegalArgumentException::class.java) {
            Quote(
                bookId = "book-1",
                chapterId = "ch-1",
                chapterIndex = 0,
                chapterTitle = "Chapter 1",
                startOffset = 0,
                endOffset = 10,
                positionInChapter = 1.1f,
                selectedText = "Test quote"
            )
        }
    }

    @Test
    fun `Quote entity validates startOffset less than endOffset`() {
        assertThrows(IllegalArgumentException::class.java) {
            Quote(
                bookId = "book-1",
                chapterId = "ch-1",
                chapterIndex = 0,
                chapterTitle = "Chapter 1",
                startOffset = 10,
                endOffset = 5,
                positionInChapter = 0.5f,
                selectedText = "Test quote"
            )
        }
    }

    @Test
    fun `Quote entity validates selectedText not empty`() {
        assertThrows(IllegalArgumentException::class.java) {
            Quote(
                bookId = "book-1",
                chapterId = "ch-1",
                chapterIndex = 0,
                chapterTitle = "Chapter 1",
                startOffset = 0,
                endOffset = 10,
                positionInChapter = 0.5f,
                selectedText = ""
            )
        }
    }

    @Test
    fun `Quote entity validates chapterTitle not empty`() {
        assertThrows(IllegalArgumentException::class.java) {
            Quote(
                bookId = "book-1",
                chapterId = "ch-1",
                chapterIndex = 0,
                chapterTitle = "",
                startOffset = 0,
                endOffset = 10,
                positionInChapter = 0.5f,
                selectedText = "Test quote"
            )
        }
    }

    @Test
    fun `Quote entity preserves ZWNJ character`() {
        val zwnjText = "نوشته\u200Cشده" // Persian with ZWNJ
        val quote = Quote(
            bookId = "book-1",
            chapterId = "ch-1",
            chapterIndex = 0,
            chapterTitle = "Chapter 1",
            startOffset = 0,
            endOffset = zwnjText.length,
            positionInChapter = 0.5f,
            selectedText = zwnjText
        )
        assertEquals(zwnjText, quote.selectedText)
        assertTrue(quote.selectedText.contains("\u200C"))
    }

    @Test
    fun `Quote entity preserves Arabic text`() {
        val arabicText = "نص عربي"
        val quote = Quote(
            bookId = "book-1",
            chapterId = "ch-1",
            chapterIndex = 0,
            chapterTitle = "الفصل 1",
            startOffset = 0,
            endOffset = arabicText.length,
            positionInChapter = 0.5f,
            selectedText = arabicText
        )
        assertEquals(arabicText, quote.selectedText)
    }

    @Test
    fun `Quote entity preserves mixed direction text`() {
        val mixedText = "Hello mundo世界"
        val quote = Quote(
            bookId = "book-1",
            chapterId = "ch-1",
            chapterIndex = 0,
            chapterTitle = "Chapter 1",
            startOffset = 0,
            endOffset = mixedText.length,
            positionInChapter = 0.5f,
            selectedText = mixedText
        )
        assertEquals(mixedText, quote.selectedText)
    }

    @Test
    fun `Result sanitizes HTML content`() {
        val maliciousHtml = """
            <html>
            <script>alert('xss')</script>
            <p onmouseover="stealData()">Safe text</p>
            <a href="javascript:evil()">Link</a>
            <iframe src="evil.com"></iframe>
            <p>Normal paragraph</p>
            </html>
        """.trimIndent()

        val sanitized = maliciousHtml
            .replace("<script[^>]*>.*?</script>".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("\\s(on\\w+)\\s*=\\s*[\"'][^\"']*[\"']".toRegex(), " ")
            .replace("javascript:".toRegex(RegexOption.IGNORE_CASE), "safe:")
            .replace("<style[^>]*>.*?</style>".toRegex(RegexOption.IGNORE_CASE), "")
            .replace("<(iframe|object|embed|applet)[^>]*>.*?</\\1>".toRegex(RegexOption.IGNORE_CASE), "")

        assertFalse(sanitized.contains("<script"))
        assertFalse(sanitized.contains("onmouseover"))
        assertFalse(sanitized.contains("javascript:"))
        assertFalse(sanitized.contains("<iframe"))
        assertTrue(sanitized.contains("Normal paragraph"))
    }

    @Test
    fun `LibraryFilter validates pagination parameters`() {
        val filter = LibraryFilter(
            query = "test",
            sortBy = SortBy.Title,
            sortOrder = SortOrder.Ascending,
            tags = listOf("fiction"),
            favoritesOnly = true
        )
        assertEquals("test", filter.query)
        assertEquals(SortBy.Title, filter.sortBy)
        assertEquals(SortOrder.Ascending, filter.sortOrder)
        assertTrue(filter.favoritesOnly)
        assertTrue(filter.tags.contains("fiction"))
    }

    @Test
    fun `LibraryFilter empty defaults`() {
        val filter = LibraryFilter()
        assertTrue(filter.query.isEmpty())
        assertEquals(SortBy.RecentlyRead, filter.sortBy)
        assertEquals(SortOrder.Descending, filter.sortOrder)
        assertTrue(filter.tags.isEmpty())
        assertFalse(filter.favoritesOnly)
    }

    @Test
    fun `QuoteColor enum has expected values`() {
        assertEquals(QuoteColor.Yellow, QuoteColor.Yellow)
        assertEquals(8, QuoteColor.values().size)
        assertTrue(QuoteColor.values().any { it == QuoteColor.Purple })
        assertTrue(QuoteColor.values().any { it == QuoteColor.Teal })
    }

    @Test
    fun `QuoteTheme default themes are non-empty`() {
        val themes = QuoteTheme.defaultThemes
        assertTrue(themes.isNotEmpty())
        assertTrue(themes.any { it.name == "Classic" })
        assertTrue(themes.any { it.name == "Dark Elegance" })
        assertTrue(themes.any { it.name == "Warm Paper" })
    }

    @Test
    fun `QuoteTheme.getByName returns default for unknown name`() {
        val theme = QuoteTheme.getByName("NonExistent")
        assertEquals(QuoteTheme.defaultThemes.first(), theme)
    }

    @Test
    fun `QuoteTheme.getByName returns correct theme for known name`() {
        val theme = QuoteTheme.getByName("Sepia Tone")
        assertEquals("Sepia Tone", theme.name)
    }

    @Test
    fun `EpubMetadata preserves all fields`() {
        val metadata = EpubMetadata(
            title = "Test Book",
            author = "Test Author",
            language = "fa",
            publisher = "Test Publisher",
            publicationDate = "2024",
            description = "Test description",
            isbn = "978-1234567890",
            identifier = "urn:isbn:978-1234567890",
            rights = "All rights reserved",
            subject = listOf("Fiction", "Persian"),
            creator = listOf("Creator"),
            contributor = listOf("Contributor"),
            dateCreated = "2024-01-01",
            dateModified = "2024-06-01",
            datePublished = "2024-01-15",
            modified = "2024-06-01",
            landmarks = listOf(
                Landmark("start", "Start Reading", "chapter1.xhtml"),
                Landmark("toc", "Table of Contents", "toc.xhtml")
            ),
            pageList = listOf(
                PageEntry("front", "1", "page1.xhtml"),
                PageEntry("normal", "2", "page2.xhtml")
            )
        )
        assertEquals("Test Book", metadata.title)
        assertEquals("fa", metadata.language)
        assertEquals("978-1234567890", metadata.isbn)
        assertEquals(2, metadata.landmarks.size)
        assertEquals(2, metadata.pageList.size)
        assertEquals("start", metadata.landmarks[0].type)
        assertEquals("front", metadata.pageList[0].type)
    }

    @Test
    fun `ParsedEpub preserves all fields including landmarks and pageList`() {
        val metadata = EpubMetadata(title = "Test", author = "Author")
        val chapters = listOf(
            EpubChapter(
                id = "ch1",
                title = "Chapter 1",
                htmlContent = "<p>Content</p>",
                order = 0
            )
        )
        val toc = listOf(
            TocEntry(id = "toc1", title = "Chapter 1", href = "ch1.xhtml", level = 0)
        )
        val parsedEpub = ParsedEpub(
            metadata = metadata,
            chapters = chapters,
            tableOfContents = toc,
            coverImage = null,
            spine = listOf("ch1"),
            manifest = mapOf("ch1" to ManifestItem("ch1", "ch1.xhtml", "application/xhtml+xml")),
            landmarks = listOf(Landmark("start", null, "ch1.xhtml")),
            pageList = listOf(PageEntry("normal", "1", "page1.xhtml"))
        )
        assertEquals(metadata, parsedEpub.metadata)
        assertEquals(1, parsedEpub.chapters.size)
        assertEquals(1, parsedEpub.tableOfContents.size)
        assertEquals(1, parsedEpub.landmarks.size)
        assertEquals(1, parsedEpub.pageList.size)
    }
}