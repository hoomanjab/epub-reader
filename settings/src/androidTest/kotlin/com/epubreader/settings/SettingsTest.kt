package com.epubreader.settings

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import com.epubreader.data.db.AppDatabase
import com.epubreader.data.repository.SettingsRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsTest {

    private lateinit var database: AppDatabase
    private lateinit var settingsRepository: SettingsRepositoryImpl

    @Before
    fun setup() {
        val context: Context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsRepository = SettingsRepositoryImpl(database.daos)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `getReadingSettings returns defaults when not set`() = runBlocking {
        val result = settingsRepository.getReadingSettings()
        assertTrue(result.isSuccess)
        val settings = result.value!!
        assertEquals(ReadingSettings(), settings)
    }

    @Test
    fun `updateReadingSettings persists and retrieves`() = runBlocking {
        val customSettings = GlobalReadingSettings(
            defaultFontSize = 24,
            defaultTheme = ReadingTheme.Dark,
            defaultFontFamily = "Georgia",
            defaultLineHeight = 1.8f,
            defaultMarginHorizontal = 32,
            defaultMarginVertical = 24,
            defaultTextAlignment = TextAlignment.Left,
            defaultPageTurnAnimation = PageTurnAnimation.Curl,
            defaultKeepScreenOn = false,
            defaultShowPageNumbers = false,
            defaultEnableSwipeNavigation = false
        )

        val updateResult = settingsRepository.updateReadingSettings(customSettings)
        assertTrue(updateResult.isSuccess)

        val getResult = settingsRepository.getReadingSettings()
        assertTrue(getResult.isSuccess)
        val settings = getResult.value!!
        assertEquals(customSettings.defaultFontSize, settings.defaultFontSize)
        assertEquals(customSettings.defaultTheme, settings.defaultTheme)
        assertEquals(customSettings.defaultFontFamily, settings.defaultFontFamily)
        assertEquals(customSettings.defaultLineHeight, settings.defaultLineHeight, 0.001f)
        assertEquals(customSettings.defaultMarginHorizontal, settings.defaultMarginHorizontal)
        assertEquals(customSettings.defaultMarginVertical, settings.defaultMarginVertical)
        assertEquals(customSettings.defaultTextAlignment, settings.defaultTextAlignment)
        assertEquals(customSettings.defaultPageTurnAnimation, settings.defaultPageTurnAnimation)
        assertEquals(customSettings.defaultKeepScreenOn, settings.defaultKeepScreenOn)
        assertEquals(customSettings.defaultShowPageNumbers, settings.defaultShowPageNumbers)
        assertEquals(customSettings.defaultEnableSwipeNavigation, settings.defaultEnableSwipeNavigation)
    }

    @Test
    fun `getLibrarySettings returns defaults when not set`() = runBlocking {
        val result = settingsRepository.getLibrarySettings()
        assertTrue(result.isSuccess)
        val settings = result.value!!
        assertEquals(LibrarySettings(), settings)
    }

    @Test
    fun `updateLibrarySettings persists and retrieves`() = runBlocking {
        val customSettings = LibrarySettings(
            defaultSortBy = SortBy.Author,
            defaultSortOrder = SortOrder.Ascending,
            showCoverThumbnails = false,
            gridColumnsPortrait = 3,
            gridColumnsLandscape = 5
        )

        val updateResult = settingsRepository.updateLibrarySettings(customSettings)
        assertTrue(updateResult.isSuccess)

        val getResult = settingsRepository.getLibrarySettings()
        assertTrue(getResult.isSuccess)
        val settings = getResult.value!!
        assertEquals(customSettings.defaultSortBy, settings.defaultSortBy)
        assertEquals(customSettings.defaultSortOrder, settings.defaultSortOrder)
        assertEquals(customSettings.showCoverThumbnails, settings.showCoverThumbnails)
        assertEquals(customSettings.gridColumnsPortrait, settings.gridColumnsPortrait)
        assertEquals(customSettings.gridColumnsLandscape, settings.gridColumnsLandscape)
    }

    @Test
    fun `getAppSettings returns defaults when not set`() = runBlocking {
        val result = settingsRepository.getAppSettings()
        assertTrue(result.isSuccess)
        val settings = result.value!!
        assertEquals(AppSettings(), settings)
    }

    @Test
    fun `updateAppSettings persists and retrieves`() = runBlocking {
        val customSettings = AppSettings(
            theme = AppTheme.Dark,
            language = "es",
            enableAnalytics = false,
            autoBackup = true,
            backupFrequency = BackupFrequency.Weekly
        )

        val updateResult = settingsRepository.updateAppSettings(customSettings)
        assertTrue(updateResult.isSuccess)

        val getResult = settingsRepository.getAppSettings()
        assertTrue(getResult.isSuccess)
        val settings = getResult.value!!
        assertEquals(customSettings.theme, settings.theme)
        assertEquals(customSettings.language, settings.language)
        assertEquals(customSettings.enableAnalytics, settings.enableAnalytics)
        assertEquals(customSettings.autoBackup, settings.autoBackup)
        assertEquals(customSettings.backupFrequency, settings.backupFrequency)
    }

    @Test
    fun `settings persistence survives repository recreation`() = runBlocking {
        val customReading = GlobalReadingSettings(defaultFontSize = 20, defaultTheme = ReadingTheme.Sepia)
        val customLibrary = LibrarySettings(defaultSortBy = SortBy.DateAdded)
        val customApp = AppSettings(language = "fr")

        settingsRepository.updateReadingSettings(customReading)
        settingsRepository.updateLibrarySettings(customLibrary)
        settingsRepository.updateAppSettings(customApp)

        // Create new repository instance with same database
        val newRepository = SettingsRepositoryImpl(database.daos)

        val readingResult = newRepository.getReadingSettings()
        assertTrue(readingResult.isSuccess)
        assertEquals(20, readingResult.value?.defaultFontSize)
        assertEquals(ReadingTheme.Sepia, readingResult.value?.defaultTheme)

        val libraryResult = newRepository.getLibrarySettings()
        assertTrue(libraryResult.isSuccess)
        assertEquals(SortBy.DateAdded, libraryResult.value?.defaultSortBy)

        val appResult = newRepository.getAppSettings()
        assertTrue(appResult.isSuccess)
        assertEquals("fr", appResult.value?.language)
    }
}