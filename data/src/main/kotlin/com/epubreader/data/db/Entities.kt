package com.epubreader.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.epubreader.core.domain.*
import com.epubreader.data.converter.*
import kotlinx.datetime.LocalDateTime

@Entity(
    tableName = "books",
    indices = [
        Index(value = ["lastReadDate"]),
        Index(value = ["title"]),
        Index(value = ["author"]),
        Index(value = ["series"]),
        Index(value = ["isFavorite"]),
        Index(value = ["readingProgress"]),
    ]
)
@TypeConverters(
    Converters::class,
    LocalDateTimeConverter::class,
    ReadingSettingsConverter::class,
    ListConverter::class
)
data class BookEntity(
    @PrimaryKey
    val id: String,
    val filePath: String,
    val fileName: String,
    val title: String,
    val author: String,
    val coverImagePath: String?,
    val language: String,
    val publisher: String?,
    val publicationDate: String?,
    val description: String?,
    val isbn: String?,
    val tags: List<String>,
    val series: String?,
    val seriesIndex: Double?,
    val fileSize: Long,
    val pageCount: Int,
    val readingProgress: Float,
    val currentChapterIndex: Int,
    val currentPositionInChapter: Float,
    val lastReadDate: LocalDateTime,
    val dateAdded: LocalDateTime,
    val isFavorite: Boolean,
    val readingSettings: ReadingSettings
) {
    fun toDomain(): Book = Book(
        id = id,
        filePath = filePath,
        fileName = fileName,
        title = title,
        author = author,
        coverImagePath = coverImagePath,
        language = language,
        publisher = publisher,
        publicationDate = publicationDate,
        description = description,
        isbn = isbn,
        tags = tags,
        series = series,
        seriesIndex = seriesIndex,
        fileSize = fileSize,
        pageCount = pageCount,
        readingProgress = readingProgress,
        currentChapterIndex = currentChapterIndex,
        currentPositionInChapter = currentPositionInChapter,
        lastReadDate = lastReadDate,
        dateAdded = dateAdded,
        isFavorite = isFavorite,
        readingSettings = readingSettings
    )

    companion object {
        fun fromDomain(book: Book): BookEntity = BookEntity(
            id = book.id,
            filePath = book.filePath,
            fileName = book.fileName,
            title = book.title,
            author = book.author,
            coverImagePath = book.coverImagePath,
            language = book.language,
            publisher = book.publisher,
            publicationDate = book.publicationDate,
            description = book.description,
            isbn = book.isbn,
            tags = book.tags,
            series = book.series,
            seriesIndex = book.seriesIndex,
            fileSize = book.fileSize,
            pageCount = book.pageCount,
            readingProgress = book.readingProgress,
            currentChapterIndex = book.currentChapterIndex,
            currentPositionInChapter = book.currentPositionInChapter,
            lastReadDate = book.lastReadDate,
            dateAdded = book.dateAdded,
            isFavorite = book.isFavorite,
            readingSettings = book.readingSettings
        )
    }
}

