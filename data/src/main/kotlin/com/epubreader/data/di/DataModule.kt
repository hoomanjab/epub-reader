package com.epubreader.data.di

import com.epubreader.core.domain.*
import com.epubreader.data.db.*
import com.epubreader.data.repository.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideBookRepository(
        bookDao: BookDao,
        annotationDao: AnnotationDao,
        bookmarkDao: BookmarkDao
    ): BookRepository = BookRepositoryImpl(bookDao, annotationDao, bookmarkDao)

    @Provides
    @Singleton
    fun provideAnnotationRepository(annotationDao: AnnotationDao): AnnotationRepository =
        AnnotationRepositoryImpl(annotationDao)

    @Provides
    @Singleton
    fun provideBookmarkRepository(bookmarkDao: BookmarkDao): BookmarkRepository =
        BookmarkRepositoryImpl(bookmarkDao)

    @Provides
    @Singleton
    fun provideQuoteRepository(quoteDao: QuoteDao): QuoteRepository =
        QuoteRepositoryImpl(quoteDao)

    @Provides
    @Singleton
    fun provideSettingsRepository(settingsDao: SettingsDao): SettingsRepository =
        SettingsRepositoryImpl(settingsDao)
}