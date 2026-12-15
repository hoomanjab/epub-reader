package com.epubreader.data.platform

import android.content.Context
import com.epubreader.core.domain.*
import com.epubreader.core.platform.BackupManager
import com.epubreader.core.platform.FileManager
import com.epubreader.core.util.Result
import com.epubreader.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.DateTimeFormatter
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManagerImpl @Inject constructor(
    private val context: Context,
    private val fileManager: FileManager,
    private val bookRepository: BookRepository,
    private val annotationRepository: AnnotationRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val settingsRepository: SettingsRepository,
    private val appDatabase: AppDatabase
) : BackupManager {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    override suspend fun createBackup(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val backupsDir = File(fileManager.getBackupsDirectory())
            if (!backupsDir.exists()) {
                backupsDir.mkdirs()
            }

            val timestamp = LocalDateTime.now().format(dateFormatter)
            val backupFileName = "epubreader_backup_$timestamp.epubreader-backup"
            val backupFile = File(backupsDir, backupFileName)

            val booksResult = bookRepository.getAllBooks()
            val annotationsResult = annotationRepository.getAnnotationsForBook("")
            val bookmarksResult = bookmarkRepository.getBookmarksForBook("")
            val readingSettingsResult = settingsRepository.getReadingSettings()
            val librarySettingsResult = settingsRepository.getLibrarySettings()
            val appSettingsResult = settingsRepository.getAppSettings()

            if (booksResult is Result.Failure) return@withContext Result.Failure(booksResult.exception)
            if (readingSettingsResult is Result.Failure) return@withContext Result.Failure(readingSettingsResult.exception)
            if (librarySettingsResult is Result.Failure) return@withContext Result.Failure(librarySettingsResult.exception)
            if (appSettingsResult is Result.Failure) return@withContext Result.Failure(appSettingsResult.exception)

            val books = (booksResult as Result.Success<List<Book>>).value
            val readingSettings = (readingSettingsResult as Result.Success<GlobalReadingSettings>).value
            val librarySettings = (librarySettingsResult as Result.Success<LibrarySettings>).value
            val appSettings = (appSettingsResult as Result.Success<AppSettings>).value

            val allAnnotations = mutableListOf<Annotation>()
            val allBookmarks = mutableListOf<Bookmark>()
            for (book in books) {
                val annResult = annotationRepository.getAnnotationsForBook(book.id)
                if (annResult is Result.Success) allAnnotations.addAll(annResult.value)
                val bmResult = bookmarkRepository.getBookmarksForBook(book.id)
                if (bmResult is Result.Success) allBookmarks.addAll(bmResult.value)
            }

            val bookExports = books.map { book ->
                BookExport(
                    id = book.id,
                    filePath = book.filePath,
                    fileName = book.fileName,
                    title = book.title,
                    author = book.author,
                    coverImagePath = book.coverImagePath,
                    language = book.language,
                    publisher = book.publisher,
                    publicationDate = book.publicationDate,
                    description = book.description,
                    isbn = book.isbn,
                    tags = book.tags,
                    series = book.series,
                    seriesIndex = book.seriesIndex,
                    fileSize = book.fileSize,
                    pageCount = book.pageCount,
                    readingProgress = book.readingProgress,
                    currentChapterIndex = book.currentChapterIndex,
                    currentPositionInChapter = book.currentPositionInChapter,
                    lastReadDate = book.lastReadDate,
                    dateAdded = book.dateAdded,
                    isFavorite = book.isFavorite,
                    readingSettings = book.readingSettings
                )
            }

            val libraryExport = LibraryExport(
                books = bookExports,
                annotations = allAnnotations,
                bookmarks = allBookmarks
            )

            val settingsJson = json.encodeToString(SettingsExport(
                readingSettings = readingSettings,
                librarySettings = librarySettings,
                appSettings = appSettings
            ))

            val libraryJson = json.encodeToString(libraryExport)

            val dbFile = context.getDatabasePath("epub_reader_db")
            val coversDir = File(fileManager.getCoversDirectory())

            ZipOutputStream(FileOutputStream(backupFile)).use { zipOut ->
                addFileToZip(zipOut, dbFile, "database/epub_reader_db")
                addDirectoryToZip(zipOut, coversDir, "covers/")
                addStringToZip(zipOut, libraryJson, "library/library.json")
                addStringToZip(zipOut, settingsJson, "settings/settings.json")
            }

            cleanOldBackups(backupsDir)

            Result.Success(backupFile.absolutePath)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun restoreBackup(backupPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val backupFile = File(backupPath)
            if (!backupFile.exists()) {
                return@withContext Result.Failure(IllegalArgumentException("Backup file not found: $backupPath"))
            }

            val tempDir = File(context.cacheDir, "backup_restore_${System.currentTimeMillis()}")
            tempDir.mkdirs()

            try {
                // Validate and extract ZIP entries safely (Zip Slip protection)
                val extractedEntries = safeExtractZip(backupFile, tempDir)
                if (extractedEntries is Result.Failure) {
                    return@withContext Result.Failure(extractedEntries.exception)
                }

                val dbFile = File(tempDir, "database/epub_reader_db")
                if (dbFile.exists()) {
                    appDatabase.close()
                    val targetDb = context.getDatabasePath("epub_reader_db")
                    targetDb.parentFile?.mkdirs()
                    dbFile.copyTo(targetDb, overwrite = true)
                    // Reinitialize database instance after replacing the file
                    AppDatabase.resetInstance()
                    AppDatabase.getDatabase(context.applicationContext)
                }

                val coversDir = File(tempDir, "covers")
                if (coversDir.exists()) {
                    val targetCovers = File(fileManager.getCoversDirectory())
                    if (targetCovers.exists()) {
                        targetCovers.deleteRecursively()
                    }
                    targetCovers.mkdirs()
                    coversDir.copyRecursively(targetCovers)
                }

                val libraryJsonFile = File(tempDir, "library/library.json")
                if (libraryJsonFile.exists()) {
                    val libraryJson = libraryJsonFile.readText()
                    val libraryExport = json.decodeFromString<LibraryExport>(libraryJson)
                    restoreLibrary(libraryExport)
                }

                val settingsJsonFile = File(tempDir, "settings/settings.json")
                if (settingsJsonFile.exists()) {
                    val settingsJson = settingsJsonFile.readText()
                    val settingsExport = json.decodeFromString<SettingsExport>(settingsJson)
                    restoreSettings(settingsExport)
                }

                Result.Success(Unit)
            } finally {
                tempDir.deleteRecursively()
            }
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    /**
     * Safely extracts a ZIP archive with Zip Slip protection.
     * Validates that all entry paths resolve within the target directory,
     * rejects absolute paths and traversal sequences, and handles duplicates.
     */
    internal fun safeExtractZip(zipFile: File, targetDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val canonicalTargetDir = targetDir.canonicalFile
            ZipInputStream(FileInputStream(zipFile)).use { zipIn ->
                var entry: ZipEntry? = zipIn.nextEntry
                val processedEntries = mutableSetOf<String>()
                while (entry != null) {
                    val entryName = entry.name

                    // Reject absolute paths
                    if (entryName.isAbsolute()) {
                        return@use Result.Failure(IllegalArgumentException("Rejected absolute ZIP entry path: $entryName"))
                    }

                    // Reject path traversal sequences
                    val normalizedName = entryName.replace("\\", "/")
                    if (normalizedName.startsWith("../") || normalizedName.contains("/../") || normalizedName.endsWith("/..")) {
                        return@use Result.Failure(IllegalArgumentException("Rejected path traversal in ZIP entry: $entryName"))
                    }

                    // Reject duplicate entries
                    if (!processedEntries.add(entryName)) {
                        return@use Result.Failure(IllegalArgumentException("Duplicate ZIP entry: $entryName"))
                    }

                    val outputFile = File(canonicalTargetDir, entryName)
                    val canonicalOutputFile = outputFile.canonicalFile

                    // Validate canonical path is within target directory
                    if (!canonicalOutputFile.path.startsWith(canonicalTargetDir.path + File.separator)
                        && canonicalOutputFile.path != canonicalTargetDir.path) {
                        return@use Result.Failure(IllegalArgumentException("ZIP entry escapes target directory: $entryName"))
                    }

                    if (entry.isDirectory) {
                        outputFile.mkdirs()
                    } else {
                        outputFile.parentFile?.mkdirs()
                        FileOutputStream(outputFile).use { out ->
                            zipIn.copyTo(out)
                        }
                    }
                    entry = zipIn.nextEntry
                }
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun listBackups(): Result<List<BackupInfo>> = withContext(Dispatchers.IO) {
        try {
            val backupsDir = File(fileManager.getBackupsDirectory())
            if (!backupsDir.exists()) {
                return@withContext Result.Success(emptyList())
            }

            val backupFiles = backupsDir.listFiles { _, name -> name.endsWith(".epubreader-backup") }
                ?: return@withContext Result.Success(emptyList())

            val backups = backupFiles.map { file ->
                val bookCount = getBookCountFromBackup(file.absolutePath)
                BackupInfo(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    fileSize = file.length(),
                    createdAt = parseTimestampFromFileName(file.name),
                    bookCount = bookCount
                )
            }.sortedByDescending { it.createdAt }

            Result.Success(backups)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteBackup(backupPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            File(backupPath).delete()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun exportLibrary(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val booksResult = bookRepository.getAllBooks()
            if (booksResult is Result.Failure) return@withContext Result.Failure(booksResult.exception)
            val books = (booksResult as Result.Success<List<Book>>).value

            val allAnnotations = mutableListOf<Annotation>()
            val allBookmarks = mutableListOf<Bookmark>()
            for (book in books) {
                val annResult = annotationRepository.getAnnotationsForBook(book.id)
                if (annResult is Result.Success) allAnnotations.addAll(annResult.value)
                val bmResult = bookmarkRepository.getBookmarksForBook(book.id)
                if (bmResult is Result.Success) allBookmarks.addAll(bmResult.value)
            }

            val bookExports = books.map { book ->
                BookExport(
                    id = book.id,
                    filePath = book.filePath,
                    fileName = book.fileName,
                    title = book.title,
                    author = book.author,
                    coverImagePath = book.coverImagePath,
                    language = book.language,
                    publisher = book.publisher,
                    publicationDate = book.publicationDate,
                    description = book.description,
                    isbn = book.isbn,
                    tags = book.tags,
                    series = book.series,
                    seriesIndex = book.seriesIndex,
                    fileSize = book.fileSize,
                    pageCount = book.pageCount,
                    readingProgress = book.readingProgress,
                    currentChapterIndex = book.currentChapterIndex,
                    currentPositionInChapter = book.currentPositionInChapter,
                    lastReadDate = book.lastReadDate,
                    dateAdded = book.dateAdded,
                    isFavorite = book.isFavorite,
                    readingSettings = book.readingSettings
                )
            }

            val libraryExport = LibraryExport(
                books = bookExports,
                annotations = allAnnotations,
                bookmarks = allBookmarks
            )

            val exportsDir = File(context.filesDir, "exports")
            exportsDir.mkdirs()
            val exportFile = File(exportsDir, "library_export_${LocalDateTime.now().format(dateFormatter)}.json")
            exportFile.writeText(json.encodeToString(libraryExport))

            Result.Success(exportFile.absolutePath)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun importLibrary(jsonPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val jsonFile = File(jsonPath)
            if (!jsonFile.exists()) {
                return@withContext Result.Failure(IllegalArgumentException("Export file not found: $jsonPath"))
            }

            val libraryJson = jsonFile.readText()
            val libraryExport = json.decodeFromString<LibraryExport>(libraryJson)
            restoreLibrary(libraryExport)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    private suspend fun restoreLibrary(libraryExport: LibraryExport) {
        for (bookExport in libraryExport.books) {
            val fileExists = fileManager.fileExists(bookExport.filePath)
            if (fileExists is Result.Success && fileExists.value) {
                val book = Book(
                    id = bookExport.id,
                    filePath = bookExport.filePath,
                    fileName = bookExport.fileName,
                    title = bookExport.title,
                    author = bookExport.author,
                    coverImagePath = bookExport.coverImagePath,
                    language = bookExport.language,
                    publisher = bookExport.publisher,
                    publicationDate = bookExport.publicationDate,
                    description = bookExport.description,
                    isbn = bookExport.isbn,
                    tags = bookExport.tags,
                    series = bookExport.series,
                    seriesIndex = bookExport.seriesIndex,
                    fileSize = bookExport.fileSize,
                    pageCount = bookExport.pageCount,
                    readingProgress = bookExport.readingProgress,
                    currentChapterIndex = bookExport.currentChapterIndex,
                    currentPositionInChapter = bookExport.currentPositionInChapter,
                    lastReadDate = bookExport.lastReadDate,
                    dateAdded = bookExport.dateAdded,
                    isFavorite = bookExport.isFavorite,
                    readingSettings = bookExport.readingSettings
                )
                bookRepository.insertBook(book)
            }
        }

        for (annotation in libraryExport.annotations) {
            annotationRepository.insertAnnotation(annotation)
        }

        for (bookmark in libraryExport.bookmarks) {
            bookmarkRepository.insertBookmark(bookmark)
        }
    }

    private suspend fun restoreSettings(settingsExport: SettingsExport) {
        settingsRepository.updateReadingSettings(settingsExport.readingSettings)
        settingsRepository.updateLibrarySettings(settingsExport.librarySettings)
        settingsRepository.updateAppSettings(settingsExport.appSettings)
    }

    private fun getBookCountFromBackup(backupPath: String): Int {
        try {
            val tempDir = File(context.cacheDir, "backup_count_${System.currentTimeMillis()}")
            tempDir.mkdirs()
            var count = 0

            ZipInputStream(FileInputStream(backupPath)).use { zipIn ->
                var entry: ZipEntry? = zipIn.nextEntry
                while (entry != null) {
                    if (entry.name == "library/library.json") {
                        val jsonFile = File(tempDir, entry.name)
                        jsonFile.parentFile?.mkdirs()
                        FileOutputStream(jsonFile).use { out ->
                            zipIn.copyTo(out)
                        }
                        val libraryExport = json.decodeFromString<LibraryExport>(jsonFile.readText())
                        count = libraryExport.books.size
                    }
                    entry = zipIn.nextEntry
                }
            }
            tempDir.deleteRecursively()
            return count
        } catch (e: Exception) {
            return 0
        }
    }

    private fun parseTimestampFromFileName(fileName: String): LocalDateTime {
        try {
            val timestampStr = fileName.substringAfter("epubreader_backup_")
                .substringBefore(".epubreader-backup")
            val formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
            return LocalDateTime.parse(timestampStr, formatter)
        } catch (e: Exception) {
            return LocalDateTime.now()
        }
    }

    private fun cleanOldBackups(backupsDir: File) {
        val maxBackups = 10
        val backupFiles = backupsDir.listFiles { _, name -> name.endsWith(".epubreader-backup") }
            ?: return
        val sorted = backupFiles.sortedByDescending { it.lastModified() }
        if (sorted.size > maxBackups) {
            for (i in maxBackups until sorted.size) {
                sorted[i].delete()
            }
        }
    }

    private fun addFileToZip(zipOut: ZipOutputStream, file: File, entryName: String) {
        if (!file.exists()) return
        zipOut.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input ->
            input.copyTo(zipOut)
        }
        zipOut.closeEntry()
    }

    private fun addDirectoryToZip(zipOut: ZipOutputStream, dir: File, prefix: String) {
        if (!dir.exists()) return
        dir.walkTopDown().forEach { file ->
            val relativePath = file.absolutePath.substring(dir.absolutePath.length + 1)
            val entryName = "$prefix$relativePath"
            if (file.isDirectory) {
                zipOut.putNextEntry(ZipEntry("$entryName/"))
                zipOut.closeEntry()
            } else {
                addFileToZip(zipOut, file, entryName)
            }
        }
    }

    private fun addStringToZip(zipOut: ZipOutputStream, content: String, entryName: String) {
        zipOut.putNextEntry(ZipEntry(entryName))
        zipOut.write(content.toByteArray())
        zipOut.closeEntry()
    }

    @Serializable
    private data class SettingsExport(
        val readingSettings: GlobalReadingSettings,
        val librarySettings: LibrarySettings,
        val appSettings: AppSettings
    )
}
