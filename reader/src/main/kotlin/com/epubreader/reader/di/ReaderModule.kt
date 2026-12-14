package com.epubreader.reader.di

import android.content.Context
import com.epubreader.core.domain.*
import com.epubreader.reader.parser.EpubParserImpl
import com.epubreader.reader.renderer.EpubRendererImpl
import com.epubreader.reader.usecase.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ReaderModule {

    @Provides
    @Singleton
    fun provideEpubParser(): EpubParser = EpubParserImpl()

    @Provides
    @Singleton
    fun provideEpubRenderer(context: Context): EpubRenderer = EpubRendererImpl(context)

    @Provides
    @Singleton
    fun provideGetBookForReadingUseCase(bookRepository: BookRepository): GetBookForReadingUseCase =
        GetBookForReadingUseCase(bookRepository)

    @Provides
    @Singleton
    fun provideGetChaptersForBookUseCase(epubParser: EpubParser): GetChaptersForBookUseCase =
        GetChaptersForBookUseCase(epubParser)

    @Provides
    @Singleton
    fun provideRenderChapterUseCase(epubRenderer: EpubRenderer, epubParser: EpubParser): RenderChapterUseCase =
        RenderChapterUseCase(epubRenderer, epubParser)

    @Provides
    @Singleton
    fun provideUpdateReadingProgressUseCase(bookRepository: BookRepository): UpdateReadingProgressUseCase =
        UpdateReadingProgressUseCase(bookRepository)

    @Provides
    @Singleton
    fun provideGetAnnotationsForReadingUseCase(annotationRepository: AnnotationRepository): GetAnnotationsForReadingUseCase =
        GetAnnotationsForReadingUseCase(annotationRepository)

    @Provides
    @Singleton
    fun provideAddAnnotationWhileReadingUseCase(annotationRepository: AnnotationRepository): AddAnnotationWhileReadingUseCase =
        AddAnnotationWhileReadingUseCase(annotationRepository)

    @Provides
    @Singleton
    fun provideUpdateAnnotationWhileReadingUseCase(annotationRepository: AnnotationRepository): UpdateAnnotationWhileReadingUseCase =
        UpdateAnnotationWhileReadingUseCase(annotationRepository)

    @Provides
    @Singleton
    fun provideDeleteAnnotationWhileReadingUseCase(annotationRepository: AnnotationRepository): DeleteAnnotationWhileReadingUseCase =
        DeleteAnnotationWhileReadingUseCase(annotationRepository)

    @Provides
    @Singleton
    fun provideGetBookmarksForReadingUseCase(bookmarkRepository: BookmarkRepository): GetBookmarksForReadingUseCase =
        GetBookmarksForReadingUseCase(bookmarkRepository)

    @Provides
    @Singleton
    fun provideAddBookmarkWhileReadingUseCase(bookmarkRepository: BookmarkRepository): AddBookmarkWhileReadingUseCase =
        AddBookmarkWhileReadingUseCase(bookmarkRepository)

    @Provides
    @Singleton
    fun provideDeleteBookmarkWhileReadingUseCase(bookmarkRepository: BookmarkRepository): DeleteBookmarkWhileReadingUseCase =
        DeleteBookmarkWhileReadingUseCase(bookmarkRepository)

    @Provides
    @Singleton
    fun provideSearchInBookUseCase(epubParser: EpubParser): SearchInBookUseCase =
        SearchInBookUseCase(epubParser)

    @Provides
    @Singleton
    fun provideGetTableOfContentsUseCase(epubParser: EpubParser): GetTableOfContentsUseCase =
        GetTableOfContentsUseCase(epubParser)

    @Provides
    @Singleton
    fun provideToggleNightModeUseCase(settingsRepository: SettingsRepository): ToggleNightModeUseCase =
        ToggleNightModeUseCase(settingsRepository)

    @Provides
    @Singleton
    fun provideGetReadingSettingsUseCase(settingsRepository: SettingsRepository): GetReadingSettingsUseCase =
        GetReadingSettingsUseCase(settingsRepository)

    @Provides
    @Singleton
    fun provideUpdateReadingSettingsUseCase(settingsRepository: SettingsRepository): UpdateReadingSettingsUseCase =
        UpdateReadingSettingsUseCase(settingsRepository)

    // Quote use cases
    @Provides
    @Singleton
    fun provideGetQuotesForReadingUseCase(quoteRepository: QuoteRepository): GetQuotesForReadingUseCase =
        GetQuotesForReadingUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideGetAllQuotesUseCase(quoteRepository: QuoteRepository): GetAllQuotesUseCase =
        GetAllQuotesUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideAddQuoteWhileReadingUseCase(quoteRepository: QuoteRepository): AddQuoteWhileReadingUseCase =
        AddQuoteWhileReadingUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideUpdateQuoteWhileReadingUseCase(quoteRepository: QuoteRepository): UpdateQuoteWhileReadingUseCase =
        UpdateQuoteWhileReadingUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideDeleteQuoteWhileReadingUseCase(quoteRepository: QuoteRepository): DeleteQuoteWhileReadingUseCase =
        DeleteQuoteWhileReadingUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideToggleQuoteFavoriteUseCase(quoteRepository: QuoteRepository): ToggleQuoteFavoriteUseCase =
        ToggleQuoteFavoriteUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideAddQuoteTagUseCase(quoteRepository: QuoteRepository): AddQuoteTagUseCase =
        AddQuoteTagUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideRemoveQuoteTagUseCase(quoteRepository: QuoteRepository): RemoveQuoteTagUseCase =
        RemoveQuoteTagUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideUpdateQuoteNoteUseCase(quoteRepository: QuoteRepository): UpdateQuoteNoteUseCase =
        UpdateQuoteNoteUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideUpdateQuoteColorUseCase(quoteRepository: QuoteRepository): UpdateQuoteColorUseCase =
        UpdateQuoteColorUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideUpdateQuoteThemeUseCase(quoteRepository: QuoteRepository): UpdateQuoteThemeUseCase =
        UpdateQuoteThemeUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideGetQuoteByIdUseCase(quoteRepository: QuoteRepository): GetQuoteByIdUseCase =
        GetQuoteByIdUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideGetQuoteCountForBookUseCase(quoteRepository: QuoteRepository): GetQuoteCountForBookUseCase =
        GetQuoteCountForBookUseCase(quoteRepository)

    @Provides
    @Singleton
    fun provideGetTotalQuoteCountUseCase(quoteRepository: QuoteRepository): GetTotalQuoteCountUseCase =
        GetTotalQuoteCountUseCase(quoteRepository)
}