package com.epubreader.ui.theme

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.Window
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.pow

/** ---------- Seed color extraction (wallpaper / dynamic color) ---------- */

/**
 * Samples the device wallpaper center region and returns a representative vivid
 * seed color, or null when no wallpaper/bitmap is available.
 */
private fun wallpaperSeedColor(context: Context): Int? {
    return try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        val wallpaperManager = WallpaperManager.getInstance(context)
        val drawable = wallpaperManager.drawable
        val bitmap = (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
            ?: Bitmap.createBitmap(1, 1, Bitmap.Config.RGB_565)
        val sample = Bitmap.createScaledBitmap(bitmap, 80, 80, false)
        val pixels = IntArray(80 * 80)
        sample.getPixels(pixels, 0, 80, 0, 0, 80, 80)

        var r = 0L; var g = 0L; var b = 0L; var count = 0L
        for (y in 30 until 50) {
            for (x in 30 until 50) {
                val p = pixels[y * 80 + x]
                if (AndroidColor.alpha(p) < 128) continue
                val rr = AndroidColor.red(p).toInt()
                val gg = AndroidColor.green(p).toInt()
                val bb = AndroidColor.blue(p).toInt()
                if (Math.abs(rr - gg) < 10 && Math.abs(gg - bb) < 10) continue // near-gray
                r += rr; g += gg; b += bb; count++
            }
        }
        if (count == 0L) null else Color(rgb = ((r / count).toInt() shl 16) or ((g / count).toInt() shl 8) or (b / count).toInt()).toArgb()
    } catch (_: Exception) {
        null
    }
}

/**
 * Builds a Material You style scheme from a seed color.
 * Uses tonal color containers so surfaces stay legible on both light/dark.
 */
