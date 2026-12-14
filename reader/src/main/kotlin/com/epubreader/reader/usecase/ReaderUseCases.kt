package com.epubreader.reader.usecase

import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import kotlinx.datetime.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GetBookForReadingUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(bookId: String): Result<Book?> {
        return bookRepository.getBookById(bookId)
    }
}

@Singleton
class GetChaptersForBookUseCase @Inject constructor(
    private val epubParser: EpubParser
) {
    operator fun invoke(filePath: String): Result<List<EpubChapter>> {
        return epubParser.parseEpub(filePath).map { parsedEpub ->
            parsedEpub.chapters
        }
    }
}

@Singleton
class RenderChapterUseCase @Inject constructor(
    private val epubRenderer: EpubRenderer,
    private val epubParser: EpubParser
) {
    operator fun invoke(
        chapter: EpubChapter,
        settings: ReadingSettings,
        width: Int,
        height: Int
    ): Result<RenderedChapter> {
        return epubRenderer.renderChapter(chapter, settings, width, height)
    }

    fun observe(
        chapter: EpubChapter,
        settings: ReadingSettings,
        width: Int,
        height: Int
    ) = epubRenderer.observeRenderedChapter(chapter, settings, width, height)
}

@Singleton
class UpdateReadingProgressUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(
        bookId: String,
        progress: Float,
        chapterIndex: Int,
        positionInChapter: Float
    ): Result<Unit> {
        return bookRepository.updateReadingProgress(
            bookId,
            progress.coerceIn(0f, 1f),
            chapterIndex,
            positionInChapter.coerceIn(0f, 1f)
        )
    }
}

@Singleton
class GetAnnotationsForReadingUseCase @Inject constructor(
    private val annotationRepository: AnnotationRepository
) {
    operator fun invoke(bookId: String): Result<List<Annotation>> {
        return annotationRepository.getAnnotationsForBook(bookId)
    }

    operator fun invoke(bookId: String, chapterId: String): Result<List<Annotation>> {
        return annotationRepository.getAnnotationsForChapter(bookId, chapterId)
    }

    fun observe(bookId: String) = annotationRepository.observeAnnotations(bookId)

    fun observeForChapter(bookId: String, chapterId: String) = 
        annotationRepository.observeAnnotationsForChapter(bookId, chapterId)
}

@Singleton
class AddAnnotationWhileReadingUseCase @Inject constructor(
    private val annotationRepository: AnnotationRepository
) {
    operator fun invoke(annotation: Annotation): Result<Unit> {
        return annotationRepository.insertAnnotation(annotation)
    }
}

@Singleton
class UpdateAnnotationWhileReadingUseCase @Inject constructor(
    private val annotationRepository: AnnotationRepository
) {
    operator fun invoke(annotation: Annotation): Result<Unit> {
        return annotationRepository.updateAnnotation(annotation.copy(updatedAt = LocalDateTime.now()))
    }
}

@Singleton
class DeleteAnnotationWhileReadingUseCase @Inject constructor(
    private val annotationRepository: AnnotationRepository
) {
    operator fun invoke(annotationId: String): Result<Unit> {
        return annotationRepository.deleteAnnotation(annotationId)
    }
}

@Singleton
class GetBookmarksForReadingUseCase @Inject constructor(
    private val bookmarkRepository: BookmarkRepository
) {
    operator fun invoke(bookId: String): Result<List<Bookmark>> {
        return bookmarkRepository.getBookmarksForBook(bookId)
    }

    operator fun invoke(bookId: String, chapterId: String): Result<List<Bookmark>> {
        return bookmarkRepository.getBookmarksForChapter(bookId, chapterId)
    }

    fun observe(bookId: String) = bookmarkRepository.observeBookmarks(bookId)

    fun observeForChapter(bookId: String, chapterId: String) = 
        bookmarkRepository.observeBookmarksForChapter(bookId, chapterId)
}

@Singleton
class AddBookmarkWhileReadingUseCase @Inject constructor(
    private val bookmarkRepository: BookmarkRepository
) {
    operator fun invoke(bookmark: Bookmark): Result<Unit> {
        return bookmarkRepository.insertBookmark(bookmark)
    }
}

@Singleton
class DeleteBookmarkWhileReadingUseCase @Inject constructor(
    private val bookmarkRepository: BookmarkRepository
) {
    operator fun invoke(bookmarkId: String): Result<Unit> {
        return bookmarkRepository.deleteBookmark(bookmarkId)
    }
}

@Singleton
class SearchInBookUseCase @Inject constructor(
    private val epubParser: EpubParser
) {
    operator fun invoke(filePath: String, query: String): Result<List<SearchResult>> {
        return epubParser.getTableOfContents(filePath).flatMap { toc ->
            val results = mutableListOf<SearchResult>()
            for (entry in toc) {
                val contentResult = epubParser.extractChapterContent(filePath, entry.href)
                contentResult.onSuccess { content ->
                    if (content.lowercase().contains(query.lowercase())) {
                        val chapterResult = epubParser.extractChapterContent(filePath, entry.href)
                        chapterResult.onSuccess { fullContent ->
                            val snippets = extractSnippets(fullContent, query)
                            results.add(SearchResult(
                                chapterId = entry.id,
                                chapterTitle = entry.title,
                                snippets = snippets,
                                href = entry.href
                            ))
                        }
                    }
                }
            }
            Result.Success(results)
        }
    }

    private fun extractSnippets(content: String, query: String): List<String> {
        val snippets = mutableListOf<String>()
        val lowerContent = content.lowercase()
        val lowerQuery = query.lowercase()
        var index = lowerContent.indexOf(lowerQuery)
        
        while (index != -1 && snippets.size < 3) {
            val start = maxOf(0, index - 100)
            val end = min(content.length, index + query.length + 100)
            var snippet = content.substring(start, end)
            
            if (start > 0) snippet = "..." + snippet
            if (end < content.length) snippet = snippet + "..."
            
            snippets.add(snippet)
            index = lowerContent.indexOf(lowerQuery, index + 1)
        }
        return snippets
    }
}

@Serializable
data class SearchResult(
    val chapterId: String,
    val chapterTitle: String,
    val snippets: List<String>,
    val href: String
)

@Singleton
class GetTableOfContentsUseCase @Inject constructor(
    private val epubParser: EpubParser
) {
    operator fun invoke(filePath: String): Result<List<TocEntry>> {
        return epubParser.getTableOfContents(filePath)
    }
}

@Singleton
class ToggleNightModeUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    operator fun invoke(currentTheme: ReadingTheme): ReadingTheme {
        return when (currentTheme) {
            ReadingTheme.Light -> ReadingTheme.Dark
            ReadingTheme.Dark -> ReadingTheme.Light
            ReadingTheme.Sepia -> ReadingTheme.Dark
            ReadingTheme.System -> ReadingTheme.Dark
            ReadingTheme.Custom -> ReadingTheme.Dark
        }
    }
}

@Singleton
class GetReadingSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    operator fun invoke(): Result<GlobalReadingSettings> {
        return settingsRepository.getReadingSettings()
    }

    fun observe() = settingsRepository.observeReadingSettings()
}

@Singleton
class UpdateReadingSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    operator fun invoke(settings: GlobalReadingSettings): Result<Unit> {
        return settingsRepository.updateReadingSettings(settings)
    }
}