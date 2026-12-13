package com.epubreader.core.platform

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.epubreader.core.util.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class FileManagerImpl @javax.inject.Inject constructor(
    private val context: Context
) : FileManager {

    override suspend fun copyToAppStorage(uri: Uri, fileName: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val booksDir = File(getBooksDirectory())
            if (!booksDir.exists()) {
                booksDir.mkdirs()
            }

            val destinationFile = File(booksDir, fileName)
            var counter = 1
            var finalName = fileName
            while (destinationFile.exists()) {
                val nameWithoutExt = fileName.substringBeforeLast(".", fileName)
                val extension = fileName.substringAfterLast(".", "")
                finalName = "${nameWithoutExt}_$counter.${extension}"
                destinationFile = File(booksDir, finalName)
                counter++
            }

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.Failure(IllegalArgumentException("Could not open input stream for URI: $uri"))

            Result.Success(destinationFile.absolutePath)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun deleteFile(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun fileExists(path: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            Result.Success(File(path).exists())
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getFileSize(path: String): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            Result.Success(if (file.exists()) file.length() else 0L)
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override suspend fun getMimeType(path: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val extension = MimeTypeMap.getFileExtensionFromUrl(path).lowercase()
            val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
            Result.Success(mimeType ?: "application/octet-stream")
        } catch (e: Exception) {
            Result.Failure(e)
        }
    }

    override fun getAppStoragePath(): String = context.filesDir.absolutePath

    override fun getBooksDirectory(): String = "${getAppStoragePath()}/books"

    override fun getCoversDirectory(): String = "${getAppStoragePath()}/covers"

    override fun getBackupsDirectory(): String = "${getAppStoragePath()}/backups"

    private fun String.substringBeforeLast(delimiter: String, default: String): String {
        val index = lastIndexOf(delimiter)
        return if (index >= 0) substring(0, index) else default
    }
}