package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.model.TransparencyMode
import com.example.model.WatercolorPreset
import com.example.model.WatercolorThemeConfig
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

@Immutable
data class WatercolorTokens(
    val config: WatercolorThemeConfig,
    val isDeepMode: Boolean,
    val primaryColor: Color,
    val primaryDeep: Color,
    val primaryTextColor: Color,
    val onPrimaryColor: Color,
    val primaryWash: Color,
    val accentColor: Color,
    val accentTextColor: Color,
    val accentWash: Color,
    val tertiaryWash: Color,
    val paperBase: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val topBarSurface: Color,
    val navBarSurface: Color,
    val sheetSurface: Color,
    val glassStroke: Color,
    val hairlineStroke: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val contrastRatio: Float,
    val contrastBadge: String
)

val LocalWatercolorTokens = staticCompositionLocalOf {
    buildWatercolorTokens(WatercolorThemeConfig())
}

val GalleryShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * WCAG 2.1 relative luminance contrast ratio between two colors (1.0 .. 21.0).
 */
fun wcagContrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Picks the highest-contrast readable ink tone (deep slate or crisp white) over any blended surface.
 */
private fun adaptiveInk(effectiveSurface: Color, preferDark: Boolean): Pair<Color, Color> {
    val darkInk = Color(0xFF0E1520)
    val lightInk = Color(0xFFF6F9FC)
    val darkRatio = wcagContrastRatio(darkInk, effectiveSurface)
    val lightRatio = wcagContrastRatio(lightInk, effectiveSurface)
    return if (preferDark && darkRatio >= 4.5f || darkRatio >= lightRatio) {
        darkInk to Color(0xFF334155)
    } else {
        lightInk to Color(0xFFCBD5E1)
    }
}

