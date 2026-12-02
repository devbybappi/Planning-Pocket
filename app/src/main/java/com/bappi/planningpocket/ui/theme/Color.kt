package com.bappi.planningpocket.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Planning Pocket — Color Tokens
// Source of truth: stitch_planning_pocket_ui_design_system/planning_pocket/DESIGN.md
// Do not hand-tune these values — if the design changes, regenerate from DESIGN.md.
// ---------------------------------------------------------------------------

// ---- Light scheme (Material 3 roles) ----
val md_theme_light_primary = Color(0xFF00685D)
val md_theme_light_onPrimary = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer = Color(0xFF008376)
val md_theme_light_onPrimaryContainer = Color(0xFFF4FFFB)

val md_theme_light_secondary = Color(0xFF006E1C)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFF91F78E)
val md_theme_light_onSecondaryContainer = Color(0xFF00731E)

val md_theme_light_tertiary = Color(0xFF4655A9)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFF5F6EC3)
val md_theme_light_onTertiaryContainer = Color(0xFFFFFBFF)

val md_theme_light_error = Color(0xFFBA1A1A)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_errorContainer = Color(0xFFFFDAD6)
val md_theme_light_onErrorContainer = Color(0xFF93000A)

val md_theme_light_background = Color(0xFFF8F9FA)
val md_theme_light_onBackground = Color(0xFF191C1D)
val md_theme_light_surface = Color(0xFFF8F9FA)
val md_theme_light_onSurface = Color(0xFF191C1D)
val md_theme_light_surfaceVariant = Color(0xFFE1E3E4)
val md_theme_light_onSurfaceVariant = Color(0xFF3D4946)

val md_theme_light_outline = Color(0xFF6D7A77)
val md_theme_light_outlineVariant = Color(0xFFBCC9C5)
val md_theme_light_inverseSurface = Color(0xFF2E3132)
val md_theme_light_inverseOnSurface = Color(0xFFF0F1F2)
val md_theme_light_inversePrimary = Color(0xFF70D8C8)
val md_theme_light_surfaceTint = Color(0xFF006B5F)

// Surface container tiers (M3 "tonal layers" — used instead of hard black shadows)
val md_theme_light_surfaceDim = Color(0xFFD9DADB)
val md_theme_light_surfaceBright = Color(0xFFF8F9FA)
val md_theme_light_surfaceContainerLowest = Color(0xFFFFFFFF)
val md_theme_light_surfaceContainerLow = Color(0xFFF3F4F5)
val md_theme_light_surfaceContainer = Color(0xFFEDEEEF)
val md_theme_light_surfaceContainerHigh = Color(0xFFE7E8E9)
val md_theme_light_surfaceContainerHighest = Color(0xFFE1E3E4)

// Fixed variants (for accents that shouldn't shift with the color scheme)
val md_theme_light_primaryFixed = Color(0xFF8DF5E4)
val md_theme_light_primaryFixedDim = Color(0xFF70D8C8)
val md_theme_light_onPrimaryFixed = Color(0xFF00201C)
val md_theme_light_onPrimaryFixedVariant = Color(0xFF005048)
val md_theme_light_secondaryFixed = Color(0xFF94F990)
val md_theme_light_secondaryFixedDim = Color(0xFF78DC77)
val md_theme_light_onSecondaryFixed = Color(0xFF002204)
val md_theme_light_onSecondaryFixedVariant = Color(0xFF005313)
val md_theme_light_tertiaryFixed = Color(0xFFDEE0FF)
val md_theme_light_tertiaryFixedDim = Color(0xFFBAC3FF)
val md_theme_light_onTertiaryFixed = Color(0xFF00105B)
val md_theme_light_onTertiaryFixedVariant = Color(0xFF2F3F92)

// ---- Dark scheme (DESIGN.md: deep charcoal base, primary-tinted elevation overlays) ----
val md_theme_dark_primary = Color(0xFF70D8C8)
val md_theme_dark_onPrimary = Color(0xFF00382F)
val md_theme_dark_primaryContainer = Color(0xFF005048)
val md_theme_dark_onPrimaryContainer = Color(0xFF8DF5E4)

val md_theme_dark_secondary = Color(0xFF78DC77)
val md_theme_dark_onSecondary = Color(0xFF00390A)
val md_theme_dark_secondaryContainer = Color(0xFF005313)
val md_theme_dark_onSecondaryContainer = Color(0xFF94F990)

val md_theme_dark_tertiary = Color(0xFFBAC3FF)
val md_theme_dark_onTertiary = Color(0xFF19257C)
val md_theme_dark_tertiaryContainer = Color(0xFF2F3F92)
val md_theme_dark_onTertiaryContainer = Color(0xFFDEE0FF)

val md_theme_dark_error = Color(0xFFFFB4AB)
val md_theme_dark_onError = Color(0xFF690005)
val md_theme_dark_errorContainer = Color(0xFF93000A)
val md_theme_dark_onErrorContainer = Color(0xFFFFDAD6)

val md_theme_dark_background = Color(0xFF121212)
val md_theme_dark_onBackground = Color(0xFFE1E3E4)
val md_theme_dark_surface = Color(0xFF121212)
val md_theme_dark_onSurface = Color(0xFFE1E3E4)
val md_theme_dark_surfaceVariant = Color(0xFF3D4946)
val md_theme_dark_onSurfaceVariant = Color(0xFFBCC9C5)

val md_theme_dark_outline = Color(0xFF889390)
val md_theme_dark_outlineVariant = Color(0xFF3D4946)
val md_theme_dark_inverseSurface = Color(0xFFE1E3E4)
val md_theme_dark_inverseOnSurface = Color(0xFF191C1D)
val md_theme_dark_inversePrimary = Color(0xFF00685D)
val md_theme_dark_surfaceTint = Color(0xFF70D8C8)

// Dark surface containers built as low-opacity primary overlays on #121212,
// per DESIGN.md's "Primary at 5-12% opacity" elevation rule.
val md_theme_dark_surfaceDim = Color(0xFF0E0E0E)
val md_theme_dark_surfaceBright = Color(0xFF383838)
val md_theme_dark_surfaceContainerLowest = Color(0xFF0A0A0A)
val md_theme_dark_surfaceContainerLow = Color(0xFF1A1F1E)
val md_theme_dark_surfaceContainer = Color(0xFF1E2423)
val md_theme_dark_surfaceContainerHigh = Color(0xFF282F2D)
val md_theme_dark_surfaceContainerHighest = Color(0xFF333A38)

// ---------------------------------------------------------------------------
// Semantic finance colors — NOT part of default M3 roles.
// DESIGN.md: "Green reserved strictly for income/positive progress.
// Coral/Red for expenses, debt, errors. Indigo for neutral info (goals/notes)."
// Exposed via ExtendedColors in Theme.kt — never reference these directly in UI.
// ---------------------------------------------------------------------------
val income_light = Color(0xFF4CAF50)
val income_dark = Color(0xFF81C784)
val expense_light = Color(0xFFE53935)
val expense_dark = Color(0xFFEF9A9A)
val goalAccent_light = Color(0xFF5C6BC0) // indigo — goals/notes/informational
val goalAccent_dark = Color(0xFF9FA8DA)

// Category chart palette (Home dashboard "Spending Breakdown" donut chart)
val chart_palette = listOf(
    Color(0xFF00685D), // primary teal
    Color(0xFF4655A9), // indigo
    Color(0xFF91F78E), // soft mint/green
    Color(0xFFBCC9C5), // neutral outline-variant (for "Other")
    Color(0xFFE53935), // coral (reserve for overspend/negative slices)
)