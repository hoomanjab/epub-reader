package com.epubreader.core.di

import android.content.Context
import com.epubreader.core.platform.BackupManager
import com.epubreader.core.platform.BackupManagerImpl
import com.epubreader.core.platform.FileManager
import com.epubreader.core.platform.FileManagerImpl
import com.epubreader.data.db.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlatformModule {

    @Provides
    @Singleton
    fun provideFileManager(@ApplicationContext context: Context): FileManager = FileManagerImpl(context)

    @Provides
    @Singleton
    fun provideBackupManager(
        @ApplicationContext context: Context,
        fileManager: FileManager,
        bookRepository: com.epubreader.core.domain.BookRepository,
        annotationRepository: com.epubreader.core.domain.AnnotationRepository,
        bookmarkRepository: com.epubreader.core.domain.BookmarkRepository,
        settingsRepository: com.epubreader.core.domain.SettingsRepository,
        appDatabase: AppDatabase
    ): BackupManager = BackupManagerImpl(
        context = context,
        fileManager = fileManager,
        bookRepository = bookRepository,
        annotationRepository = annotationRepository,
        bookmarkRepository = bookmarkRepository,
        settingsRepository = settingsRepository,
        appDatabase = appDatabase
    )
}