private fun seedToScheme(seed: Int, isDark: Boolean): androidx.compose.material3.ColorScheme {
    fun blend(intColor: Int, withWhite: Boolean, alpha: Float): Int {
        val a = alpha.coerceIn(0f, 1f)
        val baseR = AndroidColor.red(intColor); val baseG = AndroidColor.green(intColor); val baseB = AndroidColor.blue(intColor)
        val t = if (withWhite) 255 else 0
        return Color(
            ((baseR * (1 - a) + t * a) + 0.5f).toInt(),
            ((baseG * (1 - a) + t * a) + 0.5f).toInt(),
            ((baseB * (1 - a) + t * a) + 0.5f).toInt()
        ).toArgb()
    }

    fun luminance(c: Int): Double {
        val r = AndroidColor.red(c) / 255.0
        val g = AndroidColor.green(c) / 255.0
        val b = AndroidColor.blue(c) / 255.0
        fun lin(comp: Double): Double = if (comp <= 0.03928) comp / 12.92 else ((comp + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }
    val onSeed = if (luminance(seed) > 0.179) Color.Black else Color.White

    val primaryContainer = blend(seed, withWhite = !isDark, alpha = if (isDark) 0.15f else 0.6f)
    val secondary = blend(seed, withWhite = true, alpha = 0.35f)
    val secondaryContainer = blend(seed, withWhite = !isDark, alpha = if (isDark) 0.12f else 0.55f)

    return if (isDark) {
        darkColorScheme(
            primary = Color(seed),
            secondary = Color(secondary),
            tertiary = Color(
                (AndroidColor.red(seed) + 90).coerceAtMost(255),
                (AndroidColor.green(seed) + 40).coerceAtMost(255),
                (AndroidColor.blue(seed) - 30).coerceAtLeast(0)
            ),
            surface = Color(0xFF141417),
            background = Color(0xFF0E0E10),
            onPrimary = onSeed,
            onSecondary = Color.Black,
            onTertiary = Color.Black,
            onSurface = Color.White,
            onBackground = Color.White,
            surfaceContainer = Color(primaryContainer),
            surfaceContainerHigh = Color(blend(seed, withWhite = true, alpha = 0.08f)),
            surfaceContainerHighest = Color(blend(seed, withWhite = true, alpha = 0.06f)),
            surfaceContainerLow = Color(0xFF1A1A20),
            surfaceContainerLowest = Color(0xFF0E0E10),
            surfaceDim = Color(0xFF0C0C10),
            surfaceBright = Color(0xFF202026),
            outline = Color(blend(seed, withWhite = true, alpha = 0.25f)),
            outlineVariant = Color(blend(seed, withWhite = true, alpha = 0.12f)),
            inverseSurface = Color(0xFFEAEAF0),
            inverseOnSurface = Color(0xFF141417),
            inversePrimary = Color(0xFF8CC3DE),
            error = Color(0xFFEF9A9A),
            errorContainer = Color(0xFF4A1A16),
            onError = Color.Black,
            onErrorContainer = Color(0xFFEF9A9A)
        )
    } else {
        lightColorScheme(
            primary = Color(seed),
            secondary = Color(secondary),
            tertiary = Color(
                (AndroidColor.red(seed) + 90).coerceAtMost(255),
                (AndroidColor.green(seed) + 40).coerceAtMost(255),
                (AndroidColor.blue(seed) - 30).coerceAtLeast(0)
            ),
            surface = Color(0xFFFAFFFF),
            background = Color.White,
            onPrimary = onSeed,
            onSecondary = Color.Black,
            onTertiary = Color.Black,
            onSurface = Color(0xFF1C1C1E),
            onBackground = Color(0xFF1C1C1E),
            surfaceContainer = Color(primaryContainer),
            surfaceContainerHigh = Color(blend(seed, withWhite = false, alpha = 0.08f)),
            surfaceContainerHighest = Color(blend(seed, withWhite = false, alpha = 0.05f)),
            surfaceContainerLow = Color.White,
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFF2F4F8),
            surfaceBright = Color(0xFFFFFFFF),
            outline = Color(blend(seed, withWhite = false, alpha = 0.18f)),
            outlineVariant = Color(blend(seed, withWhite = false, alpha = 0.08f)),
            inverseSurface = Color(0xFF313136),
            inverseOnSurface = Color(0xFFFAFFFF),
            inversePrimary = Color(0xFF8CC3DE),
            error = Color(0xFFB3261E),
            errorContainer = Color(0xFFFDECEA),
            onError = Color.White,
            onErrorContainer = Color(0xFFB3261E)
        )
    }
}

/** ---------- Built-in schemes ---------- */

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0F628E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E6F2),
    onPrimaryContainer = Color(0xFF003B5A),
    secondary = Color(0xFF4A7A9A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EEF5),
    onSecondaryContainer = Color(0xFF1A3A50),
    tertiary = Color(0xFFB89A5E),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFFF1E7D4),
    onTertiaryContainer = Color(0xFF5C4A2B),
    surface = Color(0xFFFAFFFF),
    surfaceContainerHighest = Color(0xFFF0F4F8),
    surfaceDim = Color(0xFFF2F4F8),
    surfaceBright = Color.White,
    background = Color.White,
    onSurface = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF4A5560),
    onBackground = Color(0xFF1C1C1E),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    inverseSurface = Color(0xFF313136),
    inverseOnSurface = Color(0xFFFAFFFF),
    inversePrimary = Color(0xFF8CC3DE),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFDECEA),
    onError = Color.White,
    onErrorContainer = Color(0xFFB3261E)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8CC3DE),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF204A6B),
    onPrimaryContainer = Color(0xFFD7E6F2),
    secondary = Color(0xFF6B9CBF),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF334A5A),
    onSecondaryContainer = Color(0xFFE3EEF5),
    tertiary = Color(0xFFD4C4A8),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF4A3D28),
    onTertiaryContainer = Color(0xFFF1E7D4),
    surface = Color(0xFF141417),
    surfaceContainerHighest = Color(0xFF1E1E26),
    surfaceDim = Color(0xFF0E0E10),
    surfaceBright = Color(0xFF1E1E26),
    background = Color(0xFF0E0E10),
    onSurface = Color(0xFFEAEAF0),
    onSurfaceVariant = Color(0xFF9CA5B0),
    onBackground = Color(0xFFEAEAF0),
    outline = Color(0xFF3A3A44),
    outlineVariant = Color(0xFF2A2A32),
    inverseSurface = Color(0xFFEAEAF0),
    inverseOnSurface = Color(0xFF141417),
    inversePrimary = Color(0xFF0F628E),
    error = Color(0xFFEF9A9A),
    errorContainer = Color(0xFF4A1A16),
    onError = Color.Black,
    onErrorContainer = Color(0xFFEF9A9A)
)

