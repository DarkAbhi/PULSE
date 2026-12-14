package dev.abhishekan.pulse.core.ui.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.abhishekan.pulse.core.ui.PulseTheme

/**
 * When [pagerState] is supplied the indicator tracks the pager's live scroll position
 * (page + offset fraction) instead of jumping only once [selectedIndex] changes.
 */
@Composable
fun PulseTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pagerState: PagerState? = null,
) {
    val highlighted = pagerState?.currentPage ?: selectedIndex
    PrimaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        modifier = modifier,
        containerColor = PulseTheme.colors.background,
        edgePadding = 0.dp,
        divider = { PulseHorizontalDivider() },
        indicator = {
            val indicatorModifier =
                if (pagerState == null) {
                    Modifier.tabIndicatorOffset(selectedIndex, matchContentSize = false)
                } else {
                    // Read pager position inside the layout lambda so swiping only re-lays out the
                    // indicator, without recomposing the tab row every frame.
                    Modifier.tabIndicatorLayout { measurable, constraints, tabPositions ->
                        if (tabPositions.isEmpty()) return@tabIndicatorLayout layout(0, 0) {}
                        val last = tabPositions.lastIndex
                        val position =
                            (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                .coerceIn(0f, last.toFloat())
                        val start = position.toInt()
                        val end = (start + 1).coerceAtMost(last)
                        val fraction = position - start
                        val left = lerp(tabPositions[start].left, tabPositions[end].left, fraction)
                        val width = lerp(tabPositions[start].width, tabPositions[end].width, fraction)
                        val widthPx = width.roundToPx()
                        val placeable = measurable.measure(constraints.copy(minWidth = widthPx, maxWidth = widthPx))
                        val x = if (layoutDirection == LayoutDirection.Ltr) left.roundToPx() else -left.roundToPx()
                        layout(placeable.width, placeable.height) { placeable.place(x, 0) }
                    }
                }
            TabRowDefaults.SecondaryIndicator(indicatorModifier, color = PulseTheme.colors.primary)
        },
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == highlighted
            Tab(
                selected = selected,
                onClick = { onSelect(index) },
                enabled = enabled,
                text = {
                    PulseText(
                        label,
                        style = PulseTextStyle.BodySmallStrong,
                        color = if (selected) PulseTheme.colors.primary else PulseTheme.colors.textSecondary,
                    )
                },
            )
        }
    }
}
