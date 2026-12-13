package com.epubreader.core.platform

import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import kotlinx.coroutines.flow.Flow

interface BackupManager {
    suspend fun createBackup(): Result<String>
    suspend fun restoreBackup(backupPath: String): Result<Unit>
    suspend fun listBackups(): Result<List<BackupInfo>>
    suspend fun deleteBackup(backupPath: String): Result<Unit>
    suspend fun exportLibrary(): Result<String>
    suspend fun importLibrary(jsonPath: String): Result<Unit>
}

@Serializable
data class BackupInfo(
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val createdAt: kotlinx.datetime.LocalDateTime,
    val bookCount: Int,
    val version: Int = 1
)

@Serializable
data class LibraryExport(
    val version: Int = 1,
    val exportedAt: kotlinx.datetime.LocalDateTime = kotlinx.datetime.LocalDateTime.now(),
    val books: List<BookExport> = emptyList(),
    val annotations: List<Annotation> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList()
)

@Serializable
data class BookExport(
    val id: String,
    val filePath: String,
    val fileName: String,
    val title: String,
    val author: String,
    val coverImagePath: String?,
    val language: String,
    val publisher: String?,
    val publicationDate: String?,
    val description: String?,
    val isbn: String?,
    val tags: List<String>,
    val series: String?,
    val seriesIndex: Double?,
    val fileSize: Long,
    val pageCount: Int,
    val readingProgress: Float,
    val currentChapterIndex: Int,
    val currentPositionInChapter: Float,
    val lastReadDate: kotlinx.datetime.LocalDateTime,
    val dateAdded: kotlinx.datetime.LocalDateTime,
    val isFavorite: Boolean,
    val readingSettings: ReadingSettings
)