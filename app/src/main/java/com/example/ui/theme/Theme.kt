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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

@Immutable
data class BuildBoxExtendedColors(
    val isDark: Boolean,
    val successBg: Color,
    val onSuccessBg: Color,
    val warningBg: Color,
    val onWarningBg: Color,
    val codeBg: Color,
    val codeText: Color,
    val brandIndigo: Color,
    val brandViolet: Color,
    val brandTeal: Color,
    val brandGradientStart: Color,
    val brandGradientEnd: Color,
    val semanticSuccess: Color,
    val semanticWarning: Color,
    val semanticDanger: Color,
    val surfaceLowest: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceHigh: Color,
    val outlineVariant: Color
)

private val LightExtendedColors = BuildBoxExtendedColors(
    isDark = false,
    successBg = LightSuccessBg,
    onSuccessBg = LightOnSuccessBg,
    warningBg = LightWarningBg,
    onWarningBg = LightOnWarningBg,
    codeBg = CodeBg,
    codeText = CodeText,
    brandIndigo = BrandIndigo,
    brandViolet = BrandViolet,
    brandTeal = BrandTeal,
    brandGradientStart = BrandIndigo,
    brandGradientEnd = BrandViolet,
    semanticSuccess = SemanticSuccess,
    semanticWarning = SemanticWarning,
    semanticDanger = SemanticDanger,
    surfaceLowest = LightSurfaceContainerLowest,
    surfaceLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceHigh = LightSurfaceContainerHigh,
    outlineVariant = LightOutlineVariant
)

private val DarkExtendedColors = BuildBoxExtendedColors(
    isDark = true,
    successBg = DarkSuccessBg,
    onSuccessBg = DarkOnSuccessBg,
    warningBg = DarkWarningBg,
    onWarningBg = DarkOnWarningBg,
    codeBg = CodeBg,
    codeText = CodeText,
    brandIndigo = DarkPrimary,
    brandViolet = BrandViolet,
    brandTeal = DarkSecondary,
    brandGradientStart = BrandIndigo,
    brandGradientEnd = BrandSky,
    semanticSuccess = SemanticSuccess,
    semanticWarning = SemanticWarning,
    semanticDanger = SemanticDanger,
    surfaceLowest = DarkSurfaceContainerLowest,
    surfaceLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceHigh = DarkSurfaceContainerHigh,
    outlineVariant = DarkOutlineVariant
)

val LocalBuildBoxColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainerLow,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainerLow,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

val BuildBoxShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object BuildBoxTheme {
    val extended: BuildBoxExtendedColors
        @Composable get() = LocalBuildBoxColors.current
}

@Composable
fun BuildBoxTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    isArabicRtl: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val layoutDirection = if (isArabicRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalBuildBoxColors provides extendedColors,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BuildBoxTypography,
            shapes = BuildBoxShapes,
            content = content
        )
    }
}
