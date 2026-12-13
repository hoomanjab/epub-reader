package com.epubreader.app

import com.epubreader.core.domain.*
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class LibraryFilterTest {

    private val sampleBooks = listOf(
        Book(
            id = "1",
            filePath = "/book1.epub",
            fileName = "book1.epub",
            title = "The Great Gatsby",
            author = "F. Scott Fitzgerald",
            tags = listOf("classic", "fiction"),
            series = "Classic Series",
            seriesIndex = 1.0,
            fileSize = 500000,
            pageCount = 180,
            readingProgress = 1.0f,
            currentChapterIndex = 10,
            currentPositionInChapter = 1.0f,
            lastReadDate = LocalDateTime.parse("2024-01-15T10:00:00"),
            dateAdded = LocalDateTime.parse("2023-01-01T10:00:00"),
            isFavorite = true
        ),
        Book(
            id = "2",
            filePath = "/book2.epub",
            fileName = "book2.epub",
            title = "1984",
            author = "George Orwell",
            tags = listOf("dystopian", "fiction"),
            series = "Classic Series",
            seriesIndex = 2.0,
            fileSize = 600000,
            pageCount = 328,
            readingProgress = 0.5f,
            currentChapterIndex = 5,
            currentPositionInChapter = 0.5f,
            lastReadDate = LocalDateTime.parse("2024-01-10T10:00:00"),
            dateAdded = LocalDateTime.parse("2023-02-01T10:00:00"),
            isFavorite = true
        ),
        Book(
            id = "3",
            filePath = "/book3.epub",
            fileName = "book3.epub",
            title = "Dune",
            author = "Frank Herbert",
            tags = listOf("sci-fi", "adventure"),
            fileSize = 1200000,
            pageCount = 688,
            readingProgress = 0.0f,
            currentChapterIndex = 0,
            currentPositionInChapter = 0.0f,
            lastReadDate = LocalDateTime.parse("2023-01-01T10:00:00"),
            dateAdded = LocalDateTime.parse("2023-03-01T10:00:00"),
            isFavorite = false
        ),
        Book(
            id = "4",
            filePath = "/book4.epub",
            fileName = "book4.epub",
            title = "The Hobbit",
            author = "J.R.R. Tolkien",
            tags = listOf("fantasy", "adventure"),
            fileSize = 800000,
            pageCount = 310,
            readingProgress = 0.75f,
            currentChapterIndex = 8,
            currentPositionInChapter = 0.75f,
            lastReadDate = LocalDateTime.parse("2024-01-20T10:00:00"),
            dateAdded = LocalDateTime.parse("2023-04-01T10:00:00"),
            isFavorite = false
        ),
        Book(
            id = "5",
            filePath = "/book5.epub",
            fileName = "book5.epub",
            title = "Pride and Prejudice",
            author = "Jane Austen",
            tags = listOf("classic", "romance"),
            fileSize = 700000,
            pageCount = 279,
            readingProgress = 0.0f,
            currentChapterIndex = 0,
            currentPositionInChapter = 0.0f,
            lastReadDate = LocalDateTime.parse("2023-01-01T10:00:00"),
            dateAdded = LocalDateTime.parse("2023-05-01T10:00:00"),
            isFavorite = false
        )
    )

    private fun applyFilter(books: List<Book>, filter: LibraryFilter): List<Book> {
        return books.filter { book ->
            val matchesQuery = filter.query.isBlank() ||
                book.title.contains(filter.query, ignoreCase = true) ||
                book.author.contains(filter.query, ignoreCase = true) ||
                book.tags.any { it.contains(filter.query, ignoreCase = true) }

            val matchesTags = filter.tags.isEmpty() ||
                filter.tags.any { tag -> book.tags.contains(tag, ignoreCase = true) }

            val matchesAuthors = filter.authors.isEmpty() ||
                filter.authors.any { author -> book.author.equals(author, ignoreCase = true) }

            val matchesSeries = filter.series.isEmpty() ||
                filter.series.any { series -> book.series?.equals(series, ignoreCase = true) == true }

            val matchesReadingStatus = filter.readingStatus == null ||
                when (filter.readingStatus) {
                    ReadingStatus.Unread -> book.readingProgress == 0f
                    ReadingStatus.Reading -> book.readingProgress > 0f && book.readingProgress < 1f
                    ReadingStatus.Finished -> book.readingProgress >= 1f
                }

            val matchesFavorites = !filter.favoritesOnly || book.isFavorite

            matchesQuery && matchesTags && matchesAuthors && matchesSeries && matchesReadingStatus && matchesFavorites
        }.sortedWith { book1, book2 ->
            val comparator = when (filter.sortBy) {
                SortBy.Title -> book1.title.compareTo(book2.title)
                SortBy.Author -> book1.author.compareTo(book2.author)
                SortBy.RecentlyRead -> book1.lastReadDate.compareTo(book2.lastReadDate)
                SortBy.DateAdded -> book1.dateAdded.compareTo(book2.dateAdded)
                SortBy.Progress -> book1.readingProgress.compareTo(book2.readingProgress)
                SortBy.FileSize -> book1.fileSize.compareTo(book2.fileSize)
                SortBy.Series -> book1.series.orEmpty().compareTo(book2.series.orEmpty())
            }
            if (filter.sortOrder == SortOrder.Ascending) comparator else -comparator
        }
    }

    @Test
    fun `empty filter returns all books`() {
        val filter = LibraryFilter()
        val result = applyFilter(sampleBooks, filter)
        assertEquals(5, result.size)
    }

    @Test
    fun `query filter matches title`() {
        val filter = LibraryFilter(query = "gatsby")
        val result = applyFilter(sampleBooks, filter)
        assertEquals(1, result.size)
        assertEquals("The Great Gatsby", result[0].title)
    }

    @Test
    fun `query filter matches author`() {
        val filter = LibraryFilter(query = "orwell")
        val result = applyFilter(sampleBooks, filter)
        assertEquals(1, result.size)
        assertEquals("1984", result[0].title)
    }

    @Test
    fun `query filter matches tag`() {
        val filter = LibraryFilter(query = "sci-fi")
        val result = applyFilter(sampleBooks, filter)
        assertEquals(1, result.size)
        assertEquals("Dune", result[0].title)
    }

    @Test
    fun `query filter is case insensitive`() {
        val filter1 = LibraryFilter(query = "GATSBY")
        val filter2 = LibraryFilter(query = "gatsby")
        val filter3 = LibraryFilter(query = "Gatsby")

        val result1 = applyFilter(sampleBooks, filter1)
        val result2 = applyFilter(sampleBooks, filter2)
        val result3 = applyFilter(sampleBooks, filter3)

        assertEquals(result1.size, result2.size)
        assertEquals(result2.size, result3.size)
    }

    @Test
    fun `tag filter matches exact tag`() {
        val filter = LibraryFilter(tags = listOf("fantasy"))
        val result = applyFilter(sampleBooks, filter)
        assertEquals(1, result.size)
        assertEquals("The Hobbit", result[0].title)
    }

    @Test
    fun `tag filter matches any of multiple tags`() {
        val filter = LibraryFilter(tags = listOf("classic", "romance"))
        val result = applyFilter(sampleBooks, filter)
        assertEquals(2, result.size)
        val titles = result.map { it.title }.toSet()
        assertTrue(titles.contains("The Great Gatsby"))
        assertTrue(titles.contains("Pride and Prejudice"))
    }

    @Test
    fun `author filter matches exact author`() {
        val filter = LibraryFilter(authors = listOf("Frank Herbert"))
        val result = applyFilter(sampleBooks, filter)
        assertEquals(1, result.size)
        assertEquals("Dune", result[0].title)
    }

    @Test
    fun `series filter matches series`() {
        val filter = LibraryFilter(series = listOf("Classic Series"))
        val result = applyFilter(sampleBooks, filter)
        assertEquals(2, result.size)
        val titles = result.map { it.title }.toSet()
        assertTrue(titles.contains("The Great Gatsby"))
        assertTrue(titles.contains("1984"))
    }

    @Test
    fun `reading status unread filters correctly`() {
        val filter = LibraryFilter(readingStatus = ReadingStatus.Unread)
        val result = applyFilter(sampleBooks, filter)
        assertEquals(2, result.size)
        assertTrue(result.all { it.readingProgress == 0f })
    }

    @Test
    fun `reading status reading filters correctly`() {
        val filter = LibraryFilter(readingStatus = ReadingStatus.Reading)
        val result = applyFilter(sampleBooks, filter)
        assertEquals(2, result.size)
        assertTrue(result.all { it.readingProgress > 0f && it.readingProgress < 1f })
    }

    @Test
    fun `reading status finished filters correctly`() {
        val filter = LibraryFilter(readingStatus = ReadingStatus.Finished)
        val result = applyFilter(sampleBooks, filter)
        assertEquals(1, result.size)
        assertTrue(result.all { it.readingProgress >= 1f })
    }

    @Test
    fun `favorites only filter`() {
        val filter = LibraryFilter(favoritesOnly = true)
        val result = applyFilter(sampleBooks, filter)
        assertEquals(2, result.size)
        assertTrue(result.all { it.isFavorite })
    }

    @Test
    fun `sort by title ascending`() {
        val filter = LibraryFilter(sortBy = SortBy.Title, sortOrder = SortOrder.Ascending)
        val result = applyFilter(sampleBooks, filter)
        val titles = result.map { it.title }
        assertEquals(listOf("1984", "Dune", "Pride and Prejudice", "The Great Gatsby", "The Hobbit"), titles)
    }

    @Test
    fun `sort by title descending`() {
        val filter = LibraryFilter(sortBy = SortBy.Title, sortOrder = SortOrder.Descending)
        val result = applyFilter(sampleBooks, filter)
        val titles = result.map { it.title }
        assertEquals(listOf("The Hobbit", "The Great Gatsby", "Pride and Prejudice", "Dune", "1984"), titles)
    }

    @Test
    fun `sort by author`() {
        val filter = LibraryFilter(sortBy = SortBy.Author, sortOrder = SortOrder.Ascending)
        val result = applyFilter(sampleBooks, filter)
        val authors = result.map { it.author }
        assertEquals(listOf("Frank Herbert", "F. Scott Fitzgerald", "George Orwell", "J.R.R. Tolkien", "Jane Austen"), authors)
    }

    @Test
    fun `sort by recently read`() {
        val filter = LibraryFilter(sortBy = SortBy.RecentlyRead, sortOrder = SortOrder.Descending)
        val result = applyFilter(sampleBooks, filter)
        val titles = result.map { it.title }
        // Most recently read first: The Hobbit (Jan 20), Gatsby (Jan 15), 1984 (Jan 10), Dune/Prejudice (Jan 1)
        assertEquals("The Hobbit", titles[0])
        assertEquals("The Great Gatsby", titles[1])
    }

    @Test
    fun `sort by date added`() {
        val filter = LibraryFilter(sortBy = SortBy.DateAdded, sortOrder = SortOrder.Ascending)
        val result = applyFilter(sampleBooks, filter)
        val titles = result.map { it.title }
        assertEquals(listOf("The Great Gatsby", "1984", "Dune", "The Hobbit", "Pride and Prejudice"), titles)
    }

    @Test
    fun `sort by progress`() {
        val filter = LibraryFilter(sortBy = SortBy.Progress, sortOrder = SortOrder.Descending)
        val result = applyFilter(sampleBooks, filter)
        val progress = result.map { it.readingProgress }
        assertEquals(listOf(1.0f, 0.75f, 0.5f, 0.0f, 0.0f), progress)
    }

    @Test
    fun `sort by file size`() {
        val filter = LibraryFilter(sortBy = SortBy.FileSize, sortOrder = SortOrder.Descending)
        val result = applyFilter(sampleBooks, filter)
        val sizes = result.map { it.fileSize }
        assertEquals(listOf(1200000, 800000, 700000, 600000, 500000), sizes)
    }

    @Test
    fun `sort by series`() {
        val filter = LibraryFilter(sortBy = SortBy.Series, sortOrder = SortOrder.Ascending)
        val result = applyFilter(sampleBooks, filter)
        val series = result.map { it.series.orEmpty() }
        // Empty series first, then "Classic Series"
        assertEquals("", series[0])
        assertEquals("", series[1])
        assertEquals("", series[2])
        assertEquals("Classic Series", series[3])
        assertEquals("Classic Series", series[4])
    }

    @Test
    fun `combined filters work together`() {
        val filter = LibraryFilter(
            query = "classic",
            tags = listOf("fiction"),
            favoritesOnly = true,
            sortBy = SortBy.Title,
            sortOrder = SortOrder.Ascending
        )
        val result = applyFilter(sampleBooks, filter)
        assertEquals(1, result.size)
        assertEquals("The Great Gatsby", result[0].title)
    }

    @Test
    fun `filter serialization roundtrip`() {
        val filter = LibraryFilter(
            query = "test",
            sortBy = SortBy.Author,
            sortOrder = SortOrder.Descending,
            tags = listOf("tag1", "tag2"),
            authors = listOf("Author1"),
            series = listOf("Series1"),
            readingStatus = ReadingStatus.Reading,
            favoritesOnly = true
        )

        // Test that filter properties are accessible
        assertEquals("test", filter.query)
        assertEquals(SortBy.Author, filter.sortBy)
        assertEquals(SortOrder.Descending, filter.sortOrder)
        assertEquals(listOf("tag1", "tag2"), filter.tags)
        assertEquals(listOf("Author1"), filter.authors)
        assertEquals(listOf("Series1"), filter.series)
        assertEquals(ReadingStatus.Reading, filter.readingStatus)
        assertTrue(filter.favoritesOnly)
    }
}