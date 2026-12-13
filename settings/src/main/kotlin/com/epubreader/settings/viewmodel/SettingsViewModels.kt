package com.epubreader.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _readingSettings = MutableStateFlow<GlobalReadingSettings>(GlobalReadingSettings())
    val readingSettings = _readingSettings.asStateFlow()

    private val _librarySettings = MutableStateFlow<LibrarySettings>(LibrarySettings())
    val librarySettings = _librarySettings.asStateFlow()

    private val _appSettings = MutableStateFlow<AppSettings>(AppSettings())
    val appSettings = _appSettings.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    init {
        loadSettings()
    }

    fun loadSettings() {
        _isLoading.value = true
        viewModelScope.launch {
            settingsRepository.getReadingSettings().onSuccess { _readingSettings.value = it }
            settingsRepository.getLibrarySettings().onSuccess { _librarySettings.value = it }
            settingsRepository.getAppSettings().onSuccess { _appSettings.value = it }
            _isLoading.value = false
        }
    }

    fun updateReadingSettings(settings: GlobalReadingSettings) {
        viewModelScope.launch {
            val result = settingsRepository.updateReadingSettings(settings)
            result.onSuccess { _readingSettings.value = settings }
        }
    }

    fun updateLibrarySettings(settings: LibrarySettings) {
        viewModelScope.launch {
            val result = settingsRepository.updateLibrarySettings(settings)
            result.onSuccess { _librarySettings.value = settings }
        }
    }

    fun updateAppSettings(settings: AppSettings) {
        viewModelScope.launch {
            val result = settingsRepository.updateAppSettings(settings)
            result.onSuccess { _appSettings.value = settings }
        }
    }

    // Convenience methods for reading settings
    fun updateFontSize(size: Int) {
        updateReadingSettings(_readingSettings.value.copy(defaultFontSize = size))
    }

    fun updateTheme(theme: ReadingTheme) {
        updateReadingSettings(_readingSettings.value.copy(defaultTheme = theme))
    }

    fun updateFontFamily(family: String) {
        updateReadingSettings(_readingSettings.value.copy(defaultFontFamily = family))
    }

    fun updateLineHeight(height: Float) {
        updateReadingSettings(_readingSettings.value.copy(defaultLineHeight = height))
    }

    fun updateMargins(horizontal: Int, vertical: Int) {
        updateReadingSettings(_readingSettings.value.copy(
            defaultMarginHorizontal = horizontal,
            defaultMarginVertical = vertical
        ))
    }

    fun updateTextAlignment(alignment: TextAlignment) {
        updateReadingSettings(_readingSettings.value.copy(defaultTextAlignment = alignment))
    }

    fun updatePageTurnAnimation(animation: PageTurnAnimation) {
        updateReadingSettings(_readingSettings.value.copy(defaultPageTurnAnimation = animation))
    }

    fun toggleKeepScreenOn(enabled: Boolean) {
        updateReadingSettings(_readingSettings.value.copy(defaultKeepScreenOn = enabled))
    }

    fun toggleShowPageNumbers(enabled: Boolean) {
        updateReadingSettings(_readingSettings.value.copy(defaultShowPageNumbers = enabled))
    }

    fun toggleSwipeNavigation(enabled: Boolean) {
        updateReadingSettings(_readingSettings.value.copy(defaultEnableSwipeNavigation = enabled))
    }

    // Library settings
    fun updateDefaultSort(sortBy: SortBy, sortOrder: SortOrder) {
        updateLibrarySettings(_librarySettings.value.copy(
            defaultSortBy = sortBy,
            defaultSortOrder = sortOrder
        ))
    }

    fun toggleShowCovers(enabled: Boolean) {
        updateLibrarySettings(_librarySettings.value.copy(showCoverThumbnails = enabled))
    }

    fun setGridColumns(portrait: Int, landscape: Int) {
        updateLibrarySettings(_librarySettings.value.copy(
            gridColumnsPortrait = portrait,
            gridColumnsLandscape = landscape
        ))
    }

    // App settings
    fun updateAppTheme(theme: AppTheme) {
        updateAppSettings(_appSettings.value.copy(theme = theme))
    }

    fun updateLanguage(language: String) {
        updateAppSettings(_appSettings.value.copy(language = language))
    }

    fun toggleAnalytics(enabled: Boolean) {
        updateAppSettings(_appSettings.value.copy(enableAnalytics = enabled))
    }

    fun toggleAutoBackup(enabled: Boolean) {
        updateAppSettings(_appSettings.value.copy(autoBackup = enabled))
    }

    fun setBackupFrequency(frequency: BackupFrequency) {
        updateAppSettings(_appSettings.value.copy(backupFrequency = frequency))
    }
}