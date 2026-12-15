package com.epubreader.data.platform

import com.epubreader.core.util.Result
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertIs
import kotlin.runBlocking

class BackupSecurityTest {

    private fun createZipFile(dest: File, entries: Map<String, ByteArray>) {
        ZipOutputStream(FileOutputStream(dest)).use { zipOut ->
            for ((name, content) in entries) {
                zipOut.putNextEntry(ZipEntry(name))
                zipOut.write(content)
                zipOut.closeEntry()
            }
        }
    }

    @Test
    fun `safeExtractZip rejects path traversal entries`() = runBlocking {
        val tempDir = File(createTempDir(), "extract")
        tempDir.mkdirs()
        val zipFile = File(createTempDir(), "traversal.zip")
        createZipFile(zipFile, mapOf("../../etc/passwd" to "malicious".byteArray()))

        val result = safeExtractZip(zipFile, tempDir)

        assertIs<Result.Failure<*>>(result)
        assertTrue(result.exception!!.message!!.contains("path traversal"))
        // Verify no file was extracted outside tempDir
        assertFalse(File("/etc/passwd_from_zip").exists())
    }

    @Test
    fun `safeExtractZip rejects absolute paths`() = runBlocking {
        val tempDir = File(createTempDir(), "extract")
        tempDir.mkdirs()
        val zipFile = File(createTempDir(), "absolute.zip")
        createZipFile(zipFile, mapOf("/etc/passwd" to "malicious".byteArray()))

        val result = safeExtractZip(zipFile, tempDir)

        assertIs<Result.Failure<*>>(result)
        assertTrue(result.exception!!.message!!.contains("absolute"))
    }

    @Test
    fun `safeExtractZip rejects duplicate entries`() = runBlocking {
        val tempDir = File(createTempDir(), "extract")
        tempDir.mkdirs()
        val zipFile = File(createTempDir(), "duplicate.zip")
        createZipFile(zipFile, mapOf(
            "file.txt" to "first".byteArray(),
            "file.txt" to "second".byteArray()
        ))

        val result = safeExtractZip(zipFile, tempDir)

        assertIs<Result.Failure<*>>(result)
        assertTrue(result.exception!!.message!!.contains("duplicate"))
    }

    @Test
    fun `safeExtractZip extracts valid entries`() = runBlocking {
        val tempDir = File(createTempDir(), "extract")
        tempDir.mkdirs()
        val zipFile = File(createTempDir(), "valid.zip")
        createZipFile(zipFile, mapOf(
            "file1.txt" to "content1".byteArray(),
            "subdir/file2.txt" to "content2".byteArray()
        ))

        val result = safeExtractZip(zipFile, tempDir)

        assertIs<Result.Success<*>>(result)
        assertTrue(File(tempDir, "file1.txt").exists())
        assertTrue(File(tempDir, "subdir/file2.txt").exists())
        assertEquals("content1", File(tempDir, "file1.txt").readText())
        assertEquals("content2", File(tempDir, "subdir/file2.txt").readText())
    }

    @Test
    fun `safeExtractZip handles corrupted zip file`() = runBlocking {
        val tempDir = File(createTempDir(), "extract")
        tempDir.mkdirs()
        val zipFile = File(createTempDir(), "corrupted.zip")
        zipFile.writeText("this is not a valid zip file")

        val result = safeExtractZip(zipFile, tempDir)

        assertIs<Result.Failure<*>>(result)
    }

    @Test
    fun `safeExtractZip rejects backslash traversal`() = runBlocking {
        val tempDir = File(createTempDir(), "extract")
        tempDir.mkdirs()
        val zipFile = File(createTempDir(), "backslash.zip")
        createZipFile(zipFile, mapOf("..\\..\\etc\\passwd" to "malicious".byteArray()))

        val result = safeExtractZip(zipFile, tempDir)

        assertIs<Result.Failure<*>>(result)
        assertTrue(result.exception!!.message!!.contains("traversal"))
    }

    private fun createTempDir(): File {
        val dir = File(System.getProperty("java.io.tmpdir"), "backup_test_${System.currentTimeMillis()}")
        dir.mkdirs()
        return dir
    }
}
