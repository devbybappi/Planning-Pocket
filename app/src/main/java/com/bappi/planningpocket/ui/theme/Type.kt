package com.bappi.planningpocket.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bappi.planningpocket.R

// ---------------------------------------------------------------------------
// Planning Pocket — Typography
// Source of truth: DESIGN.md → typography block. Font: Inter (only typeface used).
//
// SETUP REQUIRED before this compiles:
// 1. Download Inter from https://fonts.google.com/specimen/Inter (static TTFs).
// 2. Copy these weights into app/src/main/res/font/ using EXACTLY these filenames:
//      inter_regular.ttf   (400)
//      inter_medium.ttf    (500)
//      inter_semibold.ttf  (600)
//      inter_bold.ttf      (700)
// 3. res/font filenames must be lowercase_with_underscores — Android enforces this.
// ---------------------------------------------------------------------------

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

// Maps 1:1 onto DESIGN.md's `typography` block, onto the closest M3 slot.
val Typography = Typography(
    // display-lg: 57/64, w700, -0.25 tracking — reserved for hero balance figures
    displayLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp,
    ),
    // headline-lg: 32/40, w600
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
    ),
    // headline-sm: 24/32, w600
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    // title-lg: 22/28, w500
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    // title-md: 16/24, w500, 0.15 tracking
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    // body-lg: 16/24, w400, 0.5 tracking
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    ),
    // body-md: 14/20, w400, 0.25 tracking
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp,
    ),
    // label-lg: 14/20, w500, 0.1 tracking — category names, chip labels
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    // label-sm: 11/16, w500, 0.5 tracking — bottom nav labels, timestamps
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
)

// headline-lg-mobile (28/36, w600) has no direct M3 slot — DESIGN.md uses it as the
// compact-width override for headline-lg (e.g. splash app name, dashboard greeting).
// Exposed the same way as ExtendedColors so screens don't hardcode a raw TextStyle.
data class ExtendedTypography(
    val headlineLargeMobile: TextStyle,
)

val LocalExtendedTypography = staticCompositionLocalOf {
    ExtendedTypography(
        headlineLargeMobile = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 36.sp,
        ),
    )
}