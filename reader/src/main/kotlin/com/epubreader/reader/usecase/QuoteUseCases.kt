package com.epubreader.reader.usecase

import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import kotlinx.datetime.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GetQuotesForReadingUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(bookId: String): Result<List<Quote>> {
        return quoteRepository.getQuotesForBook(bookId)
    }

    operator fun invoke(bookId: String, chapterId: String): Result<List<Quote>> {
        return quoteRepository.getQuotesForChapter(bookId, chapterId)
    }

    fun observe(bookId: String) = quoteRepository.observeQuotesForBook(bookId)

    fun observeForChapter(bookId: String, chapterId: String) = 
        quoteRepository.observeQuotesForChapter(bookId, chapterId)

    fun observeFavorites(bookId: String) = quoteRepository.observeFavoriteQuotesForBook(bookId)
}

@Singleton
class GetAllQuotesUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    private val pageSize = 100

    operator fun invoke(): Result<List<Quote>> {
        return quoteRepository.getAllQuotesPaginated(pageSize, 0)
    }

    suspend fun getPage(limit: Int, offset: Int): Result<List<Quote>> {
        return quoteRepository.getAllQuotesPaginated(limit, offset)
    }

    fun observeAll() = quoteRepository.observeAllQuotes()

    fun observeAllPaginated(limit: Int, offset: Int) = quoteRepository.observeAllQuotesPaginated(limit, offset)

    suspend fun getFavorites(): Result<List<Quote>> {
        return quoteRepository.getAllFavoriteQuotes()
    }

    fun observeFavorites() = quoteRepository.observeAllQuotes()
        .map { it.filter { it.isFavorite } }

    suspend fun search(query: String): Result<List<Quote>> {
        return quoteRepository.searchQuotes(query)
    }

    suspend fun getByTag(tag: String): Result<List<Quote>> {
        return quoteRepository.getQuotesByTag(tag)
    }

    suspend fun getBookIdsWithQuotes(): Result<List<String>> {
        return quoteRepository.getBookIdsWithQuotes()
    }
}

@Singleton
class AddQuoteWhileReadingUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quote: Quote): Result<Unit> {
        return quoteRepository.insertQuote(quote)
    }
}

@Singleton
class UpdateQuoteWhileReadingUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quote: Quote): Result<Unit> {
        return quoteRepository.updateQuote(quote.copy(updatedAt = LocalDateTime.now()))
    }
}

@Singleton
class DeleteQuoteWhileReadingUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quoteId: String): Result<Unit> {
        return quoteRepository.deleteQuote(quoteId)
    }
}

@Singleton
class ToggleQuoteFavoriteUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quote: Quote): Result<Unit> {
        return quoteRepository.updateQuote(quote.copyWithFavorite(!quote.isFavorite))
    }
}

@Singleton
class AddQuoteTagUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quote: Quote, tag: String): Result<Unit> {
        val newTags = (quote.tags + tag).distinct()
        return quoteRepository.updateQuote(quote.copyWithTags(newTags))
    }
}

@Singleton
class RemoveQuoteTagUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quote: Quote, tag: String): Result<Unit> {
        val newTags = quote.tags.filter { it != tag }
        return quoteRepository.updateQuote(quote.copyWithTags(newTags))
    }
}

@Singleton
class UpdateQuoteNoteUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quote: Quote, note: String?): Result<Unit> {
        return quoteRepository.updateQuote(quote.copyWithNote(note))
    }
}

@Singleton
class UpdateQuoteColorUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quote: Quote, color: QuoteColor): Result<Unit> {
        return quoteRepository.updateQuote(quote.copyWithColor(color))
    }
}

@Singleton
class UpdateQuoteThemeUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quote: Quote, themeName: String): Result<Unit> {
        return quoteRepository.updateQuote(quote.copyWithTheme(themeName))
    }
}

@Singleton
class GetQuoteByIdUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(quoteId: String): Result<Quote?> {
        return quoteRepository.getQuoteById(quoteId)
    }
}

@Singleton
class GetQuoteCountForBookUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(bookId: String): Result<Int> {
        return quoteRepository.getQuoteCountForBook(bookId)
    }
}

@Singleton
class GetTotalQuoteCountUseCase @Inject constructor(
    private val quoteRepository: QuoteRepository
) {
    operator fun invoke(): Result<Int> {
        return quoteRepository.getTotalQuoteCount()
    }
}