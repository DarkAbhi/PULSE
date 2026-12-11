package dev.abhishekan.pulse.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import dev.abhishekan.pulse.core.ui.PulseTheme

/**
 * Material's [NavigationRail], themed like [PulseBottomNavigationBar].
 *
 * The rail scrolls when its items are taller than the window (a phone in landscape with a large font
 * size), so every destination stays reachable. The surrounding box keeps the rail's colour on the
 * full height while it scrolls.
 */
@Composable
fun PulseNavigationRail(
    items: List<PulseNavigationItem>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = NavigationRailDefaults.windowInsets,
) {
    Box(modifier.background(PulseTheme.colors.surface)) {
        NavigationRail(
            Modifier.verticalScroll(rememberScrollState()),
            containerColor = PulseTheme.colors.surface,
            contentColor = PulseTheme.colors.textPrimary,
            windowInsets = windowInsets,
        ) {
            items.forEachIndexed { index, item ->
                NavigationRailItem(
                    selectedIndex == index,
                    { onSelected(index) },
                    icon = item.icon,
                    label = {
                        PulseText(
                            item.label,
                            style = PulseTextStyle.BodySmallStrong,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors =
                        NavigationRailItemDefaults.colors(
                            selectedIconColor = PulseTheme.colors.onPrimary,
                            selectedTextColor = PulseTheme.colors.textPrimary,
                            indicatorColor = PulseTheme.colors.primary,
                            unselectedIconColor = PulseTheme.colors.textSecondary,
                            unselectedTextColor = PulseTheme.colors.textSecondary,
                        ),
                )
            }
        }
    }
}
