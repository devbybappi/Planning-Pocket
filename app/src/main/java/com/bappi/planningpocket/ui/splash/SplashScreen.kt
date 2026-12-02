package com.bappi.planningpocket.ui.splash

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Matches stitch_planning_pocket_ui_design_system/splash_screen/code.html:
//   - Logo: 128dp square (matches web's w-32/h-32), 28dp rounded corners,
//     soft shadow, scale+fade in over 1000ms.
//   - Title: "Planning Pocket" in headline-lg-mobile, primary teal, fades+
//     slides up starting at 300ms.
//   - Tagline: "Plan better. Spend smarter." in body-lg, on-surface-variant,
//     fades+slides up starting at 500ms.
//   - Background: flat surface color (#F8F9FA), no gradient.
//
// Navigation: after SPLASH_DURATION_MS, calls onSplashFinished(). The caller
// (NavHost) decides where that goes — onboarding for first launch, Home
// dashboard otherwise. This screen has no navigation logic of its own.
// ---------------------------------------------------------------------------

private const val SPLASH_DURATION_MS = 1800L
private const val LOGO_ANIM_DURATION_MS = 1000
private const val TITLE_ANIM_DELAY_MS = 300
private const val TITLE_ANIM_DURATION_MS = 800
private const val TAGLINE_ANIM_DELAY_MS = 500
private const val TAGLINE_ANIM_DURATION_MS = 800

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
) {
    var logoProgress by remember { mutableFloatStateOf(0f) }
    var titleProgress by remember { mutableFloatStateOf(0f) }
    var taglineProgress by remember { mutableFloatStateOf(0f) }

    val logoAnim by animateFloatAsState(
        targetValue = logoProgress,
        animationSpec = tween(durationMillis = LOGO_ANIM_DURATION_MS, easing = EaseOutCubic),
        label = "logoAnim",
    )
    val titleAnim by animateFloatAsState(
        targetValue = titleProgress,
        animationSpec = tween(durationMillis = TITLE_ANIM_DURATION_MS, easing = EaseOutCubic),
        label = "titleAnim",
    )
    val taglineAnim by animateFloatAsState(
        targetValue = taglineProgress,
        animationSpec = tween(durationMillis = TAGLINE_ANIM_DURATION_MS, easing = EaseOutCubic),
        label = "taglineAnim",
    )

    LaunchedEffect(Unit) {
        logoProgress = 1f
        delay(TITLE_ANIM_DELAY_MS.toLong())
        titleProgress = 1f
        delay((TAGLINE_ANIM_DELAY_MS - TITLE_ANIM_DELAY_MS).toLong())
        taglineProgress = 1f
        delay(SPLASH_DURATION_MS - TAGLINE_ANIM_DELAY_MS)
        onSplashFinished()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Logo — 128dp, 28dp rounded corners, Level-1-style soft shadow,
            // white/lowest-container backdrop behind the icon artwork.
            Box(
                modifier = Modifier
                    .size(128.dp)
                    .graphicsLayer {
                        scaleX = 0.95f + (0.05f * logoAnim)
                        scaleY = 0.95f + (0.05f * logoAnim)
                        alpha = logoAnim
                        translationY = (1f - logoAnim) * 10.dp.toPx()
                    }
                    .clip(RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 4.dp,
                ) {
                    Image(
                        // Drop the exported app icon PNG into res/drawable as
                        // ic_app_logo.png (or .webp) — see note at bottom of file.
                        painter = painterResource(id = R.drawable.ic_app_logo),
                        contentDescription = "Planning Pocket App Logo",
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(24.dp))

            // Title
            Text(
                text = "Planning Pocket",
                style = PlanningPocketTheme.extendedTypography.headlineLargeMobile,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAnim
                    translationY = (1f - titleAnim) * 15.dp.toPx()
                },
            )

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(4.dp))

            // Tagline
            Text(
                text = "Plan better. Spend smarter.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineAnim
                    translationY = (1f - taglineAnim) * 15.dp.toPx()
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Asset note: the design's app icon (wallet + growth-arrow mark) needs two
// things added to the project before this screen compiles/renders correctly:
//   1. app/src/main/res/drawable/ic_app_logo.png — the icon artwork itself,
//      used inside the splash screen's logo card above.
//   2. Adaptive launcher icon (res/mipmap-anydpi-v26/ic_launcher.xml + the
//      foreground/background layers) — this is the icon Android shows on the
//      home screen/app drawer, separate from #1. Use Android Studio's
//      Image Asset Studio (right-click res > New > Image Asset) fed with the
//      same artwork to generate all the mipmap densities automatically.
// ---------------------------------------------------------------------------