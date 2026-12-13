package com.epubreader.data.repository

import com.epubreader.core.domain.*
import com.epubreader.data.db.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val settingsDao: SettingsDao
) : SettingsRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val SETTINGS_KEY_READING = "reading_settings"
    private val SETTINGS_KEY_LIBRARY = "library_settings"
    private val SETTINGS_KEY_APP = "app_settings"

    override suspend fun getReadingSettings(): Result<GlobalReadingSettings> {
        return try {
            val value = settingsDao.getSetting(SETTINGS_KEY_READING)
            val settings = value?.let {
                json.decodeFromString(GlobalReadingSettings.serializer(), it)
            } ?: GlobalReadingSettings()
            Result.Success(settings)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun updateReadingSettings(settings: GlobalReadingSettings): Result<Unit> {
        return try {
            val value = json.encodeToString(GlobalReadingSettings.serializer(), settings)
            settingsDao.insertSetting(SettingsEntity(SETTINGS_KEY_READING, value))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getLibrarySettings(): Result<LibrarySettings> {
        return try {
            val value = settingsDao.getSetting(SETTINGS_KEY_LIBRARY)
            val settings = value?.let {
                json.decodeFromString(LibrarySettings.serializer(), it)
            } ?: LibrarySettings()
            Result.Success(settings)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun updateLibrarySettings(settings: LibrarySettings): Result<Unit> {
        return try {
            val value = json.encodeToString(LibrarySettings.serializer(), settings)
            settingsDao.insertSetting(SettingsEntity(SETTINGS_KEY_LIBRARY, value))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getAppSettings(): Result<AppSettings> {
        return try {
            val value = settingsDao.getSetting(SETTINGS_KEY_APP)
            val settings = value?.let {
                json.decodeFromString(AppSettings.serializer(), it)
            } ?: AppSettings()
            Result.Success(settings)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun updateAppSettings(settings: AppSettings): Result<Unit> {
        return try {
            val value = json.encodeToString(AppSettings.serializer(), settings)
            settingsDao.insertSetting(SettingsEntity(SETTINGS_KEY_APP, value))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override fun observeReadingSettings(): Flow<GlobalReadingSettings> {
        return settingsDao.getSettings(listOf(SETTINGS_KEY_READING))
            .map { list ->
                list.firstOrNull()?.let {
                    json.decodeFromString(GlobalReadingSettings.serializer(), it.value)
                } ?: GlobalReadingSettings()
            }
            .distinctUntilChanged()
    }

    override fun observeLibrarySettings(): Flow<LibrarySettings> {
        return settingsDao.getSettings(listOf(SETTINGS_KEY_LIBRARY))
            .map { list ->
                list.firstOrNull()?.let {
                    json.decodeFromString(LibrarySettings.serializer(), it.value)
                } ?: LibrarySettings()
            }
            .distinctUntilChanged()
    }

    override fun observeAppSettings(): Flow<AppSettings> {
        return settingsDao.getSettings(listOf(SETTINGS_KEY_APP))
            .map { list ->
                list.firstOrNull()?.let {
                    json.decodeFromString(AppSettings.serializer(), it.value)
                } ?: AppSettings()
            }
            .distinctUntilChanged()
    }
}