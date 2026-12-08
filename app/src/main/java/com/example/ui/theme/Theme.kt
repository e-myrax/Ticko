package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class GlassThemeTokens(
    val isLightGlass: Boolean,
    val cardFillTop: Color,
    val cardFillBottom: Color,
    val cardElevatedFill: Color,
    val borderHighlight: Color,
    val borderShadowEdge: Color,
    val pillFill: Color,
    val chatBoxFill: Color,
    val userBubbleTop: Color,
    val userBubbleBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val emberAccent: Color,
    val emberDeep: Color,
    val orbCyan: Color,
    val orbViolet: Color,
    val orbMagenta: Color,
    val deltaPositive: Color,
    val deltaNegative: Color,
    val iconPedestalTop: Color,
    val iconPedestalBottom: Color
)

val LocalGlassTokens = staticCompositionLocalOf {
    ObsidianEmberGlassTokens
}

private val ObsidianEmberGlassTokens = GlassThemeTokens(
    isLightGlass = false,
    cardFillTop = Color(0xCC17101A),
    cardFillBottom = Color(0xB80B070E),
    cardElevatedFill = Color(0xDF211419),
    borderHighlight = Color(0x38FFFFFF),
    borderShadowEdge = Color(0x16FFFFFF),
    pillFill = Color(0xC218111C),
    chatBoxFill = Color(0xCC0D0910),
    userBubbleTop = Color(0xFFDE5B18),
    userBubbleBottom = Color(0xFF8C2F08),
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    accentPrimary = EmberOrange,
    accentSecondary = OrbViolet,
    emberAccent = EmberOrange,
    emberDeep = EmberDeep,
    orbCyan = OrbCyan,
    orbViolet = OrbViolet,
    orbMagenta = OrbMagenta,
    deltaPositive = SolanaMint,
    deltaNegative = AlertCrimson,
    iconPedestalTop = Color(0xFF231726),
    iconPedestalBottom = Color(0xFF110B14)
)

private val PearlLightGlassTokens = GlassThemeTokens(
    isLightGlass = true,
    cardFillTop = Color(0xD8FFFFFF),
    cardFillBottom = Color(0x9EFFFFFF),
    cardElevatedFill = Color(0xEBFFFFFF),
    borderHighlight = Color(0xF5FFFFFF),
    borderShadowEdge = Color(0x66B7C6DF),
    pillFill = Color(0xC2FFFFFF),
    chatBoxFill = Color(0xCCFFFFFF),
    userBubbleTop = EmberOrange,
    userBubbleBottom = EmberDeep,
    textPrimary = PearlInkPrimary,
    textSecondary = PearlInkSecondary,
    accentPrimary = AppleBlue,
    accentSecondary = SeekerPurple,
    emberAccent = EmberOrange,
    emberDeep = EmberDeep,
    orbCyan = OrbCyan,
    orbViolet = OrbViolet,
    orbMagenta = OrbMagenta,
    deltaPositive = SolanaMintDeep,
    deltaNegative = AlertCrimson,
    iconPedestalTop = Color(0xFFFFFFFF),
    iconPedestalBottom = Color(0xFFE6EDF9)
)

private val FrostedPearlColorScheme = lightColorScheme(
    primary = AppleBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = PearlInkPrimary,
    secondary = SeekerPurple,
    onSecondary = Color.White,
    tertiary = SolanaMintDeep,
    onTertiary = Color.White,
    background = PearlBackdropMid,
    onBackground = PearlInkPrimary,
    surface = PearlGlassFill,
    onSurface = PearlInkPrimary,
    surfaceVariant = PearlGlassElevated,
    onSurfaceVariant = PearlInkSecondary,
    outline = PearlGlassBorderEdge,
    error = AlertCrimson,
    onError = Color.White
)

private val ObsidianEmberColorScheme = darkColorScheme(
    primary = EmberOrange,
    onPrimary = Color.White,
    primaryContainer = EmberDeep,
    onPrimaryContainer = TextPrimary,
    secondary = OrbViolet,
    onSecondary = Color.White,
    tertiary = SolanaMint,
    onTertiary = OledBlack,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = AlertCrimson,
    onError = Color.White
)

private val SunlightHighContrastColorScheme = darkColorScheme(
    primary = EmberGlowBright,
    onPrimary = OledBlack,
    primaryContainer = EmberDeep,
    onPrimaryContainer = Color.White,
    secondary = OrbCyan,
    onSecondary = OledBlack,
    tertiary = SolanaMint,
    onTertiary = OledBlack,
    background = SunlightSurface,
    onBackground = Color.White,
    surface = SunlightElevated,
    onSurface = Color.White,
    surfaceVariant = SunlightElevated,
    onSurfaceVariant = Color(0xFFE5ECFA),
    outline = SunlightBorder,
    error = AlertCrimson,
    onError = Color.White
)

@Composable
fun VoiceTraderTheme(
    sunlightHighContrast: Boolean = false,
    lightGlassMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val useLight = lightGlassMode && !sunlightHighContrast
    val scheme = when {
        sunlightHighContrast -> SunlightHighContrastColorScheme
        useLight -> FrostedPearlColorScheme
        else -> ObsidianEmberColorScheme
    }
    val tokens = if (useLight) PearlLightGlassTokens else ObsidianEmberGlassTokens

    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            typography = buildVoiceTraderTypography(sunlightHighContrast),
            content = content
        )
    }
}
