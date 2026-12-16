package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class FalExtendedColors(
    val isDark: Boolean,
    val ctaGradientStart: Color,
    val ctaGradientEnd: Color,
    val onCtaGradient: Color,
    val heroOverlayTop: Color,
    val heroOverlayMid: Color,
    val heroOverlayBottom: Color,
    val favoriteAccent: Color,
    val favoriteContainer: Color,
    val onFavoriteContainer: Color,
    val ambientGlowPrimary: Color,
    val ambientGlowSecondary: Color,
    val cardGlassHighlight: Color,
    val summaryTintStart: Color,
    val summaryTintEnd: Color,
    val reflectionTintStart: Color,
    val reflectionTintEnd: Color,
)

private val LightExtendedColors = FalExtendedColors(
    isDark = false,
    ctaGradientStart = RoyalIndigo,
    ctaGradientEnd = ElectricViolet,
    onCtaGradient = Color.White,
    heroOverlayTop = Color(0xB818144A),
    heroOverlayMid = Color(0x7A271C6E),
    heroOverlayBottom = Color(0xEB0E2E3A),
    favoriteAccent = RubyRose,
    favoriteContainer = RubyRoseContainer,
    onFavoriteContainer = OnRubyRoseContainer,
    ambientGlowPrimary = RoyalIndigoVibrant.copy(alpha = 0.08f),
    ambientGlowSecondary = PersianTeal.copy(alpha = 0.07f),
    cardGlassHighlight = Color.White.copy(alpha = 0.88f),
    summaryTintStart = WarmAmberContainer.copy(alpha = 0.72f),
    summaryTintEnd = Color(0xFFFFF8EB),
    reflectionTintStart = PersianTealContainer.copy(alpha = 0.55f),
    reflectionTintEnd = RoyalIndigoContainer.copy(alpha = 0.35f),
)

private val DarkExtendedColors = FalExtendedColors(
    isDark = true,
    ctaGradientStart = RoyalIndigoVibrant,
    ctaGradientEnd = ElectricViolet,
    onCtaGradient = Color.White,
    heroOverlayTop = Color(0xC2090D24),
    heroOverlayMid = Color(0x881A1752),
    heroOverlayBottom = Color(0xF0081B29),
    favoriteAccent = CoralRuby,
    favoriteContainer = DarkRubyContainer,
    onFavoriteContainer = OnDarkRubyContainer,
    ambientGlowPrimary = LuminousIndigo.copy(alpha = 0.14f),
    ambientGlowSecondary = ElectricTurquoise.copy(alpha = 0.10f),
    cardGlassHighlight = Color(0xFF1F2B50).copy(alpha = 0.65f),
    summaryTintStart = DarkAmberContainer.copy(alpha = 0.72f),
    summaryTintEnd = ObsidianSurfaceVariant.copy(alpha = 0.85f),
    reflectionTintStart = DarkTurquoiseContainer.copy(alpha = 0.65f),
    reflectionTintEnd = DarkIndigoContainer.copy(alpha = 0.45f),
)

val LocalFalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

object FalTheme {
    val extendedColors: FalExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFalExtendedColors.current
}

private val FalLightColorScheme = lightColorScheme(
    primary = RoyalIndigo,
    onPrimary = Color.White,
    primaryContainer = RoyalIndigoContainer,
    onPrimaryContainer = OnRoyalIndigoContainer,
    secondary = WarmAmber,
    onSecondary = Color.White,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = PersianTeal,
    onTertiary = Color.White,
    tertiaryContainer = PersianTealContainer,
    onTertiaryContainer = OnPersianTealContainer,
    background = SilkBackground,
    onBackground = MidnightInk,
    surface = PureSurface,
    onSurface = MidnightInk,
    surfaceVariant = SoftIndigoSurface,
    onSurfaceVariant = MutedIndigoInk,
    surfaceContainerLow = PureSurface,
    surfaceContainer = SoftIndigoSurface,
    surfaceContainerHigh = SoftIndigoSurfaceHigh,
    outline = SilkOutline,
    outlineVariant = SilkOutlineVariant,
    error = RubyRose,
    onError = Color.White,
    errorContainer = RubyRoseContainer,
    onErrorContainer = OnRubyRoseContainer,
)

private val FalDarkColorScheme = darkColorScheme(
    primary = LuminousIndigo,
    onPrimary = OnLuminousIndigo,
    primaryContainer = DarkIndigoContainer,
    onPrimaryContainer = OnDarkIndigoContainer,
    secondary = GlowingAmber,
    onSecondary = OnGlowingAmber,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = OnDarkAmberContainer,
    tertiary = ElectricTurquoise,
    onTertiary = OnElectricTurquoise,
    tertiaryContainer = DarkTurquoiseContainer,
    onTertiaryContainer = OnDarkTurquoiseContainer,
    background = ObsidianIndigoBg,
    onBackground = StarlightInk,
    surface = ObsidianSurface,
    onSurface = StarlightInk,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = StarlightMutedInk,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = CoralRuby,
    onError = Color(0xFF420618),
    errorContainer = DarkRubyContainer,
    onErrorContainer = OnDarkRubyContainer,
)

private val FalShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun FalHafezTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) FalDarkColorScheme else FalLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalFalExtendedColors provides extendedColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = FalShapes,
            content = content,
        )
    }
}
