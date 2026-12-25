package com.bappi.planningpocket.ui.onboarding

import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bappi.planningpocket.R
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.width
// ---------------------------------------------------------------------------
// Matches stitch_planning_pocket_ui_design_system/onboarding_track_money/code.html:
//   - "Skip" text button, top-right
//   - 256dp illustration with a soft blurred teal glow behind it
//   - headline-lg-mobile title, body-lg subtitle (on-surface-variant)
//   - 3-dot pager indicator: active = 32x8dp pill (primary), inactive = 8x8dp
//     circle (surfaceVariant)
//   - Full-width pill "Next" button with a trailing arrow icon
//
// NOTE: only ONE of the 3 onboarding pages had a finished mockup
// (onboarding_track_money). Pages 2 and 3 below use placeholder copy/icons
// so the pager and navigation are fully wired — swap OnboardingPage.page2
// and .page3 for real content once those screens are designed.
// ---------------------------------------------------------------------------

data class OnboardingPage(
    val imageRes: Int?,
    val title: String,
    val description: String,
)

private val onboardingPages = listOf(
    OnboardingPage(
        imageRes = R.drawable.onboarding_illustration_1,
        title = "Know where your money goes.",
        description = "Record your daily expenses and income instantly. Stay on top of your financial health with ease.",
    ),
    // Page 2 — key features (budgets, goals, payments)
    OnboardingPage(
        imageRes = R.drawable.onboarding_illustration_2,
        title = "Everything in one place.",
        description = "Budgets, goals, a calendar view, notes, and reminders — all working together so you never lose track of your money.",
    ),
    // Page 3 — call to action / closing
    OnboardingPage(
        imageRes = R.drawable.onboarding_illustration_3,
        title = "Begin your financial journey.",
        description = "Set your first budget, track your first expense, and start building habits that stick — right from today.",
    ),
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding(),
    ) {
        // Skip button, top-right
        Box(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = onFinished,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 8.dp, end = 16.dp),
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { pageIndex ->
            OnboardingPageContent(page = onboardingPages[pageIndex])
        }

        // Page indicator dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            onboardingPages.indices.forEach { index ->
                val distance = abs(pagerState.currentPage + pagerState.currentPageOffsetFraction - index)
                val weight = (1f - distance).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(8.dp + 24.dp * weight)
                        .clip(CircleShape)
                        .background(
                            lerp(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.primary, weight)
                        ),
                )
            }
        }

        // Next / Get Started button
        Button(
            onClick = {
                if (pagerState.isScrollInProgress) return@Button
                val isLastPage = pagerState.currentPage == onboardingPages.lastIndex
                if (isLastPage) {
                    onFinished()
                } else {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1, animationSpec = tween(340))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            shape = RoundedCornerShape(percent = 50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = if (pagerState.currentPage == onboardingPages.lastIndex) "Get Started" else "Next",
                style = MaterialTheme.typography.titleMedium,
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(start = 4.dp))
            Icon(imageVector = Icons.Default.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.3f)
                .padding(bottom = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (page.imageRes != null) {
                Image(
                    painter = painterResource(id = page.imageRes),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop,
                )
            } else {
                // Placeholder box until this page's illustration is designed.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f),
                ) {}
            }
        }

        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        Text(
            text = page.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
