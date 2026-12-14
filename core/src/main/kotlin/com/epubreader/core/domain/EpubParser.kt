package com.epubreader.core.domain

import kotlinx.coroutines.flow.Flow

interface EpubParser {
    suspend fun parseEpub(filePath: String): Result<ParsedEpub>
    suspend fun extractCoverImage(filePath: String): Result<ByteArray?>
    suspend fun getTableOfContents(filePath: String): Result<List<TocEntry>>
    suspend fun getMetadata(filePath: String): Result<EpubMetadata>
    suspend fun extractChapterContent(filePath: String, chapterHref: String): Result<String>
}

@Serializable
data class ParsedEpub(
    val metadata: EpubMetadata,
    val chapters: List<EpubChapter>,
    val tableOfContents: List<TocEntry>,
    val coverImage: ByteArray?,
    val spine: List<String>,
    val manifest: Map<String, ManifestItem>,
    // EPUB 3 landmarks
    val landmarks: List<Landmark> = emptyList(),
    // EPUB 3 page list
    val pageList: List<PageEntry> = emptyList()
)

@Serializable
data class EpubMetadata(
    val title: String,
    val author: String,
    val language: String = "en",
    val publisher: String? = null,
    val publicationDate: String? = null,
    val description: String? = null,
    val isbn: String? = null,
    val identifier: String? = null,
    val rights: String? = null,
    val subject: List<String> = emptyList(),
    val creator: List<String> = emptyList(),
    val contributor: List<String> = emptyList(),
    // DCTERMS metadata (EPUB 3)
    val dateCreated: String? = null,
    val dateModified: String? = null,
    val datePublished: String? = null,
    val modified: String? = null,
    // EPUB 3 landmarks
    val landmarks: List<Landmark> = emptyList(),
    // EPUB 3 page list
    val pageList: List<PageEntry> = emptyList()
)

@Serializable
data class Landmark(
    val type: String,
    val title: String?,
    val href: String
)

@Serializable
data class PageEntry(
    val type: String,
    val value: String,
    val href: String
)

@Serializable
data class TocEntry(
    val id: String,
    val title: String,
    val href: String,
    val level: Int = 0,
    val children: List<TocEntry> = emptyList()
)

@Serializable
data class ManifestItem(
    val id: String,
    val href: String,
    val mediaType: String,
    val properties: String? = null
)

interface EpubRenderer {
    suspend fun renderChapter(
        chapter: EpubChapter,
        settings: ReadingSettings,
        width: Int,
        height: Int
    ): Result<RenderedChapter>

    fun observeRenderedChapter(
        chapter: EpubChapter,
        settings: ReadingSettings,
        width: Int,
        height: Int
    ): Flow<Result<RenderedChapter>>
}

@Serializable
data class RenderedChapter(
    val htmlContent: String,
    val pageCount: Int,
    val pageOffsets: List<Int>,
    val totalHeight: Int
)

interface FileManager {
    suspend fun copyToAppStorage(sourceUri: Uri, fileName: String): Result<String>
    suspend fun deleteFile(filePath: String): Result<Unit>
    suspend fun fileExists(filePath: String): Boolean
    suspend fun getFileSize(filePath: String): Long
    suspend fun getMimeType(filePath: String): String
    fun getAppStoragePath(): String
    fun getBooksDirectory(): String
    fun getCoversDirectory(): String
    fun getBackupsDirectory(): String
}

interface BackupManager {
    suspend fun createBackup(): Result<String>
    suspend fun restoreBackup(backupPath: String): Result<Unit>
    suspend fun listBackups(): Result<List<BackupInfo>>
    suspend fun deleteBackup(backupId: String): Result<Unit>
    suspend fun exportLibrary(exportPath: String): Result<Unit>
    suspend fun importLibrary(importPath: String): Result<Unit>
}

@Serializable
data class BackupInfo(
    val id: String,
    val filePath: String,
    val createdAt: kotlinx.datetime.LocalDateTime,
    val size: Long,
    val bookCount: Int
)