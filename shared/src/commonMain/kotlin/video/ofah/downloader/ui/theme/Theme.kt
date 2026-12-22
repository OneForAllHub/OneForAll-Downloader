package video.ofah.downloader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import video.ofah.downloader.resources.Res
import video.ofah.downloader.resources.vazirmatn_bold
import video.ofah.downloader.resources.vazirmatn_medium
import video.ofah.downloader.resources.vazirmatn_regular

/** Brand colours shared by both themes (mirrors the reference app's white + blue design). */
object Brand {
    val Blue = Color(0xFF067EFF)
    val Purple = Color(0xFF7C4DFF)
    val Violet = Color(0xFF067EFF)
    val Pink = Color(0xFFEC4899)
    val Rose = Color(0xFFFF4D8D)
    val Orange = Color(0xFFFF9F0A)
    val Mint = Color(0xFF0DAC08)
    val Red = Color(0xFFFF3B30)
    val Gold = Color(0xFFFFB300)

    /** Light lavender pill background used across the reference UI. */
    val Lavender = Color(0xFFEEF1FB)
    val BannerPink = Color(0xFFFFE3DF)
    val FabGray = Color(0xFFA9AEB8)
    val FabRed = Color(0xFFFF3B30)
    val MutedIcon = Color(0xFF7D8EAF)

    val Gradient = listOf(Color(0xFF067EFF), Color(0xFF2F8CFF))
    val GradientPrimary = listOf(Color(0xFF067EFF), Color(0xFF2F8CFF))
    val GradientVault = listOf(Color(0xFFFFB020), Color(0xFFFF8A00))
    val GradientMint = listOf(Color(0xFF0DAC08), Color(0xFF22C1A4))
}

data class OfahPalette(
    val dark: Boolean,
    val bg: Color,
    val bgAlt: Color,
    val surface: Color,
    val surfaceHi: Color,
    val surfaceSunken: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
)

val DarkPalette = OfahPalette(
    dark = true,
    bg = Color(0xFF0E1015),
    bgAlt = Color(0xFF0E1015),
    surface = Color(0xFF161A22),
    surfaceHi = Color(0xFF1E2738),
    surfaceSunken = Color(0xFF12151C),
    border = Color(0xFF232A36),
    borderStrong = Color(0xFF333D4F),
    text = Color(0xFFF4F6FA),
    textSecondary = Color(0xFFA9B4C8),
    textMuted = Color(0xFF7D8EAF),
    primary = Color(0xFF2F95FF),
    accent = Color(0xFFFF453A),
    success = Color(0xFF2DD4A7),
    warning = Color(0xFFFFA63D),
    danger = Color(0xFFFF5C6C),
)

val LightPalette = OfahPalette(
    dark = false,
    bg = Color(0xFFFFFFFF),
    bgAlt = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceHi = Color(0xFFEEF1FB),
    surfaceSunken = Color(0xFFF4F5FA),
    border = Color(0xFFECEEF3),
    borderStrong = Color(0xFFD8DDE8),
    text = Color(0xFF141518),
    textSecondary = Color(0xFF565C6E),
    textMuted = Color(0xFF7D8EAF),
    primary = Color(0xFF067EFF),
    accent = Color(0xFFFF3B30),
    success = Color(0xFF0DAC08),
    warning = Color(0xFFFF9F0A),
    danger = Color(0xFFFF3B30),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

object OfahTheme {
    val palette: OfahPalette
        @Composable get() = LocalPalette.current
}

@Composable
fun rememberOfahFontFamily(): FontFamily {
    return FontFamily(
        Font(Res.font.vazirmatn_regular, FontWeight.Normal),
        Font(Res.font.vazirmatn_medium, FontWeight.Medium),
        Font(Res.font.vazirmatn_bold, FontWeight.Bold),
    )
}

@Composable
fun OfahTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val font = rememberOfahFontFamily()
    val typography = remember(font) {
        Typography(
            displaySmall = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 40.sp),
            headlineMedium = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
            headlineSmall = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 28.sp),
            titleLarge = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp),
            titleMedium = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, lineHeight = 23.sp),
            titleSmall = TextStyle(fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 21.sp),
            bodyLarge = TextStyle(fontFamily = font, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 23.sp),
            bodyMedium = TextStyle(fontFamily = font, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 21.sp),
            bodySmall = TextStyle(fontFamily = font, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
            labelLarge = TextStyle(fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
            labelMedium = TextStyle(fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, lineHeight = 18.sp),
            labelSmall = TextStyle(fontFamily = font, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
        )
    }
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            secondary = palette.accent,
            onSecondary = Color.White,
            tertiary = Brand.Orange,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceHi,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderStrong,
            error = palette.danger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            secondary = palette.accent,
            onSecondary = Color.White,
            tertiary = Brand.Orange,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceHi,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderStrong,
            error = palette.danger,
            onError = Color.White,
        )
    }
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalContentColor provides palette.text,
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
