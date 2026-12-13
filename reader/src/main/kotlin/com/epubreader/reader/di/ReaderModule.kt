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
}