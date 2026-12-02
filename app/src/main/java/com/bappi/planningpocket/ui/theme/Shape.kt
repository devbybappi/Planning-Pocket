package com.bappi.planningpocket.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------
// Planning Pocket — Shapes
// Source of truth: DESIGN.md → "Shapes" section ("Extra Large Rounded" language).
//   - Standard containers (cards/dialogs): 16px
//   - Buttons (primary actions):           pill / fully rounded (28dp+)
//   - Input fields:                        12px
//   - Bottom sheets:                       24px, top corners only
// ---------------------------------------------------------------------------

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // chips, small badges
    small = RoundedCornerShape(8.dp),        // dense list rows
    medium = RoundedCornerShape(12.dp),      // input fields, filter chips
    large = RoundedCornerShape(16.dp),       // cards, dialogs — the default container radius
    extraLarge = RoundedCornerShape(28.dp),  // pill buttons (Save Expense, FAB)
)

// Shapes DESIGN.md calls out that don't map onto M3's five default slots.
data class ExtendedShapes(
    val pill: RoundedCornerShape,       // fully rounded — primary CTA buttons, category chips
    val bottomSheet: RoundedCornerShape, // 24dp, TOP corners only — anchored sheets
)

val LocalExtendedShapes = staticCompositionLocalOf {
    ExtendedShapes(
        pill = RoundedCornerShape(percent = 50),
        bottomSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    )
}