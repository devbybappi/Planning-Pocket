package com.bappi.planningpocket.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State

@Composable
internal fun animatedProgress(fraction: Float): State<Float> =
    animateFloatAsState(fraction.coerceIn(0f, 1f), tween(320), label = "Progress")