fun buildWatercolorTokens(config: WatercolorThemeConfig): WatercolorTokens {
    val hueA = ((config.primaryHue % 360f) + 360f) % 360f
    val hueB = ((config.accentHue % 360f) + 360f) % 360f
    val midHue = ((hueA + 46f) % 360f)
    val isPaperInk = config.preset == WatercolorPreset.PAPER_INK
    val isDeep = config.transparencyMode == TransparencyMode.DEEP
    val opacity = config.washOpacity.coerceIn(0.08f, 0.35f)

    if (!isDeep) {
        // --- LIGHT TRANSPARENCY MODE ---
        // Soft, airy frosted watercolor washes over crisp paper white with deepened readable ink.
        val satBase = if (isPaperInk) 0.18f else 0.56f
        val accentSat = if (isPaperInk) 0.28f else 0.54f

        val primary = Color.hsl(hueA, satBase, 0.38f)
        val primaryDeep = Color.hsl(hueA, (satBase + 0.10f).coerceAtMost(0.75f), 0.25f)
        val accent = Color.hsl(hueB, accentSat, 0.42f)

        val primaryWash = Color.hsl(hueA, if (isPaperInk) 0.14f else 0.60f, 0.72f, alpha = opacity)
        val accentWash = Color.hsl(hueB, if (isPaperInk) 0.18f else 0.58f, 0.78f, alpha = opacity * 0.90f)
        val tertiaryWash = Color.hsl(midHue, if (isPaperInk) 0.12f else 0.48f, 0.80f, alpha = opacity * 0.65f)

        val paperBase = Color.hsl(
            hue = hueA,
            saturation = if (isPaperInk) 0.06f else 0.16f,
            lightness = 0.975f
        )

        val glassAlpha = (0.82f - opacity * 0.34f).coerceIn(0.64f, 0.88f)
        val glassSurface = Color.White.copy(alpha = glassAlpha)
        val glassSurfaceStrong = Color.White.copy(alpha = (glassAlpha + 0.12f).coerceAtMost(0.95f))
        val topBarSurface = Color.White.copy(alpha = (glassAlpha + 0.08f).coerceAtMost(0.93f))
        val navBarSurface = Color.White.copy(alpha = (glassAlpha + 0.10f).coerceAtMost(0.94f))
        val sheetSurface = Color(0xFFFAFBFD).copy(alpha = 0.96f)

        val blendedCardBg = glassSurface.compositeOver(primaryWash.compositeOver(paperBase))
        val (inkPrimary, inkSecondary) = adaptiveInk(blendedCardBg, preferDark = true)
        val inkTertiary = inkSecondary.copy(alpha = 0.82f)
        val contrast = wcagContrastRatio(inkPrimary, blendedCardBg)
        val badge = String.format(Locale.getDefault(), "%.1f:1 %s", contrast, if (contrast >= 7f) "AAA" else "AA")

        val onPrimary = if (wcagContrastRatio(Color.White, primary) >= 4.5f) Color.White else Color(0xFF0E1520)

        return WatercolorTokens(
            config = config,
            isDeepMode = false,
            primaryColor = primary,
            primaryDeep = primaryDeep,
            primaryTextColor = primaryDeep,
            onPrimaryColor = onPrimary,
            primaryWash = primaryWash,
            accentColor = accent,
            accentTextColor = Color.hsl(hueB, accentSat, 0.34f),
            accentWash = accentWash,
            tertiaryWash = tertiaryWash,
            paperBase = paperBase,
            glassSurface = glassSurface,
            glassSurfaceStrong = glassSurfaceStrong,
            topBarSurface = topBarSurface,
            navBarSurface = navBarSurface,
            sheetSurface = sheetSurface,
            glassStroke = Color.White.copy(alpha = 0.85f),
            hairlineStroke = primaryDeep.copy(alpha = 0.14f),
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary,
            inkTertiary = inkTertiary,
            contrastRatio = contrast,
            contrastBadge = badge
        )
    } else {
        // --- DEEP TRANSPARENCY MODE ---
        // Rich, deeper frosted watercolor wash over twilight-tinted canvas with crisp high-contrast light ink.
        val satBase = if (isPaperInk) 0.16f else 0.56f
        val accentSat = if (isPaperInk) 0.28f else 0.62f

        val paperBase = Color.hsl(
            hue = hueA,
            saturation = if (isPaperInk) 0.12f else 0.32f,
            lightness = 0.11f
        )

        val primary = Color.hsl(hueA, satBase, 0.64f)
        val primaryDeep = Color.hsl(hueA, (satBase + 0.10f).coerceAtMost(0.80f), 0.78f)
        val accent = Color.hsl(hueB, accentSat, 0.68f)

        val richAlpha = (opacity + 0.10f).coerceIn(0.18f, 0.45f)
        val primaryWash = Color.hsl(hueA, if (isPaperInk) 0.22f else 0.68f, 0.44f, alpha = richAlpha)
        val accentWash = Color.hsl(hueB, if (isPaperInk) 0.24f else 0.64f, 0.48f, alpha = richAlpha * 0.88f)
        val tertiaryWash = Color.hsl(midHue, if (isPaperInk) 0.18f else 0.56f, 0.36f, alpha = richAlpha * 0.76f)

        // Deep frosted layers tinted softly toward the active hue (never muddy gray)
        val glassTint = Color.hsl(hueA, if (isPaperInk) 0.10f else 0.24f, 0.19f)
        val glassAlpha = (0.72f - opacity * 0.26f).coerceIn(0.56f, 0.78f)
        val glassSurface = glassTint.copy(alpha = glassAlpha)
        val glassSurfaceStrong = Color.hsl(hueA, if (isPaperInk) 0.10f else 0.24f, 0.16f)
            .copy(alpha = (glassAlpha + 0.16f).coerceAtMost(0.92f))
        val topBarSurface = Color.hsl(hueA, if (isPaperInk) 0.10f else 0.26f, 0.14f).copy(alpha = 0.86f)
        val navBarSurface = Color.hsl(hueA, if (isPaperInk) 0.10f else 0.26f, 0.13f).copy(alpha = 0.88f)
        val sheetSurface = Color.hsl(hueA, if (isPaperInk) 0.10f else 0.24f, 0.15f).copy(alpha = 0.96f)

        val blendedCardBg = glassSurface.compositeOver(primaryWash.compositeOver(paperBase))
        val (inkPrimary, inkSecondary) = adaptiveInk(blendedCardBg, preferDark = false)
        val inkTertiary = inkSecondary.copy(alpha = 0.82f)
        val contrast = wcagContrastRatio(inkPrimary, blendedCardBg)
        val badge = String.format(Locale.getDefault(), "%.1f:1 %s", contrast, if (contrast >= 7f) "AAA" else "AA")

        val onPrimary = if (wcagContrastRatio(Color(0xFF0E1520), primary) >= 4.5f) Color(0xFF0E1520) else Color.White

        return WatercolorTokens(
            config = config,
            isDeepMode = true,
            primaryColor = primary,
            primaryDeep = primaryDeep,
            primaryTextColor = primaryDeep,
            onPrimaryColor = onPrimary,
            primaryWash = primaryWash,
            accentColor = accent,
            accentTextColor = Color.hsl(hueB, accentSat, 0.80f),
            accentWash = accentWash,
            tertiaryWash = tertiaryWash,
            paperBase = paperBase,
            glassSurface = glassSurface,
            glassSurfaceStrong = glassSurfaceStrong,
            topBarSurface = topBarSurface,
            navBarSurface = navBarSurface,
            sheetSurface = sheetSurface,
            glassStroke = Color.White.copy(alpha = 0.22f),
            hairlineStroke = Color.White.copy(alpha = 0.12f),
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary,
            inkTertiary = inkTertiary,
            contrastRatio = contrast,
            contrastBadge = badge
        )
    }
}

