package com.epubreader.library.usecase

import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GetBooksUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(filter: LibraryFilter = LibraryFilter()): Result<List<Book>> {
        return bookRepository.getAllBooks(filter)
    }

    operator fun invoke(filter: LibraryFilter, offset: Int): Result<List<Book>> {
        return bookRepository.getAllBooks(filter, offset)
    }
}

@Singleton
class GetBookUseCase @Inject constructor(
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
class AddBookUseCase @Inject constructor(
    private val bookRepository: BookRepository,
    private val epubParser: EpubParser,
    private val fileManager: FileManager
) {
    operator fun invoke(filePath: String, fileName: String): Result<Book> {
        return epubParser.parseEpub(filePath).flatMap { parsedEpub ->
            val coverPath = saveCoverImage(parsedEpub.coverImage, parsedEpub.metadata.title)
            
            val fileSizeResult = fileManager.getFileSize(filePath)
            val fileSize = fileSizeResult.getOrElse(0L)
            
            val book = Book(
                filePath = filePath,
                fileName = fileName,
                title = parsedEpub.metadata.title,
                author = parsedEpub.metadata.author,
                coverImagePath = coverPath,
                language = parsedEpub.metadata.language,
                publisher = parsedEpub.metadata.publisher,
                publicationDate = parsedEpub.metadata.publicationDate,
                description = parsedEpub.metadata.description,
                isbn = parsedEpub.metadata.isbn,
                fileSize = fileSize,
                pageCount = parsedEpub.chapters.size,
                readingSettings = ReadingSettings()
            )

            bookRepository.insertBook(book).map { book }
        }
    }

    private fun saveCoverImage(coverImage: ByteArray?, title: String): String? {
        // Implementation would save cover to app storage
        // For now return null - cover handling is done by UI layer
        return null
    }
}

@Singleton
class UpdateBookProgressUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(book: Book, chapterIndex: Int, positionInChapter: Float, totalProgress: Float): Result<Book> {
        return bookRepository.updateReadingProgress(
            book.id,
            totalProgress.coerceIn(0f, 1f),
            chapterIndex,
            positionInChapter.coerceIn(0f, 1f)
        ).flatMap {
            // Return updated book with new progress
            val updatedBook = book.copyWithProgress(chapterIndex, positionInChapter, totalProgress.coerceIn(0f, 1f))
            Result.Success(updatedBook)
        }
    }
}

@Singleton
class DeleteBookUseCase @Inject constructor(
    private val bookRepository: BookRepository,
    private val fileManager: FileManager
) {
    operator fun invoke(book: Book): Result<Unit> {
        return bookRepository.deleteBook(book.id).flatMap {
            fileManager.deleteFile(book.filePath)
        }.flatMap {
            if (book.coverImagePath != null) {
                fileManager.deleteFile(book.coverImagePath!!)
            } else Result.Success(Unit)
        }
    }
}

@Singleton
class SearchBooksUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(query: String): Result<List<Book>> {
        return bookRepository.searchBooks(query)
    }
}

@Singleton
class ToggleFavoriteUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(book: Book): Result<Book> {
        val updated = book.copy(isFavorite = !book.isFavorite)
        return bookRepository.updateBook(updated).map { updated }
    }
}

@Singleton
class GetUnreadBooksUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(limit: Int = 10): Result<List<Book>> {
        return bookRepository.getUnreadBooks(limit)
    }
}

@Singleton
class GetFinishedBooksUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(limit: Int = 10): Result<List<Book>> {
        return bookRepository.getFinishedBooks(limit)
    }
}

@Singleton
class GetBooksPaginatedUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(limit: Int, offset: Int): Result<List<Book>> {
        return bookRepository.getBooksPaginated(limit, offset)
    }
}

@Singleton
class GetBookCountUseCase @Inject constructor(
    private val bookRepository: BookRepository
) {
    operator fun invoke(): Result<Int> {
        return bookRepository.getBookCount()
    }
}

@Singleton
class AddAnnotationUseCase @Inject constructor(
    private val annotationRepository: AnnotationRepository
) {
    operator fun invoke(annotation: Annotation): Result<Unit> {
        return annotationRepository.insertAnnotation(annotation)
    }
}

@Singleton
class GetAnnotationsUseCase @Inject constructor(
    private val annotationRepository: AnnotationRepository
) {
    operator fun invoke(bookId: String): Result<List<Annotation>> {
        return annotationRepository.getAnnotationsForBook(bookId)
    }
    
    operator fun invoke(bookId: String, chapterId: String): Result<List<Annotation>> {
        return annotationRepository.getAnnotationsForChapter(bookId, chapterId)
    }
}

@Singleton
class DeleteAnnotationUseCase @Inject constructor(
    private val annotationRepository: AnnotationRepository
) {
    operator fun invoke(annotationId: String): Result<Unit> {
        return annotationRepository.deleteAnnotation(annotationId)
    }
}

@Singleton
class AddBookmarkUseCase @Inject constructor(
    private val bookmarkRepository: BookmarkRepository
) {
    operator fun invoke(bookmark: Bookmark): Result<Unit> {
        return bookmarkRepository.insertBookmark(bookmark)
    }
}

@Singleton
class GetBookmarksUseCase @Inject constructor(
    private val bookmarkRepository: BookmarkRepository
) {
    operator fun invoke(bookId: String): Result<List<Bookmark>> {
        return bookmarkRepository.getBookmarksForBook(bookId)
    }
    
    operator fun invoke(bookId: String, chapterId: String): Result<List<Bookmark>> {
        return bookmarkRepository.getBookmarksForChapter(bookId, chapterId)
    }
}

@Singleton
class DeleteBookmarkUseCase @Inject constructor(
    private val bookmarkRepository: BookmarkRepository
) {
    operator fun invoke(bookmarkId: String): Result<Unit> {
        return bookmarkRepository.deleteBookmark(bookmarkId)
    }
}