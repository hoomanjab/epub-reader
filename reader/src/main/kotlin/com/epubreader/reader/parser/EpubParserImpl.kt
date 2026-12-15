package com.epubreader.reader.parser

import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.URLDecoder
import java.util.LinkedHashMap
import java.util.zip.ZipFile
import java.util.zip.ZipEntry
import javax.inject.Inject
import javax.inject.Singleton
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import org.xml.sax.Attributes
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import kotlinx.coroutines.Dispatchers

@Singleton
class EpubParserImpl @Inject constructor() : EpubParser {

    private companion object {
        // Security limits
        const val MAX_DECOMPRESSED_SIZE = 50L * 1024 * 1024 // 50 MB per file
        const val MAX_TOTAL_DECOMPRESSED_SIZE = 500L * 1024 * 1024 // 500 MB total
        const val MAX_COMPRESSION_RATIO = 100L // Max 100:1 compression ratio
        const val MAX_FILE_COUNT = 5000 // Max 5000 entries in EPUB
        const val MAX_PATH_DEPTH = 50 // Max directory depth
    }

    // LRU cache for parsed EPUBs (max 10 entries)
    private val parseCache = object : LinkedHashMap<String, ParsedEpub>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ParsedEpub>): Boolean {
            return size > 10
        }
    }

    private val dbFactory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        isValidating = false
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        setXIncludeAware(false)
        setExpandEntityReferences(false)
    }

    private val saxFactory = SAXParserFactory.newInstance().apply {
        isNamespaceAware = true
        isValidating = false
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
    }

    override suspend fun parseEpub(filePath: String): Result<ParsedEpub> {
        return withContext(Dispatchers.IO) {
            try {
                // Check cache first
                val cached = parseCache[filePath]
                if (cached != null) {
                    return@withContext Result.Success(cached)
                }

                val file = File(filePath)
                if (!file.exists()) {
                    return@withContext Result.Failure(IllegalArgumentException("File not found: $filePath"))
                }

                if (!filePath.lowercase().endsWith(".epub")) {
                    return@withContext Result.Failure(IllegalArgumentException("Not an EPUB file: $filePath"))
                }

                val zipFile = ZipFile(file)
                try {
                    // Validate ZIP file for security threats
                    validateZipFile(zipFile)

                    // Check for encryption
                    checkEncryption(zipFile)

                    // Parse container.xml to find OPF file
                    val opfPath = parseContainerXml(zipFile)
                        ?: return@withContext Result.Failure(IllegalArgumentException("Could not find OPF path in container.xml"))

                    // Parse OPF file
                    val (metadata, manifest, spine, spineItems) = parseOpfXml(zipFile, opfPath)

                    // Parse NCX or nav for TOC
                    val toc = parseTableOfContents(zipFile, manifest, opfPath)

                    // Extract cover image
                    val coverImage = extractCoverImageInternal(zipFile, manifest, metadata)

                    // Build chapters from spine
                    val chapters = buildChapters(zipFile, manifest, spineItems, opfPath)

                    // Parse EPUB 3 landmarks
                    val landmarks = parseLandmarks(zipFile, manifest, opfPath)

                    // Parse EPUB 3 page list
                    val pageList = parsePageList(zipFile, manifest, opfPath)

                    val parsedEpub = ParsedEpub(
                        metadata = metadata,
                        chapters = chapters,
                        tableOfContents = toc,
                        coverImage = coverImage,
                        spine = spine,
                        manifest = manifest,
                        landmarks = landmarks,
                        pageList = pageList
                    )
                    // Cache the parsed EPUB
                    parseCache[filePath] = parsedEpub
                    Result.Success(parsedEpub)
                } finally {
                    zipFile.close()
                }
            } catch (e: EpubParseException) {
                Result.Failure(e)
            } catch (e: Exception) {
                Result.Failure(EpubParseException("Failed to parse EPUB: ${e.message}", e))
            }
        }
    }

    override suspend fun extractCoverImage(filePath: String): Result<ByteArray?> {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                val zipFile = ZipFile(file)
                try {
                    val opfPath = parseContainerXml(zipFile)
                        ?: return@withContext Result.Success(null)

                    val (_, manifest, _, _) = parseOpfXml(zipFile, opfPath)
                    val coverImage = extractCoverImageInternal(zipFile, manifest, EpubMetadata(title = "", author = ""))
                    Result.Success(coverImage)
                } finally {
                    zipFile.close()
                }
            } catch (e: Exception) {
                Result.Success(null)
            }
        }
    }

    override suspend fun getTableOfContents(filePath: String): Result<List<TocEntry>> {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                val zipFile = ZipFile(file)
                try {
                    val opfPath = parseContainerXml(zipFile)
                        ?: return@withContext Result.Success(emptyList())

                    val (_, manifest, _, _) = parseOpfXml(zipFile, opfPath)
                    val toc = parseTableOfContents(zipFile, manifest, opfPath)
                    Result.Success(toc)
                } finally {
                    zipFile.close()
                }
            } catch (e: Exception) {
                Result.Failure(e)
            }
        }
    }

    override suspend fun getMetadata(filePath: String): Result<EpubMetadata> {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                val zipFile = ZipFile(file)
                try {
                    val opfPath = parseContainerXml(zipFile)
                        ?: return@withContext Result.Failure(IllegalArgumentException("OPF not found"))

                    val (metadata, _, _, _) = parseOpfXml(zipFile, opfPath)
                    Result.Success(metadata)
                } finally {
                    zipFile.close()
                }
            } catch (e: Exception) {
                Result.Failure(e)
            }
        }
    }

    override suspend fun extractChapterContent(filePath: String, chapterHref: String): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                val zipFile = ZipFile(file)
                try {
                    val opfPath = parseContainerXml(zipFile)
                        ?: return@withContext Result.Failure(IllegalArgumentException("OPF not found"))

                    val opfDir = opfPath.substringBeforeLast("/")
                    val chapterPath = if (chapterHref.startsWith("/")) chapterHref.substring(1)
                    else if (opfDir.isNotEmpty()) "$opfDir/$chapterHref"
                    else chapterHref

                    val chapterEntry = zipFile.getEntry(chapterPath)
                        ?: return@withContext Result.Failure(IllegalArgumentException("Chapter not found: $chapterHref"))

                    val content = readEntryToString(zipFile, chapterEntry)
                    Result.Success(cleanHtmlContent(content))
                } finally {
                    zipFile.close()
                }
            } catch (e: Exception) {
                Result.Failure(e)
            }
        }
    }

    private fun readEntryToString(zipFile: ZipFile, entry: ZipEntry): String {
        val bytes = readEntrySafely(zipFile, entry)
        return bytes.decodeToString()
    }

    private fun parseContainerXml(zipFile: ZipFile): String? {
        val containerEntry = zipFile.getEntry("META-INF/container.xml")
            ?: return null

        val doc = parseXmlDocument(zipFile.getInputStream(containerEntry))
        val rootfiles = doc.getElementsByTagName("rootfiles").item(0) as? Element
            ?: return null

        val rootfile = rootfiles.getElementsByTagName("rootfile").item(0) as? Element
            ?: return null

        return rootfile.getAttribute("full-path").takeIf { it.isNotEmpty() }
    }

    private fun parseOpfXml(zipFile: ZipFile, opfPath: String): Quadruple<EpubMetadata, Map<String, ManifestItem>, List<String>, List<SpineItem>> {
        val opfEntry = zipFile.getEntry(opfPath)
            ?: throw EpubParseException("OPF file not found: $opfPath")

        val doc = parseXmlDocument(zipFile.getInputStream(opfEntry))
        val opfDir = opfPath.substringBeforeLast("/")

        // Parse metadata
        val metadata = parseMetadata(doc, opfDir, zipFile)

        // Parse manifest
        val manifest = parseManifest(doc, opfDir)

        // Parse spine
        val (spine, spineItems) = parseSpine(doc, manifest)

        return Quadruple(metadata, manifest, spine, spineItems)
    }

    private data class SpineItem(
        val idref: String,
        val linear: Boolean = true,
        val properties: String? = null
    )

    private fun parseMetadata(doc: Document, opfDir: String, zipFile: ZipFile): EpubMetadata {
        val metadataEl = doc.getElementsByTagName("metadata").item(0) as? Element
            ?: return EpubMetadata(title = "Unknown Title", author = "Unknown Author")

        fun getTextContent(tagName: String, namespace: String? = null): String? {
            val elements = namespace?.let { metadataEl.getElementsByTagNameNS(it, tagName) }
                ?: metadataEl.getElementsByTagName(tagName)
            return elements.item(0)?.textContent?.trim()?.takeIf { it.isNotEmpty() }
        }

        fun getAllTextContent(tagName: String, namespace: String? = null): List<String> {
            val elements = namespace?.let { metadataEl.getElementsByTagNameNS(it, tagName) }
                ?: metadataEl.getElementsByTagName(tagName)
            return (0 until elements.length).mapNotNull { elements.item(it)?.textContent?.trim() }
                .filter { it.isNotEmpty() }
        }

        val dcNs = "http://purl.org/dc/elements/1.1/"
        val dctermsNs = "http://purl.org/dc/terms/"

        val title = getTextContent("title", dcNs) ?: getTextContent("title") ?: "Unknown Title"
        val author = getTextContent("creator", dcNs) ?: getTextContent("creator") ?: "Unknown Author"
        val language = getTextContent("language", dcNs) ?: getTextContent("language") ?: "en"
        val publisher = getTextContent("publisher", dcNs) ?: getTextContent("publisher")
        val publicationDate = getTextContent("date", dcNs) ?: getTextContent("date")
        val description = getTextContent("description", dcNs) ?: getTextContent("description")
        
        val identifiers = getAllTextContent("identifier", dcNs)
        val isbn = identifiers.find { it.startsWith("urn:isbn:", ignoreCase = true) }?.substringAfter("urn:isbn:")
            ?: identifiers.find { it.matches("\\d{10,13}".toRegex()) }
            ?: identifiers.firstOrNull()
        val identifier = identifiers.firstOrNull()

        val rights = getTextContent("rights", dcNs) ?: getTextContent("rights")
        val subject = getAllTextContent("subject", dcNs)
        val creator = getAllTextContent("creator", dcNs)
        val contributor = getAllTextContent("contributor", dcNs)

        // DCTERMS metadata (EPUB 3)
        val dateCreated = getTextContent("created", dctermsNs)
        val dateModified = getTextContent("modified", dctermsNs)
        val datePublished = getTextContent("published", dctermsNs)
        val modified = getTextContent("modified", dctermsNs)

        // Handle meta tags for additional metadata
        val metaElements = doc.getElementsByTagName("meta")
        var coverId: String? = null
        for (i in 0 until metaElements.length) {
            val meta = metaElements.item(i) as Element
            if (meta.getAttribute("name") == "cover" || meta.getAttribute("property") == "cover") {
                coverId = meta.getAttribute("content")
            }
        }

        return EpubMetadata(
            title = title,
            author = author,
            language = language,
            publisher = publisher,
            publicationDate = publicationDate,
            description = description,
            isbn = isbn,
            identifier = identifier,
            rights = rights,
            subject = subject,
            creator = creator,
            contributor = contributor,
            dateCreated = dateCreated,
            dateModified = dateModified,
            datePublished = datePublished,
            modified = modified
        )
    }

    private fun parseManifest(doc: Document, opfDir: String): Map<String, ManifestItem> {
        val manifest = mutableMapOf<String, ManifestItem>()
        val manifestEl = doc.getElementsByTagName("manifest").item(0) as? Element
            ?: return manifest

        val items = manifestEl.getElementsByTagName("item")
        for (i in 0 until items.length) {
            val item = items.item(i) as Element
            val id = item.getAttribute("id")
            val href = item.getAttribute("href")
            val mediaType = item.getAttribute("media-type")
            val properties = item.getAttribute("properties").takeIf { it.isNotEmpty() }

            if (id.isNotEmpty() && href.isNotEmpty() && mediaType.isNotEmpty()) {
                val fullHref = if (opfDir.isNotEmpty() && !href.startsWith("/")) "$opfDir/$href" else href
                manifest[id] = ManifestItem(
                    id = id,
                    href = fullHref,
                    mediaType = mediaType,
                    properties = properties
                )
            }
        }
        return manifest
    }

    private fun parseSpine(doc: Document, manifest: Map<String, ManifestItem>): Pair<List<String>, List<SpineItem>> {
        val spine = mutableListOf<String>()
        val spineItems = mutableListOf<SpineItem>()
        val spineEl = doc.getElementsByTagName("spine").item(0) as? Element
            ?: return Pair(spine, spineItems)

        val itemrefs = spineEl.getElementsByTagName("itemref")
        for (i in 0 until itemrefs.length) {
            val itemref = itemrefs.item(i) as Element
            val idref = itemref.getAttribute("idref")
            val linear = itemref.getAttribute("linear") != "no"
            val properties = itemref.getAttribute("properties").takeIf { it.isNotEmpty() }

            if (idref.isNotEmpty() && manifest.containsKey(idref)) {
                spine.add(idref)
                spineItems.add(SpineItem(idref, linear, properties))
            }
        }
        return Pair(spine, spineItems)
    }

    private fun parseTableOfContents(zipFile: ZipFile, manifest: Map<String, ManifestItem>, opfPath: String): List<TocEntry> {
        // Try NCX first (EPUB 2)
        val ncxEntry = manifest.values.find { it.mediaType == "application/x-dtbncx+xml" }?.href
            ?.let { zipFile.getEntry(it) }
            ?: zipFile.entries().firstOrNull { it.name.endsWith(".ncx", ignoreCase = true) }

        if (ncxEntry != null) {
            return try {
                parseNcx(zipFile.getInputStream(ncxEntry))
            } catch (e: Exception) {
                emptyList()
            }
        }

        // Try nav.xhtml (EPUB 3)
        val navEntry = manifest.values.find { it.properties?.contains("nav") == true }?.href
            ?.let { zipFile.getEntry(it) }
            ?: zipFile.entries().firstOrNull { it.name.endsWith("nav.xhtml", ignoreCase = true) || it.name.endsWith("nav.html", ignoreCase = true) }

        if (navEntry != null) {
            return try {
                parseNav(zipFile.getInputStream(navEntry))
            } catch (e: Exception) {
                emptyList()
            }
        }

        // Fallback: build TOC from spine items
        val spineEntries = manifest.values.filter { it.mediaType == "application/xhtml+xml" }
        if (spineEntries.isNotEmpty()) {
            return spineEntries.mapIndexed { index, item ->
                TocEntry(
                    id = item.id,
                    title = item.href.substringAfterLast("/").substringBeforeLast(".").capitalize(),
                    href = item.href,
                    level = 0,
                    children = emptyList()
                )
            }
        }

        return emptyList()
    }

    private fun parseNcx(inputStream: InputStream): List<TocEntry> {
        val doc = parseXmlDocument(inputStream)
        val navMap = doc.getElementsByTagName("navMap").item(0) as? Element
            ?: return emptyList()

        return parseNavPoints(navMap, 0)
    }

    private fun parseNavPoints(parent: Element, level: Int): List<TocEntry> {
        val result = mutableListOf<TocEntry>()
        val navPoints = parent.getElementsByTagName("navPoint")
        for (i in 0 until navPoints.length) {
            val navPoint = navPoints.item(i) as Element
            val id = navPoint.getAttribute("id")
            val playOrder = navPoint.getAttribute("playOrder")

            val navLabel = navPoint.getElementsByTagName("navLabel").item(0) as? Element
            val textEl = navLabel?.getElementsByTagName("text").item(0) as? Element
            val title = textEl?.textContent?.trim() ?: "Untitled"

            val content = navPoint.getElementsByTagName("content").item(0) as? Element
            val href = content?.getAttribute("src") ?: ""

            val children = if (navPoint.getElementsByTagName("navPoint").length > 0) {
                parseNavPoints(navPoint, level + 1)
            } else emptyList()

            result.add(TocEntry(
                id = id.takeIf { it.isNotEmpty() } ?: java.util.UUID.randomUUID().toString(),
                title = title,
                href = href,
                level = level,
                children = children
            ))
        }
        return result
    }

    private fun parseNav(inputStream: InputStream): List<TocEntry> {
        val doc = parseXmlDocument(inputStream)
        val navEl = doc.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "nav").item(0) as? Element
            ?: return emptyList()

        // Find nav with epub:type="toc"
        val tocNav = if (navEl.getAttribute("epub:type") == "toc") navEl
        else {
            val navs = doc.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "nav")
            (0 until navs.length).mapNotNull { navs.item(it) as? Element }
                .firstOrNull { it.getAttribute("epub:type") == "toc" }
        } ?: return emptyList()

        return parseNavOl(tocNav.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "ol").item(0) as? Element, 0)
    }

    private fun parseNavOl(ol: Element?, level: Int): List<TocEntry> {
        ol ?: return emptyList()
        val result = mutableListOf<TocEntry>()
        val items = ol.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "li")
        for (i in 0 until items.length) {
            val li = items.item(i) as Element
            val a = li.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "a").item(0) as? Element
            val title = a?.textContent?.trim() ?: "Untitled"
            val href = a?.getAttribute("href") ?: ""

            val children = li.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "ol")
                .item(0)?.let { parseNavOl(it as Element, level + 1) } ?: emptyList()

            result.add(TocEntry(
                id = java.util.UUID.randomUUID().toString(),
                title = title,
                href = href,
                level = level,
                children = children
            ))
        }
        return result
    }

    /**
     * Parse EPUB 3 landmarks from the navigation document.
     * Landmarks provide semantic navigation points (e.g., start reading, table of contents).
     */
    private fun parseLandmarks(zipFile: ZipFile, manifest: Map<String, ManifestItem>, opfPath: String): List<Landmark> {
        // Find the nav document with epub:type="landmarks"
        val navEntry = manifest.values.find { it.properties?.contains("nav") == true }?.href
            ?.let { zipFile.getEntry(it) }
            ?: zipFile.entries().firstOrNull { it.name.endsWith("nav.xhtml", ignoreCase = true) || it.name.endsWith("nav.html", ignoreCase = true) }

        if (navEntry == null) return emptyList()

        return try {
            val doc = parseXmlDocument(zipFile.getInputStream(navEntry))
            val navEl = doc.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "nav").item(0) as? Element
                ?: return emptyList()

            // Find nav with epub:type="landmarks"
            val landmarksNav = if (navEl.getAttribute("epub:type") == "landmarks") navEl
            else {
                val navs = doc.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "nav")
                (0 until navs.length).mapNotNull { navs.item(it) as? Element }
                    .firstOrNull { it.getAttribute("epub:type") == "landmarks" }
            } ?: return emptyList()

            val landmarks = mutableListOf<Landmark>()
            val ol = landmarksNav.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "ol").item(0) as? Element
                ?: return emptyList()

            val items = ol.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "li")
            for (i in 0 until items.length) {
                val li = items.item(i) as Element
                val a = li.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "a").item(0) as? Element
                val title = a?.textContent?.trim()
                val href = a?.getAttribute("href") ?: ""
                val epubType = li.getAttribute("epub:type")

                landmarks.add(Landmark(
                    type = epubType,
                    title = title,
                    href = href
                ))
            }
            landmarks
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Parse EPUB 3 page list from the navigation document.
     * Page list provides page break locations for print-equivalent pagination.
     */
    private fun parsePageList(zipFile: ZipFile, manifest: Map<String, ManifestItem>, opfPath: String): List<PageEntry> {
        // Find the nav document with epub:type="page-list"
        val navEntry = manifest.values.find { it.properties?.contains("nav") == true }?.href
            ?.let { zipFile.getEntry(it) }
            ?: zipFile.entries().firstOrNull { it.name.endsWith("nav.xhtml", ignoreCase = true) || it.name.endsWith("nav.html", ignoreCase = true) }

        if (navEntry == null) return emptyList()

        return try {
            val doc = parseXmlDocument(zipFile.getInputStream(navEntry))
            val navEl = doc.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "nav").item(0) as? Element
                ?: return emptyList()

            // Find nav with epub:type="page-list"
            val pageListNav = if (navEl.getAttribute("epub:type") == "page-list") navEl
            else {
                val navs = doc.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "nav")
                (0 until navs.length).mapNotNull { navs.item(it) as? Element }
                    .firstOrNull { it.getAttribute("epub:type") == "page-list" }
            } ?: return emptyList()

            val pageEntries = mutableListOf<PageEntry>()
            val ol = pageListNav.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "ol").item(0) as? Element
                ?: return emptyList()

            val items = ol.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "li")
            for (i in 0 until items.length) {
                val li = items.item(i) as Element
                val a = li.getElementsByTagNameNS("http://www.w3.org/1999/xhtml", "a").item(0) as? Element
                val pageType = li.getAttribute("epub:type")
                val pageValue = li.textContent.trim()
                val href = a?.getAttribute("href") ?: ""

                pageEntries.add(PageEntry(
                    type = pageType,
                    value = pageValue,
                    href = href
                ))
            }
            pageEntries
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun extractCoverImageInternal(zipFile: ZipFile, manifest: Map<String, ManifestItem>, metadata: EpubMetadata): ByteArray? {
        // 1. Check for cover-image property in manifest (EPUB 3)
        val coverByProperty = manifest.values.find { it.properties?.contains("cover-image") == true }
        if (coverByProperty != null) {
            val entry = zipFile.getEntry(coverByProperty.href)
            if (entry != null) return readEntryToBytes(zipFile, entry)
        }

        // 2. Check metadata for cover meta (EPUB 2/3)
        // This would need to be extracted from parseMetadata - simplified here

        // 3. Fallback: look for common cover names in manifest
        val coverByName = manifest.values.find { it.mediaType.startsWith("image/") && 
            (it.href.contains("cover", ignoreCase = true) || it.id.contains("cover", ignoreCase = true)) }
        if (coverByName != null) {
            val entry = zipFile.getEntry(coverByName.href)
            if (entry != null) return readEntryToBytes(zipFile, entry)
        }

        // 4. Last resort: scan for image files with "cover" in name
        val entries = zipFile.entries()
        val coverEntry = entries.find { entry ->
            !entry.isDirectory &&
            entry.name.lowercase().contains("cover") &&
            (entry.name.endsWith(".jpg") || entry.name.endsWith(".jpeg") || 
             entry.name.endsWith(".png") || entry.name.endsWith(".gif") || 
             entry.name.endsWith(".webp") || entry.name.endsWith(".svg"))
        }
        coverEntry?.let { return readEntryToBytes(zipFile, it) }

        return null
    }

    private fun readEntryToBytes(zipFile: ZipFile, entry: ZipEntry): ByteArray {
        return readEntrySafely(zipFile, entry)
    }

    private fun buildChapters(zipFile: ZipFile, manifest: Map<String, ManifestItem>, spineItems: List<SpineItem>, opfPath: String): List<EpubChapter> {
        val chapters = mutableListOf<EpubChapter>()
        var order = 0

        for (spineItem in spineItems) {
            if (!spineItem.linear) continue // Skip non-linear items (e.g., cover page, copyright)

            val manifestItem = manifest[spineItem.idref]
            if (manifestItem != null && manifestItem.mediaType == "application/xhtml+xml") {
                val entry = zipFile.getEntry(manifestItem.href)
                if (entry != null) {
                    val content = readEntryToString(zipFile, entry)
                    val cleanContent = cleanHtmlContent(content)

                    val title = extractTitleFromHtml(cleanContent) ?: "Chapter ${order + 1}"

                    chapters.add(EpubChapter(
                        id = spineItem.idref,
                        title = title,
                        htmlContent = cleanContent,
                        order = order,
                        level = 0,
                        anchor = manifestItem.href.substringAfterLast("#").takeIf { it.isNotEmpty() }
                    ))
                    order++
                }
            }
        }

        return chapters
    }

    private fun cleanHtmlContent(html: String): String {
        return html
            .replace("<\\?xml[^>]*\\?>".toRegex(), "")
            .replace("<!DOCTYPE[^>]*>".toRegex(), "")
            .replace("<html[^>]*>".toRegex(), "")
            .replace("</html>".toRegex(), "")
            .replace("<head[^>]*>.*?</head>".toRegex(DOT_MATCHES_ALL), "")
            .replace("<body[^>]*>".toRegex(), "<body>")
            .replace("</body>".toRegex(), "")
            .trim()
    }

    private fun extractTitleFromHtml(html: String): String? {
        // Try h1-h6
        for (level in 1..6) {
            val tag = "h$level"
            val start = "<$tag"
            if (html.contains(start)) {
                val title = html.substringAfter(start).substringAfter(">").substringBefore("</$tag>").trim()
                if (title.isNotEmpty()) return title
            }
        }
        // Try title tag
        val titleTag = html.substringAfter("<title>").substringBefore("</title>").trim()
        if (titleTag.isNotEmpty()) return titleTag
        return null
    }

    private fun parseXmlDocument(inputStream: InputStream): Document {
        return dbFactory.newDocumentBuilder().parse(InputSource(inputStream)).apply {
            documentElement.normalize()
        }
    }

    private fun checkEncryption(zipFile: ZipFile) {
        // Check for encryption.xml (EPUB encryption)
        val encryptionEntry = zipFile.getEntry("META-INF/encryption.xml")
        if (encryptionEntry != null) {
            throw EpubParseException("EPUB is encrypted (DRM protected). Cannot parse encrypted EPUBs.")
        }

        // Check for rights.xml (Adobe DRM)
        val rightsEntry = zipFile.getEntry("META-INF/rights.xml")
        if (rightsEntry != null) {
            throw EpubParseException("EPUB has Adobe DRM protection. Cannot parse DRM-protected EPUBs.")
        }

        // Check for encrypted resources in manifest (would be detected during OPF parsing)
    }

    /** Clear the parse cache */
    fun clearCache() {
        parseCache.clear()
    }

    /** Get cache size for debugging */
    fun cacheSize(): Int = parseCache.size

    /**
     * Validates a ZIP entry name for path traversal attacks.
     * Returns the canonical path if safe, null if unsafe.
     */
    private fun validateEntryName(entryName: String): String? {
        // Reject absolute paths
        if (entryName.startsWith("/") || entryName.startsWith("\\")) return null

        // Reject path traversal
        val normalized = entryName.replace("\\", "/")
        if (normalized.contains("..")) return null

        // Reject paths that escape the root
        val parts = normalized.split("/").filter { it.isNotEmpty() && it != "." }
        if (parts.size > MAX_PATH_DEPTH) return null

        return parts.joinToString("/")
    }

    /**
     * Validates the entire ZIP file for security threats.
     * Checks for path traversal, ZIP bombs, excessive file counts, and invalid entries.
     */
    private fun validateZipFile(zipFile: ZipFile) {
        val entries = zipFile.entries()
        var fileCount = 0
        var totalCompressedSize = 0L
        var totalUncompressedSize = 0L

        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            fileCount++

            // Check file count limit
            if (fileCount > MAX_FILE_COUNT) {
                throw EpubParseException("EPUB contains too many entries ($fileCount > $MAX_FILE_COUNT)")
            }

            // Validate entry name
            val safeName = validateEntryName(entry.name)
            if (safeName == null) {
                throw EpubParseException("EPUB contains unsafe path: ${entry.name}")
            }

            // Skip directories
            if (entry.isDirectory) continue

            totalCompressedSize += entry.size
            totalUncompressedSize += entry.size // Approximation; actual size checked on read

            // Check compression ratio for potential ZIP bomb
            if (entry.size > 0 && entry.compressedSize > 0) {
                val ratio = entry.size.toDouble() / entry.compressedSize.toDouble()
                if (ratio > MAX_COMPRESSION_RATIO) {
                    throw EpubParseException("EPUB contains suspicious compression ratio: ${entry.name}")
                }
            }
        }

        // Check total uncompressed size limit (approximate)
        if (totalUncompressedSize > MAX_TOTAL_DECOMPRESSED_SIZE) {
            throw EpubParseException("EPUB total uncompressed size exceeds limit")
        }
    }

    /**
     * Safely reads a ZIP entry with size limits to prevent ZIP bomb attacks.
     */
    private fun readEntrySafely(zipFile: ZipFile, entry: ZipEntry): ByteArray {
        if (entry.size > MAX_DECOMPRESSED_SIZE) {
            throw EpubParseException("EPUB entry exceeds size limit: ${entry.name}")
        }
        return zipFile.getInputStream(entry).readBytes()
    }

    companion object {
        const val DOT_MATCHES_ALL = "(?s)"
    }
}

class EpubParseException(message: String, cause: Throwable? = null) : Exception(message, cause)