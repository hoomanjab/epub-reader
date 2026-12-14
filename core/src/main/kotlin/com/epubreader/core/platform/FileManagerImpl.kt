package com.epubreader.core.platform

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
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
            // Persist URI permission for future access
            persistUriPermission(uri)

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

    /**
     * Persists URI permission for future access to the file.
     * Required for SAF (Storage Access Framework) URIs.
     */
    private fun persistUriPermission(uri: Uri) {
        try {
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (e: Exception) {
            // Permission may not be grantable, continue anyway
        }
    }

    /**
     * Checks if a URI permission is still valid.
     * Returns true if the URI can still be accessed.
     */
    fun isUriPermissionValid(uri: Uri): Boolean {
        return try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Re-requests URI permission by launching an intent.
     * Should be called when permission is revoked.
     */
    fun requestUriPermission(uri: Uri, activity: android.app.Activity): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            setType("*/*")
            putExtra(DocumentsContract.EXTRA_INITIAL_URI, uri)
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