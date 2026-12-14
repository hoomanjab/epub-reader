package com.epubreader.core.util

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.ContextCompat
import com.epubreader.core.domain.Quote
import com.epubreader.core.domain.QuoteTheme
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates quote images with themes, similar to the Quote Maker app.
 * Creates shareable images with the quote text, book info, and theme styling.
 */
object QuoteImageGenerator {

    private const val IMAGE_WIDTH = 1080
    private const val IMAGE_HEIGHT = 1350 // 4:5 ratio for Instagram
    private const val MARGIN = 80
    private const val QUOTE_MAX_WIDTH = IMAGE_WIDTH - 2 * MARGIN

    /**
     * Generates a bitmap for the quote with the specified theme.
     */
    fun generateQuoteBitmap(
        context: Context,
        quote: Quote,
        bookTitle: String,
        bookAuthor: String,
        theme: QuoteTheme = QuoteTheme.getByName(quote.themeName)
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(IMAGE_WIDTH, IMAGE_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Draw background
        drawBackground(canvas, theme)
        
        // Draw decorative elements
        drawDecorations(canvas, theme)
        
        // Draw quote text
        drawQuoteText(canvas, quote, theme)
        
        // Draw book info
        drawBookInfo(canvas, bookTitle, bookAuthor, theme)
        
        // Draw watermark/branding
        drawWatermark(canvas, theme)
        
        return bitmap
    }

    private fun drawBackground(canvas: Canvas, theme: QuoteTheme) {
        val backgroundPaint = Paint().apply {
            color = Color(theme.backgroundColor)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, IMAGE_WIDTH.toFloat(), IMAGE_HEIGHT.toFloat(), backgroundPaint)
        
        // Add subtle gradient overlay for depth
        val gradient = LinearGradient(
            0f, 0f,
            0f, IMAGE_HEIGHT.toFloat(),
            intArrayOf(
                Color(theme.backgroundColor),
                Color(theme.backgroundColor).copy(alpha = 0.95f)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        val gradientPaint = Paint().apply {
            shader = gradient
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, IMAGE_WIDTH.toFloat(), IMAGE_HEIGHT.toFloat(), gradientPaint)
    }

    private fun drawDecorations(canvas: Canvas, theme: QuoteTheme) {
        val accentPaint = Paint().apply {
            color = Color(theme.accentColor)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        
        // Top decorative line
        canvas.drawRoundRect(
            RectF(
                (IMAGE_WIDTH - 120).toFloat() / 2,
                120f,
                (IMAGE_WIDTH + 120).toFloat() / 2,
                124f
            ),
            2f, 2f, accentPaint
        )
        
        // Bottom decorative line
        canvas.drawRoundRect(
            RectF(
                (IMAGE_WIDTH - 120).toFloat() / 2,
                (IMAGE_HEIGHT - 124).toFloat(),
                (IMAGE_WIDTH + 120).toFloat() / 2,
                (IMAGE_HEIGHT - 120).toFloat()
            ),
            2f, 2f, accentPaint
        )
        
        // Corner accents
        val cornerSize = 40f
        val cornerPaint = Paint().apply {
            color = Color(theme.borderColor)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        
        // Top-left corner
        canvas.drawPath(
            Path().apply {
                moveTo(MARGIN, MARGIN + cornerSize)
                lineTo(MARGIN, MARGIN)
                lineTo(MARGIN + cornerSize, MARGIN)
            },
            cornerPaint
        )
        
        // Top-right corner
        canvas.drawPath(
            Path().apply {
                moveTo(IMAGE_WIDTH - MARGIN - cornerSize, MARGIN)
                lineTo(IMAGE_WIDTH - MARGIN, MARGIN)
                lineTo(IMAGE_WIDTH - MARGIN, MARGIN + cornerSize)
            },
            cornerPaint
        )
        
        // Bottom-left corner
        canvas.drawPath(
            Path().apply {
                moveTo(MARGIN, IMAGE_HEIGHT - MARGIN - cornerSize)
                lineTo(MARGIN, IMAGE_HEIGHT - MARGIN)
                lineTo(MARGIN + cornerSize, IMAGE_HEIGHT - MARGIN)
            },
            cornerPaint
        )
        
        // Bottom-right corner
        canvas.drawPath(
            Path().apply {
                moveTo(IMAGE_WIDTH - MARGIN - cornerSize, IMAGE_HEIGHT - MARGIN)
                lineTo(IMAGE_WIDTH - MARGIN, IMAGE_HEIGHT - MARGIN)
                lineTo(IMAGE_WIDTH - MARGIN, IMAGE_HEIGHT - MARGIN - cornerSize)
            },
            cornerPaint
        )
    }

    private fun drawQuoteText(canvas: Canvas, quote: Quote, theme: QuoteTheme) {
        val textPaint = TextPaint().apply {
            color = Color(theme.textColor)
            textSize = 42f
            isAntiAlias = true
            typeface = Typeface.create("serif", Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        
        // Add opening quote mark
        val quoteText = "“${quote.selectedText}”"
        
        // Calculate layout
        val layout = StaticLayout.Builder.obtain(quoteText, 0, quoteText.length, textPaint, QUOTE_MAX_WIDTH)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(8f, 1.2f)
            .setIncludePad(true)
            .build()
        
        // Center vertically
        val textHeight = layout.height
        val startY = (IMAGE_HEIGHT - textHeight) / 2f - 60f
        
        canvas.save()
        canvas.translate(IMAGE_WIDTH / 2f, startY)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawBookInfo(canvas: Canvas, bookTitle: String, bookAuthor: String, theme: QuoteTheme) {
        val infoPaint = TextPaint().apply {
            color = Color(theme.textColor).copy(alpha = 0.7f)
            textSize = 24f
            isAntiAlias = true
            typeface = Typeface.create("sans-serif", Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        
        val bookInfo = "— $bookTitle, $bookAuthor"
        
        val layout = StaticLayout.Builder.obtain(bookInfo, 0, bookInfo.length, infoPaint, QUOTE_MAX_WIDTH)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(true)
            .build()
        
        val startY = IMAGE_HEIGHT - MARGIN - 80f - layout.height
        
        canvas.save()
        canvas.translate(IMAGE_WIDTH / 2f, startY)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawWatermark(canvas: Canvas, theme: QuoteTheme) {
        val watermarkPaint = TextPaint().apply {
            color = Color(theme.textColor).copy(alpha = 0.3f)
            textSize = 16f
            isAntiAlias = true
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        
        val watermark = "EpubReader"
        val layout = StaticLayout.Builder.obtain(watermark, 0, watermark.length, watermarkPaint, QUOTE_MAX_WIDTH)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(true)
            .build()
        
        val startY = IMAGE_HEIGHT - MARGIN - 20f
        
        canvas.save()
        canvas.translate(IMAGE_WIDTH / 2f, startY)
        layout.draw(canvas)
        canvas.restore()
    }

    /**
     * Saves the quote image to the device's Pictures directory.
     */
    fun saveQuoteImage(
        context: Context,
        quote: Quote,
        bookTitle: String,
        bookAuthor: String,
        theme: QuoteTheme = QuoteTheme.getByName(quote.themeName)
    ): File? {
        val bitmap = generateQuoteBitmap(context, quote, bookTitle, bookAuthor, theme)
        
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val appDir = File(picturesDir, "EpubReader/Quotes")
        if (!appDir.exists()) {
            appDir.mkdirs()
        }
        
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "quote_${quote.id.substring(0, 8)}_$timestamp.png"
        val file = File(appDir, fileName)
        
        return try {
            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            }
            file
        } catch (e: Exception) {
            Log.e("QuoteImageGenerator", "Failed to save quote image", e)
            null
        }
    }

    /**
     * Shares the quote image using Android's share intent.
     */
    fun shareQuoteImage(
        context: Context,
        quote: Quote,
        bookTitle: String,
        bookAuthor: String,
        theme: QuoteTheme = QuoteTheme.getByName(quote.themeName)
    ) {
        val bitmap = generateQuoteBitmap(context, quote, bookTitle, bookAuthor, theme)
        
        val cacheDir = context.cacheDir
        val file = File(cacheDir, "quote_share_${quote.id}.png")
        
        try {
            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            }
            
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            
            val shareIntent = android.content.Intent().apply {
                action = android.content.Intent.ACTION_SEND
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                type = "image/png"
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(android.content.Intent.EXTRA_TEXT, "\"${quote.selectedText}\"\n— $bookTitle, $bookAuthor\n\nShared from EpubReader")
            }
            
            context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Quote"))
        } catch (e: Exception) {
            Log.e("QuoteImageGenerator", "Failed to share quote image", e)
        }
    }
}