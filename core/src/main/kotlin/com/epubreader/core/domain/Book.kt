package com.epubreader.core.domain

import androidx.compose.ui.graphics.Color
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
data class Book(
    val id: String = java.util.UUID.randomUUID().toString(),
    val filePath: String,
    val fileName: String,
    val title: String,
    val author: String = "Unknown Author",
    val coverImagePath: String? = null,
    val language: String = "en",
    val publisher: String? = null,
    val publicationDate: String? = null,
    val description: String? = null,
    val isbn: String? = null,
    val tags: List<String> = emptyList(),
    val series: String? = null,
    val seriesIndex: Double? = null,
    val fileSize: Long = 0,
    val pageCount: Int = 0,
    val readingProgress: Float = 0f,
    val currentChapterIndex: Int = 0,
    val currentPositionInChapter: Float = 0f,
    val lastReadDate: LocalDateTime = LocalDateTime.now(),
    val dateAdded: LocalDateTime = LocalDateTime.now(),
    val isFavorite: Boolean = false,
    val readingSettings: ReadingSettings = ReadingSettings(),
    // annotations and bookmarks are loaded separately from repositories
    // they are not stored in the book entity to avoid duplication
) {
    fun copyWithProgress(
        chapterIndex: Int,
        positionInChapter: Float,
        totalProgress: Float
    ): Book {
        require(chapterIndex >= 0) { "chapterIndex must be >= 0" }
        require(positionInChapter >= 0f && positionInChapter <= 1f) { "positionInChapter must be in [0, 1]" }
        require(totalProgress >= 0f && totalProgress <= 1f) { "totalProgress must be in [0, 1]" }
        return copy(
            currentChapterIndex = chapterIndex,
            currentPositionInChapter = positionInChapter.coerceIn(0f, 1f),
            readingProgress = totalProgress.coerceIn(0f, 1f),
            lastReadDate = LocalDateTime.now()
        )
    }

    fun copyWithFavorite(isFavorite: Boolean): Book {
        return copy(isFavorite = isFavorite)
    }

    fun copyWithTags(newTags: List<String>): Book {
        return copy(tags = newTags.distinct())
    }

    fun copyWithSeries(series: String?, seriesIndex: Double?): Book {
        return copy(series = series, seriesIndex = seriesIndex)
    }

    fun copyWithReadingSettings(settings: ReadingSettings): Book {
        return copy(readingSettings = settings)
    }

    val isReading: Boolean get() = readingProgress > 0f && readingProgress < 1f
    val isFinished: Boolean get() = readingProgress >= 1f
    val isUnread: Boolean get() = readingProgress == 0f
    val progressPercentage: Int get() = (readingProgress * 100).toInt()
}

@Serializable
data class ReadingSettings(
    val fontFamily: String = "System Default",
    val fontSize: Int = 18,
    val lineHeight: Float = 1.5f,
    val marginHorizontal: Int = 24,
    val marginVertical: Int = 16,
    val theme: ReadingTheme = ReadingTheme.System,
    val customBackgroundColor: Int = Color.White.toArgb(),
    val customTextColor: Int = Color.Black.toArgb(),
    val customAccentColor: Int = Color.Blue.toArgb(),
    val textAlignment: TextAlignment = TextAlignment.Justified,
    val pageTurnAnimation: PageTurnAnimation = PageTurnAnimation.Slide,
    val keepScreenOn: Boolean = true,
    val showPageNumbers: Boolean = true,
    val showProgressBar: Boolean = true,
    val enableSwipeNavigation: Boolean = true,
    val enableTapNavigation: Boolean = true,
    val hyphenation: Boolean = false,
    val justifyText: Boolean = true,
    val paragraphIndent: Int = 0,
    val paragraphSpacing: Int = 8
) {
    init {
        require(fontSize in 8..72) { "fontSize must be between 8 and 72" }
        require(lineHeight in 1.0f..3.0f) { "lineHeight must be between 1.0 and 3.0" }
        require(marginHorizontal in 0..100) { "marginHorizontal must be between 0 and 100" }
        require(marginVertical in 0..100) { "marginVertical must be between 0 and 100" }
        require(paragraphIndent >= 0) { "paragraphIndent must be >= 0" }
        require(paragraphSpacing >= 0) { "paragraphSpacing must be >= 0" }
    }

    fun copyWithFontSize(newSize: Int): ReadingSettings = copy(fontSize = newSize.coerceIn(8, 72))
    fun copyWithTheme(newTheme: ReadingTheme): ReadingSettings = copy(theme = newTheme)
    fun copyWithFontFamily(newFamily: String): ReadingSettings = copy(fontFamily = newFamily)
    fun copyWithLineHeight(newHeight: Float): ReadingSettings = copy(lineHeight = newHeight.coerceIn(1.0f, 3.0f))
    fun copyWithMargins(horizontal: Int, vertical: Int): ReadingSettings = 
        copy(marginHorizontal = horizontal.coerceIn(0, 100), marginVertical = vertical.coerceIn(0, 100))
    fun copyWithTextAlignment(alignment: TextAlignment): ReadingSettings = copy(textAlignment = alignment)
    fun copyWithColors(bg: Int, text: Int, accent: Int): ReadingSettings = 
        copy(customBackgroundColor = bg, customTextColor = text, customAccentColor = accent)
}

