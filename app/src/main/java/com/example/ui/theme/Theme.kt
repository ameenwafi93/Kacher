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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class DaftarSemanticColors(
    val surface2: Color,
    val line: Color,
    val good: Color,
    val goodSoft: Color,
    val warn: Color,
    val warnSoft: Color,
    val bad: Color,
    val badSoft: Color,
    val brandSoft: Color,
    val muted: Color,
)

val LocalDaftarColors = staticCompositionLocalOf {
    DaftarSemanticColors(
        surface2 = DaftarSurface2Light,
        line = DaftarLineLight,
        good = DaftarGoodLight,
        goodSoft = DaftarGoodSoftLight,
        warn = DaftarWarnLight,
        warnSoft = DaftarWarnSoftLight,
        bad = DaftarBadLight,
        badSoft = DaftarBadSoftLight,
        brandSoft = DaftarBrandSoftLight,
        muted = DaftarMutedLight,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = DaftarBrandLight,
    onPrimary = DaftarBrandInkLight,
    primaryContainer = DaftarBrandSoftLight,
    onPrimaryContainer = DaftarBrandLight,
    secondary = DaftarWarnLight,
    onSecondary = Color.White,
    secondaryContainer = DaftarWarnSoftLight,
    onSecondaryContainer = DaftarWarnLight,
    tertiary = DaftarGoodLight,
    onTertiary = Color.White,
    tertiaryContainer = DaftarGoodSoftLight,
    onTertiaryContainer = DaftarGoodLight,
    error = DaftarBadLight,
    onError = Color.White,
    errorContainer = DaftarBadSoftLight,
    onErrorContainer = DaftarBadLight,
    background = DaftarBgLight,
    onBackground = DaftarInkLight,
    surface = DaftarSurfaceLight,
    onSurface = DaftarInkLight,
    surfaceVariant = DaftarSurface2Light,
    onSurfaceVariant = DaftarMutedLight,
    outline = DaftarLineLight,
    outlineVariant = DaftarLineLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = DaftarBrandDark,
    onPrimary = DaftarBrandInkDark,
    primaryContainer = DaftarBrandSoftDark,
    onPrimaryContainer = DaftarBrandDark,
    secondary = DaftarWarnDark,
    onSecondary = Color(0xFF281C00),
    secondaryContainer = DaftarWarnSoftDark,
    onSecondaryContainer = DaftarWarnDark,
    tertiary = DaftarGoodDark,
    onTertiary = Color(0xFF002111),
    tertiaryContainer = DaftarGoodSoftDark,
    onTertiaryContainer = DaftarGoodDark,
    error = DaftarBadDark,
    onError = Color(0xFF3E0A07),
    errorContainer = DaftarBadSoftDark,
    onErrorContainer = DaftarBadDark,
    background = DaftarBgDark,
    onBackground = DaftarInkDark,
    surface = DaftarSurfaceDark,
    onSurface = DaftarInkDark,
    surfaceVariant = DaftarSurface2Dark,
    onSurfaceVariant = DaftarMutedDark,
    outline = DaftarLineDark,
    outlineVariant = DaftarLineDark,
)

val DaftarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun DaftarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: AppColorPalette = AppColorPalette.EMERALD,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) {
        DarkColorScheme.copy(
            primary = accentPalette.darkPrimary,
            onPrimary = accentPalette.darkOnPrimary,
            primaryContainer = accentPalette.darkSoft,
            onPrimaryContainer = accentPalette.darkPrimary,
        )
    } else {
        LightColorScheme.copy(
            primary = accentPalette.lightPrimary,
            onPrimary = accentPalette.lightOnPrimary,
            primaryContainer = accentPalette.lightSoft,
            onPrimaryContainer = accentPalette.lightPrimary,
        )
    }
    val semanticColors = if (darkTheme) {
        DaftarSemanticColors(
            surface2 = DaftarSurface2Dark,
            line = DaftarLineDark,
            good = DaftarGoodDark,
            goodSoft = DaftarGoodSoftDark,
            warn = DaftarWarnDark,
            warnSoft = DaftarWarnSoftDark,
            bad = DaftarBadDark,
            badSoft = DaftarBadSoftDark,
            brandSoft = accentPalette.darkSoft,
            muted = DaftarMutedDark,
        )
    } else {
        DaftarSemanticColors(
            surface2 = DaftarSurface2Light,
            line = DaftarLineLight,
            good = DaftarGoodLight,
            goodSoft = DaftarGoodSoftLight,
            warn = DaftarWarnLight,
            warnSoft = DaftarWarnSoftLight,
            bad = DaftarBadLight,
            badSoft = DaftarBadSoftLight,
            brandSoft = accentPalette.lightSoft,
            muted = DaftarMutedLight,
        )
    }

    val currentDensity = LocalDensity.current
    val safeFontScale = fontScale.coerceIn(0.85f, 1.30f)
    val scaledDensity = remember(currentDensity, safeFontScale) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * safeFontScale,
        )
    }

    CompositionLocalProvider(
        LocalDaftarColors provides semanticColors,
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DaftarTypography,
            shapes = DaftarShapes,
            content = content,
        )
    }
}

object DaftarThemeTokens {
    val colors: DaftarSemanticColors
        @Composable get() = LocalDaftarColors.current
}