object WatercolorTheme {
    val tokens: WatercolorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalWatercolorTokens.current
}

@Composable
fun WatercolorGalleryTheme(
    config: WatercolorThemeConfig = WatercolorThemeConfig(),
    content: @Composable () -> Unit
) {
    val tokens = remember(config) { buildWatercolorTokens(config) }
    val colorScheme = remember(tokens) {
        if (tokens.isDeepMode) {
            darkColorScheme(
                primary = tokens.primaryColor,
                onPrimary = tokens.onPrimaryColor,
                primaryContainer = tokens.primaryColor.copy(alpha = 0.24f),
                onPrimaryContainer = tokens.primaryDeep,
                secondary = tokens.accentColor,
                onSecondary = Color(0xFF0E1520),
                secondaryContainer = tokens.accentColor.copy(alpha = 0.22f),
                onSecondaryContainer = tokens.inkPrimary,
                tertiary = LagoonTeal,
                background = tokens.paperBase,
                onBackground = tokens.inkPrimary,
                surface = tokens.sheetSurface,
                onSurface = tokens.inkPrimary,
                surfaceVariant = Color.White.copy(alpha = 0.08f),
                onSurfaceVariant = tokens.inkSecondary,
                outline = tokens.hairlineStroke,
                outlineVariant = Color.White.copy(alpha = 0.08f),
                error = Color(0xFFF28B96),
                onError = Color(0xFF2B0A10)
            )
        } else {
            lightColorScheme(
                primary = tokens.primaryColor,
                onPrimary = tokens.onPrimaryColor,
                primaryContainer = tokens.primaryColor.copy(alpha = 0.14f),
                onPrimaryContainer = tokens.primaryDeep,
                secondary = tokens.accentColor,
                onSecondary = Color.White,
                secondaryContainer = tokens.accentColor.copy(alpha = 0.14f),
                onSecondaryContainer = tokens.inkPrimary,
                tertiary = LagoonTeal,
                background = tokens.paperBase,
                onBackground = tokens.inkPrimary,
                surface = tokens.sheetSurface,
                onSurface = tokens.inkPrimary,
                surfaceVariant = tokens.primaryColor.copy(alpha = 0.07f),
                onSurfaceVariant = tokens.inkSecondary,
                outline = tokens.hairlineStroke,
                outlineVariant = tokens.primaryDeep.copy(alpha = 0.08f),
                error = ErrorRose,
                onError = Color.White
            )
        }
    }

    CompositionLocalProvider(LocalWatercolorTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = GalleryShapes,
            content = content
        )
    }
}