enum class ReadingTheme(@Serializable(with = EnumNameSerializer::class) val name: String) {
    Light("Light"),
    Dark("Dark"),
    Sepia("Sepia"),
    System("System"),
    Custom("Custom")
}

enum class TextAlignment(@Serializable(with = EnumNameSerializer::class) val name: String) {
    Left("Left"),
    Center("Center"),
    Right("Right"),
    Justified("Justified")
}

enum class PageTurnAnimation(@Serializable(with = EnumNameSerializer::class) val name: String) {
    None("None"),
    Slide("Slide"),
    Curl("Curl"),
    Fade("Fade")
}

@Serializable
data class EpubChapter(
    val id: String,
    val title: String,
    val htmlContent: String,
    val order: Int,
    val level: Int = 0,
    val anchor: String? = null,
    val subChapters: List<EpubChapter> = emptyList()
) {
    val wordCount: Int
        get() = htmlContent
            .replace("<[^>]*>".toRegex(), " ")
            .trim()
            .split("\\s+".toRegex())
            .count { it.isNotEmpty() }

    val estimatedReadingTimeMinutes: Int
        get() = maxOf(1, wordCount / 200)

    val plainTextContent: String
        get() = htmlContent
            .replace("<[^>]*>".toRegex(), " ")
            .replace("&nbsp;".toRegex(), " ")
            .replace("&amp;".toRegex(), "&")
            .replace("&lt;".toRegex(), "<")
            .replace("&gt;".toRegex(), ">")
            .replace("\\s+".toRegex(), " ")
            .trim()
}

@Serializable
data class Annotation(
    val id: String = java.util.UUID.randomUUID().toString(),
    val bookId: String,
    val chapterId: String,
    val chapterIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val selectedText: String,
    val note: String? = null,
    val color: AnnotationColor = AnnotationColor.Yellow,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now()
) {
    init {
        require(startOffset >= 0) { "startOffset must be >= 0" }
        require(endOffset >= startOffset) { "endOffset must be >= startOffset" }
        require(selectedText.isNotEmpty()) { "selectedText cannot be empty" }
        require(chapterIndex >= 0) { "chapterIndex must be >= 0" }
    }

    val length: Int get() = endOffset - startOffset
    val hasNote: Boolean get() = note != null && note!!.isNotEmpty()

    fun copyWithNote(newNote: String?): Annotation = copy(note = newNote, updatedAt = LocalDateTime.now())
    fun copyWithColor(newColor: AnnotationColor): Annotation = copy(color = newColor, updatedAt = LocalDateTime.now())
}

enum class AnnotationColor(@Serializable(with = EnumNameSerializer::class) val name: String, val color: Int) {
    Yellow("Yellow", 0xFFFFFF00.toInt()),
    Green("Green", 0xFF00FF00.toInt()),
    Blue("Blue", 0xFF0000FF.toInt()),
    Pink("Pink", 0xFFFF00FF.toInt()),
    Orange("Orange", 0xFFFFA500.toInt()),
    Red("Red", 0xFFFF0000.toInt())
}

