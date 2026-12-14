package com.epubreader.reader.renderer

import android.content.Context
import android.graphics.Typeface
import android.webkit.WebView
import android.webkit.WebSettings
import android.webkit.WebViewClient
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EpubRendererImpl @Inject constructor(
    private val context: Context
) : EpubRenderer {

    // Internal state for rendering
    private val renderScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val webViewPool = mutableListOf<WebView>()
    private val webViewPoolLock = Any()
    private val pendingRenders = ConcurrentHashMap<Int, CompletableDeferred<Result<RenderedChapter>>>()
    private val renderCounter = AtomicInteger(0)

    // Chapter render cache - avoids re-rendering same chapter with same settings
    private val renderCache = object : LinkedHashMap<String, RenderedChapter>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RenderedChapter>): Boolean {
            return size > 20
        }
    }

    // Configuration
    private val maxWebViews = 2
    private val webViewSettings = WebViewSettings(
        userAgent = "EpubReader/1.0",
        defaultFontSize = 16,
        minimumFontSize = 8
    )

    override suspend fun renderChapter(
        chapter: EpubChapter,
        settings: ReadingSettings,
        width: Int,
        height: Int
    ): Result<RenderedChapter> {
        return withContext(Dispatchers.IO) {
            try {
                if (width <= 0 || height <= 0) {
                    return@withContext Result.Failure(IllegalArgumentException("Invalid dimensions: ${width}x$height"))
                }

                // Check cache first - key combines chapter ID, settings hash, and dimensions
                val cacheKey = "${chapter.id}|${settings.hashCode()}|$width|$height"
                val cached = renderCache[cacheKey]
                if (cached != null) {
                    return@withContext Result.Success(cached)
                }

                // Sanitize HTML content to prevent XSS
                val sanitizedHtml = sanitizeHtml(chapter.htmlContent)
                val html = buildHtmlForChapter(sanitizedHtml, settings)
                val renderedChapter = measureAndPaginate(html, width, height, settings)

                // Cache the result
                renderCache[cacheKey] = renderedChapter

                Result.Success(renderedChapter)
            } catch (e: Exception) {
                Result.Failure(EpubRenderException("Failed to render chapter: ${e.message}", e))
            }
        }
    }

    /**
     * Sanitizes HTML content to prevent XSS attacks.
     * Removes script tags, event handlers, and javascript: URLs.
     */
    private fun sanitizeHtml(html: String): String {
        return html
            // Remove script tags and their content
            .replace("<script[^>]*>.*?</script>".toRegex(DOT_MATCHES_ALL), "")
            // Remove event handler attributes
            .replace("\\s(on\\w+)\\s*=\\s*[\"'][^\"']*[\"']".toRegex(), " ")
            // Remove javascript: URLs
            .replace("javascript:".toRegex(RegexOption.IGNORE_CASE), "safe:")
            // Remove data: URLs for scripts
            .replace("data:text/javascript".toRegex(RegexOption.IGNORE_CASE), "data:text/plain")
            // Remove style tags that could contain CSS injection
            .replace("<style[^>]*>.*?</style>".toRegex(DOT_MATCHES_ALL), "")
            // Remove iframe and object tags
            .replace("<(iframe|object|embed|applet)[^>]*>.*?</\\1>".toRegex(DOT_MATCHES_ALL), "")
            // Remove link tags with javascript: href
            .replace("<link[^>]*href\\s*=\\s*[\"']javascript:[^\"']*[\"'][^>]*>".toRegex(RegexOption.IGNORE_CASE), "")
    }

    override fun observeRenderedChapter(
        chapter: EpubChapter,
        settings: ReadingSettings,
        width: Int,
        height: Int
    ) = MutableStateFlow<Result<RenderedChapter>>(Result.Failure(IllegalStateException("Not rendered yet")))
        .also { flow ->
            renderScope.launch(Dispatchers.IO) {
                val result = renderChapter(chapter, settings, width, height)
                flow.value = result
            }
        }.asStateFlow()

    /**
     * Renders a chapter asynchronously with callback for progressive rendering.
     * Useful for large chapters where initial content can be shown while pagination completes.
     */
    suspend fun renderChapterAsync(
        chapter: EpubChapter,
        settings: ReadingSettings,
        width: Int,
        height: Int,
        onProgress: (RenderProgress) -> Unit = {}
    ): Result<RenderedChapter> {
        return withContext(Dispatchers.IO) {
            try {
                if (width <= 0 || height <= 0) {
                    return@withContext Result.Failure(IllegalArgumentException("Invalid dimensions: ${width}x$height"))
                }

                val renderId = renderCounter.incrementAndGet()
                val deferred = CompletableDeferred<Result<RenderedChapter>>()
                pendingRenders[renderId] = deferred

                onProgress(RenderProgress.Started(renderId))

                // For async rendering, we could use WebView in a background thread pool
                // For now, do the full render and notify progress
                val html = buildHtmlForChapter(chapter, settings)
                onProgress(RenderProgress.HtmlGenerated(renderId, html.length))

                val renderedChapter = measureAndPaginate(html, width, height, settings)
                onProgress(RenderProgress.Completed(renderId, renderedChapter))

                pendingRenders.remove(renderId)
                Result.Success(renderedChapter)
            } catch (e: Exception) {
                Result.Failure(EpubRenderException("Failed to render chapter: ${e.message}", e))
            }
        }
    }

    /** Pre-render chapters for smoother scrolling */
    fun preRenderChapters(
        chapters: List<EpubChapter>,
        settings: ReadingSettings,
        width: Int,
        height: Int,
        onChapterRendered: (Int, Result<RenderedChapter>) -> Unit = { _, _ -> }
    ) {
        renderScope.launch(Dispatchers.IO) {
            chapters.forEachIndexed { index, chapter ->
                if (!renderScope.isActive) return@launch
                val result = renderChapter(chapter, settings, width, height)
                onChapterRendered(index, result)
            }
        }
    }

    /** Cancel all pending renders */
    fun cancelPendingRenders() {
        pendingRenders.values.forEach { it.complete(Result.Failure(CancellationException("Cancelled"))) }
        pendingRenders.clear()
    }

    /** Cleanup resources */
    fun shutdown() {
        cancelPendingRenders()
        renderScope.cancel()
        synchronized(webViewPoolLock) {
            webViewPool.forEach { it.destroy() }
            webViewPool.clear()
        }
    }

    private fun buildHtmlForChapter(chapter: EpubChapter, settings: ReadingSettings): String {
        val css = buildCss(settings)
        return """
            <!DOCTYPE html>
            <html dir="${if (settings.textAlignment == TextAlignment.Right) "rtl" else "ltr"}">
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
                <style>$css</style>
            </head>
            <body>
                ${chapter.htmlContent}
            </body>
            </html>
        """.trimIndent()
    }

    private fun buildCss(settings: ReadingSettings): String {
        val fontFamily = when (settings.fontFamily) {
            "System Default" -> "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, sans-serif"
            "Serif" -> "Georgia, 'Times New Roman', Times, serif"
            "Sans Serif" -> "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, sans-serif"
            "Monospace" -> "'SF Mono', 'Fira Code', 'JetBrains Mono', 'Cascadia Code', monospace"
            "Persian" -> "'Vazirmatn', 'Iran Sans', 'Sahel', 'Droid Arabic Noto', 'Amiri', serif"
            "Arabic" -> "'Droid Arabic Noto', 'Amiri', 'Noto Naskh Arabic', serif"
            else -> "'${settings.fontFamily}', sans-serif"
        }

        val (bgColor, textColor) = when (settings.theme) {
            ReadingTheme.Light -> "#FFFFFF" to "#000000"
            ReadingTheme.Dark -> "#1A1A1A" to "#E0E0E0"
            ReadingTheme.Sepia -> "#F4ECD8" to "#3A3328"
            ReadingTheme.Custom -> 
                settings.customBackgroundColor.toCssColor() to settings.customTextColor.toCssColor()
            ReadingTheme.System -> "#FFFFFF" to "#000000" // System theme handled by app
        }

        val textAlign = when (settings.textAlignment) {
            TextAlignment.Left -> "left"
            TextAlignment.Center -> "center"
            TextAlignment.Right -> "right"
            TextAlignment.Justified -> "justify"
        }

        // Detect content direction from language
        val contentDir = when (settings.fontFamily) {
            "Persian", "Arabic" -> "rtl"
            else -> "ltr"
        }

        val hyphens = if (settings.hyphenation) "auto" else "none"
        val indent = if (settings.justifyText && settings.paragraphIndent > 0) "${settings.paragraphIndent}px" else "0"

        val accentColor = settings.customAccentColor.toCssColor()
        val mutedTextColor = adjustColor(textColor, 0.7)
        val mutedBgColor = adjustColor(bgColor, 0.9)
        val borderColor = adjustColor(textColor, 0.3)

        return """
            * {
                box-sizing: border-box;
                margin: 0;
                padding: 0;
            }
            html {
                font-size: ${settings.fontSize}px;
                line-height: ${settings.lineHeight};
                -webkit-text-size-adjust: 100%;
                -moz-text-size-adjust: 100%;
                text-size-adjust: 100%;
                direction: $contentDir;
                unicode-bidi: embed;
            }
            @media (prefers-color-scheme: dark) {
                html:not([data-theme]) {
                    /* System theme - actual colors applied via WebView background */
                }
            }
            body {
                font-family: $fontFamily;
                font-size: 1rem;
                line-height: ${settings.lineHeight};
                color: $textColor;
                background-color: $bgColor;
                padding: ${settings.marginVertical}px ${settings.marginHorizontal}px;
                text-align: $textAlign;
                hyphens: $hyphens;
                -webkit-hyphens: $hyphens;
                -ms-hyphens: $hyphens;
                direction: $contentDir;
                unicode-bidi: embed;
                word-wrap: break-word;
                overflow-wrap: break-word;
            }
            @supports (text-align: justify) {
                body { text-align-last: left; }
            }
            p {
                margin: 0 0 ${settings.paragraphSpacing}px 0;
                text-indent: $indent;
                orphans: 2;
                widows: 2;
            }
            p:first-child,
            p:first-of-type {
                text-indent: 0;
            }
            h1, h2, h3, h4, h5, h6 {
                margin: 1.5em 0 0.5em 0;
                font-weight: 600;
                line-height: 1.3;
                text-indent: 0;
                page-break-after: avoid;
            }
            h1 { font-size: 2.5rem; }
            h2 { font-size: 2rem; }
            h3 { font-size: 1.75rem; }
            h4 { font-size: 1.5rem; }
            h5 { font-size: 1.25rem; }
            h6 { font-size: 1rem; }
            a {
                color: $accentColor;
                text-decoration: none;
                -webkit-tap-highlight-color: transparent;
            }
            a:hover { text-decoration: underline; }
            a:focus { outline: 2px solid $accentColor; outline-offset: 2px; }
            img, svg {
                max-width: 100%;
                height: auto;
                display: block;
                margin: 1em auto;
                page-break-inside: avoid;
            }
            figure {
                margin: 1em 0;
                page-break-inside: avoid;
            }
            figcaption {
                text-align: center;
                font-size: 0.875rem;
                color: $mutedTextColor;
                margin-top: 0.5em;
            }
            blockquote {
                margin: 1em 0;
                padding: 0.5em 1em;
                border-left: 4px solid $accentColor;
                font-style: italic;
                color: $mutedTextColor;
                page-break-inside: avoid;
            }
            code {
                font-family: monospace;
                font-size: 0.9em;
                background: $mutedBgColor;
                padding: 0.1em 0.3em;
                border-radius: 3px;
            }
            pre {
                overflow-x: auto;
                padding: 1em;
                background: $mutedBgColor;
                border-radius: 6px;
                margin: 1em 0;
                page-break-inside: avoid;
                font-size: 0.875rem;
                line-height: 1.5;
            }
            pre code {
                background: transparent;
                padding: 0;
                font-size: inherit;
            }
            ul, ol {
                margin: 1em 0;
                padding-left: 2em;
            }
            li { margin: 0.25em 0; }
            table {
                width: 100%;
                border-collapse: collapse;
                margin: 1em 0;
                font-size: 0.875rem;
                page-break-inside: auto;
            }
            th, td {
                border: 1px solid $borderColor;
                padding: 0.5em;
                text-align: left;
            }
            th { 
                background: $mutedBgColor; 
                font-weight: 600;
            }
            tr { page-break-inside: avoid; }
            hr {
                border: none;
                border-top: 1px solid $borderColor;
                margin: 2em 0;
                page-break-after: avoid;
            }
            /* Persian/Arabic typography */
            [dir="rtl"] {
                direction: rtl;
                unicode-bidi: embed;
                text-align: right;
            }
            [dir="rtl"] p {
                text-indent: 0;
            }
            [dir="rtl"] p:first-child,
            [dir="rtl"] p:first-of-type {
                text-indent: 0;
            }
            /* ZWNJ (U+200C) support - ensure proper rendering */
            .zwnj::before {
                content: "\\200C";
            }
            /* Arabic/Persian font features */
            [lang="fa"], [dir="rtl"] {
                font-feature-settings: "kern" 1, "liga" 1;
                font-variant-ligatures: common-ligatures;
            }
            /* MathML/SVG support */
            math, svg {
                max-width: 100%;
                overflow-x: auto;
            }
    }

    private fun measureAndPaginate(
        html: String,
        width: Int,
        height: Int,
        settings: ReadingSettings
    ): RenderedChapter {
        // Use a more accurate pagination algorithm based on CSS layout estimation
        // This is a simplified version - a production app would use WebView for exact measurement
        
        val contentWidth = width - settings.marginHorizontal * 2
        val contentHeight = height - settings.marginVertical * 2
        
        if (contentWidth <= 0 || contentHeight <= 0) {
            return RenderedChapter(
                htmlContent = html,
                pageCount = 1,
                pageOffsets = listOf(0),
                totalHeight = contentHeight
            )
        }

        // Estimate based on character count and layout
        val charWidth = settings.fontSize * 0.55 // Average character width ratio
        val lineHeight = settings.fontSize * settings.lineHeight
        val charsPerLine = (contentWidth / charWidth).toInt().coerceAtLeast(1)
        val linesPerPage = (contentHeight / lineHeight).toInt().coerceAtLeast(1)
        val charsPerPage = charsPerLine * linesPerPage

        // Remove HTML tags for character counting (rough estimation)
        val textContent = html
            .replace("<[^>]*>".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()

        val totalChars = textContent.length
        val totalPages = maxOf(1, (totalChars.toDouble() / charsPerPage).ceil().toInt())
        
        // Calculate page offsets (character position where each page starts)
        val pageOffsets = (0 until totalPages).map { i ->
            (i * charsPerPage).coerceAtMost(totalChars)
        }

        // Estimate total height
        val totalLines = (totalChars.toDouble() / charsPerLine).ceil().toInt()
        val totalHeight = (totalLines * lineHeight).toInt() + settings.marginVertical * 2

        return RenderedChapter(
            htmlContent = html,
            pageCount = totalPages,
            pageOffsets = pageOffsets,
            totalHeight = totalHeight
        )
    }

    private fun Int.toCssColor(): String {
        return String.format("#%06X", (this and 0xFFFFFF))
    }

    private fun adjustColor(hexColor: String, factor: Double): String {
        val color = hexColor.replace("#", "")
        if (color.length != 6) return hexColor
        val r = color.substring(0, 2).toInt(16)
        val g = color.substring(2, 4).toInt(16)
        val b = color.substring(4, 6).toInt(16)
        val newR = (r * factor).toInt().coerceIn(0, 255)
        val newG = (g * factor).toInt().coerceIn(0, 255)
        val newB = (b * factor).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", newR, newG, newB)
    }

    // WebView-based precise measurement (optional, for future enhancement)
    @Suppress("UNUSED_PARAMETER")
    private suspend fun measureWithWebView(
        html: String,
        width: Int,
        height: Int,
        settings: ReadingSettings
    ): PaginationResult {
        // This would create a WebView, load the HTML, and measure actual layout
        // Requires running on UI thread and is more complex
        // Returns PaginationResult(pageCount, pageOffsets, totalHeight)
        return PaginationResult(1, listOf(0), height)
    }

    private data class PaginationResult(
        val pageCount: Int,
        val pageOffsets: List<Int>,
        val totalHeight: Int
    )

    /** WebView configuration for measurement */
    private data class WebViewSettings(
        val userAgent: String,
        val defaultFontSize: Int,
        val minimumFontSize: Int
    )

    /** Render progress callback events */
    sealed interface RenderProgress {
        data class Started(val renderId: Int) : RenderProgress
        data class HtmlGenerated(val renderId: Int, val htmlLength: Int) : RenderProgress
        data class LayoutMeasured(val renderId: Int, val pageCount: Int) : RenderProgress
        data class Completed(val renderId: Int, val result: RenderedChapter) : RenderProgress
        data class Failed(val renderId: Int, val error: Throwable) : RenderProgress
    }

    /** Clear the render cache */
    fun clearCache() {
        renderCache.clear()
    }

    /** Get cache size for debugging */
    fun cacheSize(): Int = renderCache.size

    /** Invalidate cache entries for a specific chapter */
    fun invalidateChapterCache(chapterId: String) {
        val keysToRemove = renderCache.keys.filter { it.startsWith("$chapterId|") }
        keysToRemove.forEach { renderCache.remove(it) }
    }
}

class EpubRenderException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Extension for WebView-based pagination (optional advanced feature)
 * This would be used for pixel-perfect pagination but requires UI thread
 */
interface WebViewPaginationProvider {
    suspend fun paginate(
        html: String,
        width: Int,
        height: Int,
        settings: ReadingSettings
    ): Result<RenderedChapter>
}

/**
 * Default implementation using WebView for accurate measurement
 * Note: Must be called from a context with UI thread access
 */
class WebViewPaginationProviderImpl(
    private val context: Context
) : WebViewPaginationProvider {

    private val webViewPool = mutableListOf<WebView>()
    private val poolLock = Any()

    override suspend fun paginate(
        html: String,
        width: Int,
        height: Int,
        settings: ReadingSettings
    ): Result<RenderedChapter> {
        // This is a placeholder for the full WebView implementation
        // A complete implementation would:
        // 1. Get/borrow a WebView from pool
        // 2. Configure WebView settings
        // 3. Load HTML with custom CSS for pagination
        // 4. Use JavaScript to measure content and calculate page breaks
        // 5. Return precise RenderedChapter
        return Result.Failure(UnsupportedOperationException("WebView pagination not implemented"))
    }

    private fun createWebView(): WebView {
        val webView = WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                layoutAlgorithm = WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING
                defaultFontSize = 16
                minimumFontSize = 8
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
                // Security: Disable file access from file URLs
                setAllowFileAccess(false)
                setAllowFileAccessFromFileURLs(false)
                setAllowUniversalAccessFromFileURLs(false)
                // Security: Disable mixed content
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                // Security: Disable database storage
                databaseEnabled = false
                setGeolocationEnabled(false)
                setMediaPlaybackRequiresUserGesture(true)
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val url = request?.url.toString() ?: ""
                    // Block non-local URLs
                    if (url.startsWith("http://") || url.startsWith("https://")) {
                        return true // Block external URLs
                    }
                    return false
                }
            }
            setBackgroundColor(0x00000000)
        }
        return webView
    }

    private fun getWebView(): WebView {
        synchronized(poolLock) {
            return webViewPool.find { !it.isDestroyed } ?: createWebView().also { webViewPool.add(it) }
        }
    }

    private fun releaseWebView(webView: WebView) {
        // WebView goes back to pool automatically
    }

    fun shutdown() {
        synchronized(poolLock) {
            webViewPool.forEach { it.destroy() }
            webViewPool.clear()
        }
    }
}