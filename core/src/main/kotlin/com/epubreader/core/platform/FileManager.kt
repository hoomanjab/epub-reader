package com.epubreader.core.platform

import com.epubreader.core.util.Result

interface FileManager {
    suspend fun copyToAppStorage(uri: android.net.Uri, fileName: String): Result<String>
    suspend fun deleteFile(path: String): Result<Unit>
    suspend fun fileExists(path: String): Result<Boolean>
    suspend fun getFileSize(path: String): Result<Long>
    suspend fun getMimeType(path: String): Result<String>
    fun getAppStoragePath(): String
    fun getBooksDirectory(): String
    fun getCoversDirectory(): String
    fun getBackupsDirectory(): String
}