@Serializable
data class Bookmark(
    val id: String = java.util.UUID.randomUUID().toString(),
    val bookId: String,
    val chapterId: String,
    val chapterIndex: Int,
    val positionInChapter: Float,
    val title: String? = null,
    val createdAt: LocalDateTime = LocalDateTime.now()
) {
    init {
        require(positionInChapter >= 0f && positionInChapter <= 1f) { "positionInChapter must be in [0, 1]" }
        require(chapterIndex >= 0) { "chapterIndex must be >= 0" }
    }

    fun copyWithTitle(newTitle: String?): Bookmark = copy(title = newTitle)
}

@Serializable
data class Quote(
    val id: String = java.util.UUID.randomUUID().toString(),
    val bookId: String,
    val chapterId: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val startOffset: Int,
    val endOffset: Int,
    val selectedText: String,
    val note: String? = null,
    val tags: List<String> = emptyList(),
    val color: QuoteColor = QuoteColor.Yellow,
    val themeName: String = "Classic",
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val isFavorite: Boolean = false
) {
    init {
        require(startOffset >= 0) { "startOffset must be >= 0" }
        require(endOffset >= startOffset) { "endOffset must be >= startOffset" }
        require(selectedText.isNotEmpty()) { "selectedText cannot be empty" }
        require(chapterIndex >= 0) { "chapterIndex must be >= 0" }
        require(chapterTitle.isNotEmpty()) { "chapterTitle cannot be empty" }
    }

    val length: Int get() = endOffset - startOffset
    val hasNote: Boolean get() = note != null && note!!.isNotEmpty()
    val hasTags: Boolean get() = tags.isNotEmpty()

    fun copyWithNote(newNote: String?): Quote = copy(note = newNote, updatedAt = LocalDateTime.now())
    fun copyWithColor(newColor: QuoteColor): Quote = copy(color = newColor, updatedAt = LocalDateTime.now())
    fun copyWithTheme(newThemeName: String): Quote = copy(themeName = newThemeName, updatedAt = LocalDateTime.now())
    fun copyWithTags(newTags: List<String>): Quote = copy(tags = newTags.distinct(), updatedAt = LocalDateTime.now())
    fun copyWithFavorite(isFavorite: Boolean): Quote = copy(isFavorite = isFavorite, updatedAt = LocalDateTime.now())
}

enum class QuoteColor(@Serializable(with = EnumNameSerializer::class) val name: String, val color: Int) {
    Yellow("Yellow", 0xFFFFFF00.toInt()),
    Green("Green", 0xFF00FF00.toInt()),
    Blue("Blue", 0xFF0000FF.toInt()),
    Pink("Pink", 0xFFFF00FF.toInt()),
    Orange("Orange", 0xFFFFA500.toInt()),
    Red("Red", 0xFFFF0000.toInt()),
    Purple("Purple", 0xFF800080.toInt()),
    Teal("Teal", 0xFF008080.toInt())
}

