package com.bappi.planningpocket.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    onError = md_theme_light_onError,
    errorContainer = md_theme_light_errorContainer,
    onErrorContainer = md_theme_light_onErrorContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    outline = md_theme_light_outline,
    outlineVariant = md_theme_light_outlineVariant,
    inverseSurface = md_theme_light_inverseSurface,
    inverseOnSurface = md_theme_light_inverseOnSurface,
    inversePrimary = md_theme_light_inversePrimary,
    surfaceTint = md_theme_light_surfaceTint,
    surfaceDim = md_theme_light_surfaceDim,
    surfaceBright = md_theme_light_surfaceBright,
    surfaceContainerLowest = md_theme_light_surfaceContainerLowest,
    surfaceContainerLow = md_theme_light_surfaceContainerLow,
    surfaceContainer = md_theme_light_surfaceContainer,
    surfaceContainerHigh = md_theme_light_surfaceContainerHigh,
    surfaceContainerHighest = md_theme_light_surfaceContainerHighest,
    primaryFixed = md_theme_light_primaryFixed,
    primaryFixedDim = md_theme_light_primaryFixedDim,
    onPrimaryFixed = md_theme_light_onPrimaryFixed,
    onPrimaryFixedVariant = md_theme_light_onPrimaryFixedVariant,
    secondaryFixed = md_theme_light_secondaryFixed,
    secondaryFixedDim = md_theme_light_secondaryFixedDim,
    onSecondaryFixed = md_theme_light_onSecondaryFixed,
    onSecondaryFixedVariant = md_theme_light_onSecondaryFixedVariant,
    tertiaryFixed = md_theme_light_tertiaryFixed,
    tertiaryFixedDim = md_theme_light_tertiaryFixedDim,
    onTertiaryFixed = md_theme_light_onTertiaryFixed,
    onTertiaryFixedVariant = md_theme_light_onTertiaryFixedVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = md_theme_dark_primary,
    onPrimary = md_theme_dark_onPrimary,
    primaryContainer = md_theme_dark_primaryContainer,
    onPrimaryContainer = md_theme_dark_onPrimaryContainer,
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    error = md_theme_dark_error,
    onError = md_theme_dark_onError,
    errorContainer = md_theme_dark_errorContainer,
    onErrorContainer = md_theme_dark_onErrorContainer,
    background = md_theme_dark_background,
    onBackground = md_theme_dark_onBackground,
    surface = md_theme_dark_surface,
    onSurface = md_theme_dark_onSurface,
    surfaceVariant = md_theme_dark_surfaceVariant,
    onSurfaceVariant = md_theme_dark_onSurfaceVariant,
    outline = md_theme_dark_outline,
    outlineVariant = md_theme_dark_outlineVariant,
    inverseSurface = md_theme_dark_inverseSurface,
    inverseOnSurface = md_theme_dark_inverseOnSurface,
    inversePrimary = md_theme_dark_inversePrimary,
    surfaceTint = md_theme_dark_surfaceTint,
    surfaceDim = md_theme_dark_surfaceDim,
    surfaceBright = md_theme_dark_surfaceBright,
    surfaceContainerLowest = md_theme_dark_surfaceContainerLowest,
    surfaceContainerLow = md_theme_dark_surfaceContainerLow,
    surfaceContainer = md_theme_dark_surfaceContainer,
    surfaceContainerHigh = md_theme_dark_surfaceContainerHigh,
    surfaceContainerHighest = md_theme_dark_surfaceContainerHighest,
)

// Semantic colors that fall outside M3's default roles (see Color.kt).
// Usage in a screen: PlanningPocketTheme.extendedColors.income
data class ExtendedColors(
    val income: Color,
    val expense: Color,
    val goalAccent: Color,
    val chartPalette: List<Color>,
    val navigationSurface: Color,
    val cardSurface: Color,
)

private val LightExtendedColors = ExtendedColors(
    income = income_light,
    expense = expense_light,
    goalAccent = goalAccent_light,
    chartPalette = chart_palette,
    navigationSurface = md_theme_light_surfaceContainerLowest,
    cardSurface = md_theme_light_surfaceContainerLowest,
)

private val DarkExtendedColors = ExtendedColors(
    income = income_dark,
    expense = expense_dark,
    goalAccent = goalAccent_dark,
    chartPalette = chart_palette,
    navigationSurface = md_theme_dark_surfaceContainer,
    cardSurface = md_theme_dark_surfaceContainerLow,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/**
 * Single entry point for Planning Pocket's design system.
 * Wrap screen content in this once, at the NavHost / MainActivity level:
 *
 *   PlanningPocketTheme {
 *       // NavHost, screens, etc.
 *   }
 *
 * Then reach extended tokens the same way you'd reach MaterialTheme.colorScheme:
 *   PlanningPocketTheme.extendedColors.income
 *   PlanningPocketTheme.extendedShapes.pill
 *   PlanningPocketTheme.extendedTypography.headlineLargeMobile
 */
object PlanningPocketTheme {
    val extendedColors: ExtendedColors
        @Composable get() = LocalExtendedColors.current

    val extendedShapes: ExtendedShapes
        @Composable get() = LocalExtendedShapes.current

    val extendedTypography: ExtendedTypography
        @Composable get() = LocalExtendedTypography.current
}

@Composable
fun PlanningPocketTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalExtendedColors provides extendedColors,
        LocalExtendedShapes provides ExtendedShapes(
            pill = RoundedCornerShape(percent = 50),
            bottomSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}
