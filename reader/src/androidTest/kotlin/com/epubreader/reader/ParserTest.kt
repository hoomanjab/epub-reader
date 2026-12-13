package com.epubreader.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import com.epubreader.reader.parser.EpubParserImpl
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
class ParserTest {

    private lateinit var parser: EpubParserImpl
    private lateinit var context: Context
    private var tempDir: File? = null

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<Context>()
        parser = EpubParserImpl()
        tempDir = File(context.cacheDir, "epub_test_${System.currentTimeMillis()}")
        tempDir?.mkdirs()
    }

    @Test
    fun `parseEpub with valid EPUB returns parsed data`() = runBlocking {
        val epubFile = createSampleEpub("test.epub")

        val result = parser.parseEpub(epubFile.absolutePath)

        assertTrue(result.isSuccess)
        val parsed = result.value!!
        assertEquals("Sample Book", parsed.metadata.title)
        assertEquals("Sample Author", parsed.metadata.author)
        assertEquals("en", parsed.metadata.language)
        assertEquals(2, parsed.chapters.size)
        assertEquals("Chapter 1", parsed.chapters[0].title)
        assertEquals("Chapter 2", parsed.chapters[1].title)
        assertFalse(parsed.tableOfContents.isEmpty())
    }

    @Test
    fun `parseEpub with non-existent file returns failure`() = runBlocking {
        val result = parser.parseEpub("/non/existent/path.epub")

        assertTrue(result.isFailure)
        assertTrue(result.getOrNull() == null)
    }

    @Test
    fun `parseEpub with invalid file returns failure`() = runBlocking {
        val invalidFile = File(tempDir, "invalid.epub")
        invalidFile.writeText("not an epub")

        val result = parser.parseEpub(invalidFile.absolutePath)

        assertTrue(result.isFailure)
    }

    @Test
    fun `extractCoverImage returns cover or null`() = runBlocking {
        val epubFile = createSampleEpub("test_cover.epub", includeCover = true)

        val result = parser.extractCoverImage(epubFile.absolutePath)

        assertTrue(result.isSuccess)
        // Cover might be null if not found, but shouldn't fail
    }

    @Test
    fun `getTableOfContents returns TOC entries`() = runBlocking {
        val epubFile = createSampleEpub("test_toc.epub")

        val result = parser.getTableOfContents(epubFile.absolutePath)

        assertTrue(result.isSuccess)
        val toc = result.value!!
        assertFalse(toc.isEmpty())
        assertEquals("Chapter 1", toc[0].title)
        assertEquals("Chapter 2", toc[1].title)
    }

    @Test
    fun `getMetadata returns metadata`() = runBlocking {
        val epubFile = createSampleEpub("test_meta.epub")

        val result = parser.getMetadata(epubFile.absolutePath)

        assertTrue(result.isSuccess)
        val metadata = result.value!!
        assertEquals("Sample Book", metadata.title)
        assertEquals("Sample Author", metadata.author)
    }

    @Test
    fun `extractChapterContent returns chapter HTML`() = runBlocking {
        val epubFile = createSampleEpub("test_chapter.epub")

        // First parse to get chapter hrefs
        val parseResult = parser.parseEpub(epubFile.absolutePath)
        assertTrue(parseResult.isSuccess)
        val chapterHref = parseResult.value!!.chapters[0].htmlContent.substringAfter("href=\"").substringBefore("\"")

        val result = parser.extractChapterContent(epubFile.absolutePath, chapterHref)

        assertTrue(result.isSuccess)
        assertTrue(result.value!!.isNotEmpty())
    }

    private fun createSampleEpub(fileName: String, includeCover: Boolean = false): File {
        val epubFile = File(tempDir, fileName)
        val zipOutputStream = ZipOutputStream(FileOutputStream(epubFile))

        try {
            // mimetype (must be first and uncompressed)
            val mimetypeEntry = ZipEntry("mimetype")
            mimetypeEntry.method = ZipEntry.STORED
            zipOutputStream.putNextEntry(mimetypeEntry)
            zipOutputStream.write("application/epub+zip".toByteArray())
            zipOutputStream.closeEntry()

            // META-INF/container.xml
            val containerXml = """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
    <rootfiles>
        <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
    </rootfiles>
</container>"""
            zipOutputStream.putNextEntry(ZipEntry("META-INF/container.xml"))
            zipOutputStream.write(containerXml.toByteArray())
            zipOutputStream.closeEntry()

            // OEBPS/content.opf
            val opfXml = """<?xml version="1.0" encoding="UTF-8"?>
<package version="3.0" xmlns="http://www.idpf.org/2007/opf" unique-identifier="bookid">
    <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
        <dc:identifier id="bookid">urn:uuid:12345678-1234-1234-1234-123456789012</dc:identifier>
        <dc:title>Sample Book</dc:title>
        <dc:creator>Sample Author</dc:creator>
        <dc:language>en</dc:language>
        <dc:publisher>Sample Publisher</dc:publisher>
        <dc:date>2023-01-01</dc:date>
        <dc:description>A sample EPUB for testing</dc:description>
        <dc:subject>fiction</dc:subject>
        <dc:subject>test</dc:subject>
    </metadata>
    <manifest>
        <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
        <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
        <item id="ch1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
        <item id="ch2" href="chapter2.xhtml" media-type="application/xhtml+xml"/>
        ${if (includeCover) """<item id="cover" href="cover.jpg" media-type="image/jpeg" properties="cover-image"/>""" else ""}
    </manifest>
    <spine toc="ncx">
        <itemref idref="ch1"/>
        <itemref idref="ch2"/>
    </spine>
</package>"""
            zipOutputStream.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zipOutputStream.write(opfXml.toByteArray())
            zipOutputStream.closeEntry()

            // OEBPS/toc.ncx
            val ncxXml = """<?xml version="1.0" encoding="UTF-8"?>
<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
    <head>
        <meta name="dtb:uid" content="urn:uuid:12345678-1234-1234-1234-123456789012"/>
        <meta name="dtb:depth" content="1"/>
        <meta name="dtb:totalPageCount" content="0"/>
        <meta name="dtb:maxPageNumber" content="0"/>
    </head>
    <docTitle><text>Sample Book</text></docTitle>
    <navMap>
        <navPoint id="ch1" playOrder="1">
            <navLabel><text>Chapter 1</text></navLabel>
            <content src="chapter1.xhtml"/>
        </navPoint>
        <navPoint id="ch2" playOrder="2">
            <navLabel><text>Chapter 2</text></navLabel>
            <content src="chapter2.xhtml"/>
        </navPoint>
    </navMap>
</ncx>"""
            zipOutputStream.putNextEntry(ZipEntry("OEBPS/toc.ncx"))
            zipOutputStream.write(ncxXml.toByteArray())
            zipOutputStream.closeEntry()

            // OEBPS/nav.xhtml
            val navXml = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
<head><title>Table of Contents</title></head>
<body>
    <nav epub:type="toc">
        <ol>
            <li><a href="chapter1.xhtml">Chapter 1</a></li>
            <li><a href="chapter2.xhtml">Chapter 2</a></li>
        </ol>
    </nav>
</body>
</html>"""
            zipOutputStream.putNextEntry(ZipEntry("OEBPS/nav.xhtml"))
            zipOutputStream.write(navXml.toByteArray())
            zipOutputStream.closeEntry()

            // OEBPS/chapter1.xhtml
            val ch1Xml = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
<head><title>Chapter 1</title></head>
<body>
    <h1>Chapter 1</h1>
    <p>This is the first chapter of the sample book.</p>
    <p>It contains some sample text for testing the parser.</p>
</body>
</html>"""
            zipOutputStream.putNextEntry(ZipEntry("OEBPS/chapter1.xhtml"))
            zipOutputStream.write(ch1Xml.toByteArray())
            zipOutputStream.closeEntry()

            // OEBPS/chapter2.xhtml
            val ch2Xml = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
<head><title>Chapter 2</title></head>
<body>
    <h1>Chapter 2</h1>
    <p>This is the second chapter.</p>
    <p>More sample text here.</p>
</body>
</html>"""
            zipOutputStream.putNextEntry(ZipEntry("OEBPS/chapter2.xhtml"))
            zipOutputStream.write(ch2Xml.toByteArray())
            zipOutputStream.closeEntry()

            // Cover image (dummy)
            if (includeCover) {
                zipOutputStream.putNextEntry(ZipEntry("OEBPS/cover.jpg"))
                zipOutputStream.write("fake jpeg data".toByteArray())
                zipOutputStream.closeEntry()
            }

        } finally {
            zipOutputStream.close()
        }

        return epubFile
    }
}