@Entity(
    tableName = "annotations",
    indices = [
        Index(value = ["bookId"]),
        Index(value = ["chapterId"]),
        Index(value = ["bookId", "chapterIndex", "startOffset"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
@TypeConverters(LocalDateTimeConverter::class)
data class AnnotationEntity(
    @PrimaryKey
    val id: String,
    val bookId: String,
    val chapterId: String,
    val chapterIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val selectedText: String,
    val note: String?,
    val color: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
) {
    fun toDomain(): Annotation = Annotation(
        id = id,
        bookId = bookId,
        chapterId = chapterId,
        chapterIndex = chapterIndex,
        startOffset = startOffset,
        endOffset = endOffset,
        selectedText = selectedText,
        note = note,
        color = AnnotationColor.valueOf(color),
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(annotation: Annotation): AnnotationEntity = AnnotationEntity(
            id = annotation.id,
            bookId = annotation.bookId,
            chapterId = annotation.chapterId,
            chapterIndex = annotation.chapterIndex,
            startOffset = annotation.startOffset,
            endOffset = annotation.endOffset,
            selectedText = annotation.selectedText,
            note = annotation.note,
            color = annotation.color.name,
            createdAt = annotation.createdAt,
            updatedAt = annotation.updatedAt
        )
    }
}

@Entity(
    tableName = "bookmarks",
    indices = [
        Index(value = ["bookId"]),
        Index(value = ["bookId", "chapterIndex", "positionInChapter"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
@TypeConverters(LocalDateTimeConverter::class)
data class BookmarkEntity(
    @PrimaryKey
    val id: String,
    val bookId: String,
    val chapterId: String,
    val chapterIndex: Int,
    val positionInChapter: Float,
    val title: String?,
    val createdAt: LocalDateTime
) {
    fun toDomain(): Bookmark = Bookmark(
        id = id,
        bookId = bookId,
        chapterId = chapterId,
        chapterIndex = chapterIndex,
        positionInChapter = positionInChapter,
        title = title,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(bookmark: Bookmark): BookmarkEntity = BookmarkEntity(
            id = bookmark.id,
            bookId = bookmark.bookId,
            chapterId = bookmark.chapterId,
            chapterIndex = bookmark.chapterIndex,
            positionInChapter = bookmark.positionInChapter,
            title = bookmark.title,
            createdAt = bookmark.createdAt
        )
    }
}

@Entity(
    tableName = "quotes",
    indices = [
        Index(value = ["bookId"]),
        Index(value = ["bookId", "createdAt"]),
        Index(value = ["chapterId"]),
        Index(value = ["isFavorite"]),
    ],
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
@TypeConverters(LocalDateTimeConverter::class, ListConverter::class)
data class QuoteEntity(
    @PrimaryKey
    val id: String,
    val bookId: String,
    val chapterId: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val startOffset: Int,
    val endOffset: Int,
    val positionInChapter: Float,
    val selectedText: String,
    val note: String?,
    val tags: List<String>,
    val color: String,
    val themeName: String,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val isFavorite: Boolean,
    val cfi: String?,
    val startCfi: String?,
    val endCfi: String?,
    val domPath: String?,
    val textNodeIndex: Int?,
    val beforeContext: String?,
    val afterContext: String?
) {
    fun toDomain(): Quote = Quote(
        id = id,
        bookId = bookId,
        chapterId = chapterId,
        chapterIndex = chapterIndex,
        chapterTitle = chapterTitle,
        startOffset = startOffset,
        endOffset = endOffset,
        positionInChapter = positionInChapter,
        selectedText = selectedText,
        note = note,
        tags = tags,
        color = QuoteColor.valueOf(color),
        themeName = themeName,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isFavorite = isFavorite,
        cfi = cfi,
        startCfi = startCfi,
        endCfi = endCfi,
        domPath = domPath,
        textNodeIndex = textNodeIndex,
        beforeContext = beforeContext,
        afterContext = afterContext
    )

    companion object {
        fun fromDomain(quote: Quote): QuoteEntity = QuoteEntity(
            id = quote.id,
            bookId = quote.bookId,
            chapterId = quote.chapterId,
            chapterIndex = quote.chapterIndex,
            chapterTitle = quote.chapterTitle,
            startOffset = quote.startOffset,
            endOffset = quote.endOffset,
            positionInChapter = quote.positionInChapter,
            selectedText = quote.selectedText,
            note = quote.note,
            tags = quote.tags,
            color = quote.color.name,
            themeName = quote.themeName,
            createdAt = quote.createdAt,
            updatedAt = quote.updatedAt,
            isFavorite = quote.isFavorite,
            cfi = quote.cfi,
            startCfi = quote.startCfi,
            endCfi = quote.endCfi,
            domPath = quote.domPath,
            textNodeIndex = quote.textNodeIndex,
            beforeContext = quote.beforeContext,
            afterContext = quote.afterContext
        )
    }
}

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey
    val key: String,
    val value: String
)