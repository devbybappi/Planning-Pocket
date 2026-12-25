package com.bappi.planningpocket.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme
import kotlin.math.min

internal enum class MainTab(val route: String, @param:StringRes val label: Int) {
    HOME("dashboard", R.string.nav_home),
    CALENDAR("calendar", R.string.nav_calendar),
    GOALS("goals", R.string.nav_goals),
    NOTES("notes", R.string.nav_notes),
    MORE("more", R.string.nav_more),
}

private val BarTop = 24.dp
private val IndicatorCenterY = 28.dp
private val IndicatorRadius = 24.dp
private val BarHeight = 90.dp
private val IconSize = 24.dp
private val InactiveIconCenterY = 60.dp

@Composable
internal fun CurvedBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = MainTab.entries
    val movement = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 460f,
    )
    val position = animateFloatAsState(selected.ordinal.toFloat(), movement, label = "Tab position")
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val insets = WindowInsets.navigationBars.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val leftInset = insets.calculateLeftPadding(direction)
    val rightInset = insets.calculateRightPadding(direction)
    val sidePadding = 12.dp
    val colorScheme = MaterialTheme.colorScheme
    val barColor = PlanningPocketTheme.extendedColors.navigationSurface

    val curve = androidx.compose.runtime.remember { Path() }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth().height(BarHeight + insets.calculateBottomPadding())) {
        val barWidth = constraints.maxWidth
        Canvas(Modifier.matchParentSize()) {
            val left = (leftInset + sidePadding).toPx()
            val right = size.width - (rightInset + sidePadding).toPx()
            val fraction = (position.value + 0.5f) / tabs.size
            val center = left + (right - left) * if (rightToLeft) 1f - fraction else fraction
            val top = BarTop.toPx()
            val depth = 34.dp.toPx()
            val shoulder = min(54.dp.toPx(), min(center, size.width - center))
            curve.apply {
                reset()
                moveTo(0f, top)
                lineTo(center - shoulder, top)
                cubicTo(
                    center - shoulder * 0.55f, top,
                    center - shoulder * 0.55f, top + depth,
                    center, top + depth,
                )
                cubicTo(
                    center + shoulder * 0.55f, top + depth,
                    center + shoulder * 0.55f, top,
                    center + shoulder, top,
                )
                lineTo(size.width, top)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(curve, barColor)
            drawPath(curve, colorScheme.outlineVariant.copy(alpha = 0.55f), style = Stroke(width = 1.dp.toPx()))
            drawCircle(
                color = colorScheme.background,
                radius = (IndicatorRadius + 4.dp).toPx(),
                center = Offset(center, IndicatorCenterY.toPx()),
            )
            drawCircle(
                color = colorScheme.primary,
                radius = IndicatorRadius.toPx(),
                center = Offset(center, IndicatorCenterY.toPx()),
            )
        }

        // Draw the selected icon on the same moving center as the notch.
        Crossfade(
            targetState = selected,
            animationSpec = tween(150),
            label = "Selected icon",
            modifier = Modifier.align(Alignment.TopCenter)
                .offset(y = IndicatorCenterY - IconSize / 2)
                .size(IconSize)
                .graphicsLayer {
                    val fraction = (position.value + 0.5f) / tabs.size - 0.5f
                    val usable = barWidth - (leftInset + rightInset + sidePadding * 2).toPx()
                    translationX = (leftInset - rightInset).toPx() / 2 +
                        usable * fraction * if (rightToLeft) -1f else 1f
                },
        ) { tab ->
            TabIcon(tab, true, colorScheme.onPrimary, Modifier.size(IconSize))
        }

        Row(
            Modifier.fillMaxWidth().height(BarHeight)
                .padding(PaddingValues(
                    start = insets.calculateStartPadding(direction) + sidePadding,
                    end = insets.calculateEndPadding(direction) + sidePadding,
                ))
                .selectableGroup(),
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == selected
                val label = stringResource(tab.label)
                val lift = animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = movement,
                    label = "${tab.name} icon lift",
                )
                Box(
                    modifier = Modifier.weight(1f).height(BarHeight)
                        .selectable(selected = isSelected, onClick = { onSelect(tab) }, role = Role.Tab)
                        .semantics { contentDescription = label },
                ) {
                    val iconModifier = Modifier.align(Alignment.TopCenter)
                        .offset(y = InactiveIconCenterY - IconSize / 2)
                        .size(IconSize)
                        .graphicsLayer {
                            alpha = 1f - lift.value
                            translationY = -8.dp.toPx() * lift.value
                        }
                    TabIcon(tab, false, colorScheme.outline, iconModifier)
                    TabLabel(
                        label = label,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                            .graphicsLayer { alpha = lift.value },
                    )
                }
            }
        }
    }
}

@Composable
private fun TabIcon(
    tab: MainTab,
    active: Boolean,
    tint: Color,
    modifier: Modifier,
) {
    when (tab) {
        MainTab.HOME -> Icon(
            if (active) Icons.Filled.Home else Icons.Outlined.Home,
            contentDescription = null,
            modifier = modifier,
            tint = tint,
        )
        MainTab.CALENDAR -> Icon(
            if (active) Icons.Filled.DateRange else Icons.Outlined.DateRange,
            contentDescription = null,
            modifier = modifier,
            tint = tint,
        )
        MainTab.GOALS, MainTab.NOTES, MainTab.MORE -> {
            val icon = when (tab) {
                MainTab.GOALS -> R.drawable.ic_nav_goals
                MainTab.NOTES -> R.drawable.ic_nav_notes
                else -> R.drawable.ic_nav_more
            }
            Icon(painterResource(icon), contentDescription = null, modifier = modifier, tint = tint)
        }
    }
}

@Composable
private fun TabLabel(label: String, modifier: Modifier) {
    Text(
        text = label,
        modifier = modifier.clearAndSetSemantics {},
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
