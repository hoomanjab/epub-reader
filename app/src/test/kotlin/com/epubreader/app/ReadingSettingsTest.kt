package com.epubreader.app

import androidx.compose.ui.graphics.Color
import com.epubreader.core.domain.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ReadingSettingsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `ReadingSettings default values`() {
        val settings = ReadingSettings()

        assertEquals("System Default", settings.fontFamily)
        assertEquals(18, settings.fontSize)
        assertEquals(1.5f, settings.lineHeight, 0.001f)
        assertEquals(24, settings.marginHorizontal)
        assertEquals(16, settings.marginVertical)
        assertEquals(ReadingTheme.System, settings.theme)
        assertEquals(Color.White.toArgb(), settings.customBackgroundColor)
        assertEquals(Color.Black.toArgb(), settings.customTextColor)
        assertEquals(Color.Blue.toArgb(), settings.customAccentColor)
        assertEquals(TextAlignment.Justified, settings.textAlignment)
        assertEquals(PageTurnAnimation.Slide, settings.pageTurnAnimation)
        assertTrue(settings.keepScreenOn)
        assertTrue(settings.showPageNumbers)
        assertTrue(settings.showProgressBar)
        assertTrue(settings.enableSwipeNavigation)
        assertTrue(settings.enableTapNavigation)
        assertFalse(settings.hyphenation)
        assertTrue(settings.justifyText)
        assertEquals(0, settings.paragraphIndent)
        assertEquals(8, settings.paragraphSpacing)
    }

    @Test
    fun `ReadingSettings custom values serialize and deserialize`() {
        val settings = ReadingSettings(
            fontFamily = "Georgia",
            fontSize = 22,
            lineHeight = 1.8f,
            marginHorizontal = 32,
            marginVertical = 24,
            theme = ReadingTheme.Dark,
            customBackgroundColor = 0xFF121212.toInt(),
            customTextColor = 0xFFFFFFFF.toInt(),
            customAccentColor = 0xFFBB86FC.toInt(),
            textAlignment = TextAlignment.Left,
            pageTurnAnimation = PageTurnAnimation.Curl,
            keepScreenOn = false,
            showPageNumbers = false,
            showProgressBar = false,
            enableSwipeNavigation = false,
            enableTapNavigation = false,
            hyphenation = true,
            justifyText = false,
            paragraphIndent = 16,
            paragraphSpacing = 16
        )

        val jsonString = json.encodeToString(settings)
        val decoded = json.decodeFromString<ReadingSettings>(jsonString)

        assertEquals(settings.fontFamily, decoded.fontFamily)
        assertEquals(settings.fontSize, decoded.fontSize)
        assertEquals(settings.lineHeight, decoded.lineHeight, 0.001f)
        assertEquals(settings.marginHorizontal, decoded.marginHorizontal)
        assertEquals(settings.marginVertical, decoded.marginVertical)
        assertEquals(settings.theme, decoded.theme)
        assertEquals(settings.customBackgroundColor, decoded.customBackgroundColor)
        assertEquals(settings.customTextColor, decoded.customTextColor)
        assertEquals(settings.customAccentColor, decoded.customAccentColor)
        assertEquals(settings.textAlignment, decoded.textAlignment)
        assertEquals(settings.pageTurnAnimation, decoded.pageTurnAnimation)
        assertEquals(settings.keepScreenOn, decoded.keepScreenOn)
        assertEquals(settings.showPageNumbers, decoded.showPageNumbers)
        assertEquals(settings.showProgressBar, decoded.showProgressBar)
        assertEquals(settings.enableSwipeNavigation, decoded.enableSwipeNavigation)
        assertEquals(settings.enableTapNavigation, decoded.enableTapNavigation)
        assertEquals(settings.hyphenation, decoded.hyphenation)
        assertEquals(settings.justifyText, decoded.justifyText)
        assertEquals(settings.paragraphIndent, decoded.paragraphIndent)
        assertEquals(settings.paragraphSpacing, decoded.paragraphSpacing)
    }

    @Test
    fun `ReadingTheme enum serialization`() {
        val themes = listOf(
            ReadingTheme.Light,
            ReadingTheme.Dark,
            ReadingTheme.Sepia,
            ReadingTheme.System,
            ReadingTheme.Custom
        )

        for (theme in themes) {
            val jsonString = json.encodeToString(theme)
            val decoded = json.decodeFromString<ReadingTheme>(jsonString)
            assertEquals(theme, decoded)
        }
    }

    @Test
    fun `TextAlignment enum serialization`() {
        val alignments = listOf(
            TextAlignment.Left,
            TextAlignment.Center,
            TextAlignment.Right,
            TextAlignment.Justified
        )

        for (alignment in alignments) {
            val jsonString = json.encodeToString(alignment)
            val decoded = json.decodeFromString<TextAlignment>(jsonString)
            assertEquals(alignment, decoded)
        }
    }

    @Test
    fun `PageTurnAnimation enum serialization`() {
        val animations = listOf(
            PageTurnAnimation.None,
            PageTurnAnimation.Slide,
            PageTurnAnimation.Curl,
            PageTurnAnimation.Fade
        )

        for (animation in animations) {
            val jsonString = json.encodeToString(animation)
            val decoded = json.decodeFromString<PageTurnAnimation>(jsonString)
            assertEquals(animation, decoded)
        }
    }

    @Test
    fun `ReadingSettings copy with modifications`() {
        val original = ReadingSettings()
        val modified = original.copy(
            fontSize = 24,
            theme = ReadingTheme.Dark,
            fontFamily = "Monospace"
        )

        assertEquals(24, modified.fontSize)
        assertEquals(ReadingTheme.Dark, modified.theme)
        assertEquals("Monospace", modified.fontFamily)
        // Other values should remain default
        assertEquals(original.lineHeight, modified.lineHeight)
        assertEquals(original.marginHorizontal, modified.marginHorizontal)
    }

    @Test
    fun `ReadingSettings equality`() {
        val settings1 = ReadingSettings(fontSize = 20, theme = ReadingTheme.Light)
        val settings2 = ReadingSettings(fontSize = 20, theme = ReadingTheme.Light)
        val settings3 = ReadingSettings(fontSize = 18, theme = ReadingTheme.Light)

        assertEquals(settings1, settings2)
        assertNotEquals(settings1, settings3)
    }

    @Test
    fun `ReadingSettings hashCode consistency`() {
        val settings1 = ReadingSettings(fontSize = 20, theme = ReadingTheme.Light)
        val settings2 = ReadingSettings(fontSize = 20, theme = ReadingTheme.Light)

        assertEquals(settings1.hashCode(), settings2.hashCode())
    }

    @Test
    fun `ReadingSettings toString contains key values`() {
        val settings = ReadingSettings(fontSize = 20, theme = ReadingTheme.Dark)
        val str = settings.toString()

        assertTrue(str.contains("fontSize=20"))
        assertTrue(str.contains("theme=Dark"))
    }
}