private val SepiaColorScheme = lightColorScheme(
    primary = Color(0xFF8B602E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6EBCC),
    onPrimaryContainer = Color(0xFF5D4218),
    secondary = Color(0xFFA67C46),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFE2D2),
    onSecondaryContainer = Color(0xFF5E471E),
    tertiary = Color(0xFFB89A5E),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFFFBF3E4),
    onTertiaryContainer = Color(0xFF5C4A2B),
    surface = Color(0xFFF7EFDF),
    surfaceContainerHighest = Color(0xFFE9DEC6),
    surfaceDim = Color(0xFFEDE3CC),
    surfaceBright = Color(0xFFF7EFDF),
    background = Color(0xFFFBF5E8),
    onSurface = Color(0xFF4A3B26),
    onSurfaceVariant = Color(0xFF8F7A57),
    onBackground = Color(0xFF4A3B26),
    outline = Color(0xFFD8C8A8),
    outlineVariant = Color(0xFFECE2CE),
    inverseSurface = Color(0xFF5C4A2B),
    inverseOnSurface = Color(0xFFF7EFDF),
    inversePrimary = Color(0xFFD0A86B),
    error = Color(0xFF9C4B26),
    errorContainer = Color(0xFFFBEADE),
    onError = Color.White,
    onErrorContainer = Color(0xFF9C4B26)
)

enum class AppTheme {
    Light, Dark, Sepia, System, Custom, Dynamic
}

/**
 * Theme composable. Supports static Light/Dark/Sepia and Material You
 * [AppTheme.Dynamic] schemes seeded from the wallpaper (API 31+).
 *
 * @param theme user selected theme
 * @param darkTheme whether the system is currently dark (used for System/Dynamic)
 * @param context required when [theme] == [AppTheme.Dynamic] to sample the wallpaper
 * @param seedOverride optional manual seed color (e.g. from a user color picker)
 */
@Composable
fun EpubReaderTheme(
    theme: AppTheme = AppTheme.System,
    darkTheme: Boolean = false,
    context: Context? = null,
    seedOverride: Int? = null,
    content: @Composable () -> Unit
) {
    val dynamicScheme = if (theme == AppTheme.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val seed = seedOverride ?: wallpaperSeedColor(context ?: throw IllegalStateException(
            "context is required for dynamic theme"
        ))
        seed?.let { dynamicSchemeOf(it, darkTheme) }
    } else null

    val colorScheme = when (theme) {
        AppTheme.Light -> LightColorScheme
        AppTheme.Dark -> DarkColorScheme
        AppTheme.Sepia -> SepiaColorScheme
        AppTheme.System -> if (darkTheme) DarkColorScheme else LightColorScheme
        AppTheme.Custom -> if (darkTheme) DarkColorScheme else LightColorScheme // Custom colors applied in WebView
        AppTheme.Dynamic -> dynamicScheme ?: if (darkTheme) DarkColorScheme else LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EpubTypography,
        content = content
    )
}

/**
 * Applies platform dynamic color to an [Activity] on API 31+ when
 * `androidx.core.content.DynamicColorsCompat` is present; otherwise falls back
 * silently to the static theme.
 */
@Suppress("DEPRECATION")
fun Activity.applyDynamicColorIfAvailable(isDark: Boolean = false) {
    try {
        val clazz = Class.forName("androidx.core.content.DynamicColorsCompat")
        val method = clazz.getMethod("applyToActivityIfAvailable", Activity::class.java, Boolean::class.javaObjectType)
        method.invoke(null, this, isDark)
    } catch (_: Exception) {
        // Dynamic color unavailable on this device/fall back to static theme.
    }
}

private fun dynamicSchemeOf(seed: Int, isDark: Boolean): androidx.compose.material3.ColorScheme =
    seedToScheme(seed, isDark)

/** ---------- Refined typography scale (Material 3 2021) ---------- */

val EpubTypography = androidx.compose.material3.Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 45.sp, lineHeight = 52.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp, lineHeight = 44.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp, lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp, lineHeight = 36.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp
    )
)

private val TextStyle = androidx.compose.material3.TextStyle

// Convenience accessor used across the UI layer
val ColorScheme: androidx.compose.material3.ColorScheme get() =
    androidx.compose.material3.MaterialTheme.colorScheme