@Serializable
data class QuoteTheme(
    val name: String,
    val backgroundColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val borderColor: Int
) {
    companion object {
        val defaultThemes = listOf(
            QuoteTheme("Classic", 0xFF1C1E21, 0xFFF3F2EE, 0xFFC9A66B, 0xFF3B3E44),
            QuoteTheme("Warm Paper", 0xFFF6EFE2, 0xFF2B2118, 0xFF8B2635, 0xFFDCCDB7),
            QuoteTheme("Dark Elegance", 0xFF0F1115, 0xFFF5F5F3, 0xFFC9A66B, 0xFF30343C),
            QuoteTheme("Sepia Tone", 0xFFE8DCC8, 0xFF3D2B1F, 0xFF8B4513, 0xFFC4B59D),
            QuoteTheme("Ocean Blue", 0xFF0B2545, 0xFFF3F6FA, 0xFFD9A86C, 0xFF335074),
            QuoteTheme("Forest Green", 0xFF11382B, 0xFFF3F8F5, 0xFFD7B274, 0xFF386455),
            QuoteTheme("Deep Purple", 0xFF2E1A47, 0xFFF6F3FA, 0xFFE0B973, 0xFF573E75),
            QuoteTheme("Crimson Velvet", 0xFF4A1525, 0xFFFAF3EC, 0xFFE2B478, 0xFF7A3A4E),
            QuoteTheme("Midnight Navy", 0xFF1E2952, 0xFFF5F7FA, 0xFFDEB887, 0xFF465484),
            QuoteTheme("Emerald", 0xFF0F3D3E, 0xFFF4F1EA, 0xFFD4A373, 0xFF3A6869),
            QuoteTheme("Charcoal", 0xFF2B2D31, 0xFFF4F4F2, 0xFFD1AF72, 0xFF4D5056),
            QuoteTheme("Cream", 0xFFFAF8F5, 0xFF1F2421, 0xFF0F4C4C, 0xFFDFDCD7),
            QuoteTheme("Rose Gold", 0xFFF2E2E2, 0xFF2D181B, 0xFF7D2335, 0xFFD6BEBE),
            QuoteTheme("Golden Hour", 0xFF594214, 0xFFFBF7EC, 0xFFF0CF85, 0xFF856A36),
            QuoteTheme("Slate", 0xFF362419, 0xFFF7F1EA, 0xFFD8A473, 0xFF5E4739),
            QuoteTheme("Pearl", 0xFFF3E9D2, 0xFF2A2118, 0xFF7A2332, 0xFFD5C6AA),
        )

        fun getByName(name: String): QuoteTheme {
            return defaultThemes.firstOrNull { it.name == name } ?: defaultThemes[0]
        }
    }
}

@Serializable
data class LibraryFilter(
    val query: String = "",
    val sortBy: SortBy = SortBy.RecentlyRead,
    val sortOrder: SortOrder = SortOrder.Descending,
    val tags: List<String> = emptyList(),
    val authors: List<String> = emptyList(),
    val series: List<String> = emptyList(),
    val readingStatus: ReadingStatus? = null,
    val favoritesOnly: Boolean = false
) {
    fun copyWithQuery(newQuery: String): LibraryFilter = copy(query = newQuery)
    fun copyWithSort(sortBy: SortBy, sortOrder: SortOrder): LibraryFilter = copy(sortBy = sortBy, sortOrder = sortOrder)
    fun copyWithTags(newTags: List<String>): LibraryFilter = copy(tags = newTags)
    fun copyWithAuthors(newAuthors: List<String>): LibraryFilter = copy(authors = newAuthors)
    fun copyWithSeries(newSeries: List<String>): LibraryFilter = copy(series = newSeries)
    fun copyWithReadingStatus(status: ReadingStatus?): LibraryFilter = copy(readingStatus = status)
    fun copyWithFavoritesOnly(only: Boolean): LibraryFilter = copy(favoritesOnly = only)
}

enum class SortBy(@Serializable(with = EnumNameSerializer::class) val name: String) {
    Title("Title"),
    Author("Author"),
    RecentlyRead("Recently Read"),
    DateAdded("Date Added"),
    Progress("Progress"),
    FileSize("File Size"),
    Series("Series")
}

enum class SortOrder(@Serializable(with = EnumNameSerializer::class) val name: String) {
    Ascending("Ascending"),
    Descending("Descending")
}

enum class ReadingStatus(@Serializable(with = EnumNameSerializer::class) val name: String) {
    Unread("Unread"),
    Reading("Reading"),
    Finished("Finished")
}

private class EnumNameSerializer<T : Enum<T>>(private val enumValues: Array<T>) : kotlinx.serialization.KSerializer<T> {
    override val descriptor: kotlinx.serialization.descriptors.SerialDescriptor =
        kotlinx.serialization.descriptors.PrimitiveSerialDescriptor("Enum", kotlinx.serialization.descriptors.PrimitiveKind.STRING)

    override fun serialize(encoder: kotlinx.serialization.Encoder, value: T) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: kotlinx.serialization.Decoder): T {
        val name = decoder.decodeString()
        return enumValues.first { it.name == name }
    }
}

inline fun <reified T : Enum<T>> EnumNameSerializer<T>(): EnumNameSerializer<T> {
    return EnumNameSerializer<T>(T::class.java.enumConstants)
}