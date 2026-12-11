package dev.abhishekan.pulse.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.window.core.layout.WindowSizeClass
import dev.abhishekan.pulse.core.ui.LocalPulseNavigationHidingScreens
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.components.PulseBottomNavigationBar
import dev.abhishekan.pulse.core.ui.components.PulseNavigationItem
import dev.abhishekan.pulse.core.ui.components.PulseNavigationRail
import dev.abhishekan.pulse.core.ui.components.PulseSnackbar
import dev.abhishekan.pulse.core.ui.patterns.PulseSnackbarProvider
import dev.abhishekan.pulse.navigation.AppDestination

/**
 * Picks the navigation for the current window rather than the device, so a phone turned to
 * landscape gets the rail and keeps its short height for content.
 *
 * The library default also keeps a bottom bar whenever the window height is compact, which is
 * exactly the landscape-phone case, so the rule here only looks at width (and tabletop posture,
 * where the bar belongs on the lower half of the fold).
 */
internal fun pulseNavigationSuiteType(adaptiveInfo: WindowAdaptiveInfo): NavigationSuiteType {
    val compactWidth = !adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    return if (compactWidth || adaptiveInfo.windowPosture.isTabletop) {
        NavigationSuiteType.NavigationBar
    } else {
        NavigationSuiteType.NavigationRail
    }
}

/**
 * A rail on a short window (a phone in landscape) docks to the full height so every destination fits;
 * taller windows such as tablets keep the floating card.
 */
internal fun pulseDocksNavigationRail(adaptiveInfo: WindowAdaptiveInfo): Boolean =
    !adaptiveInfo.windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

@Composable
internal fun SignedInScaffold(
    destination: AppDestination?,
    navigationType: NavigationSuiteType,
    dockedRail: Boolean,
    snackbar: SnackbarHostState,
    selectDestination: (AppDestination) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val hidingScreens = remember { mutableStateMapOf<Any, Unit>() }
    var navigationSize by remember { mutableStateOf(IntSize.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().background(PulseTheme.colors.background)) {
        // Some keyboards resize the root before IME insets arrive; preserve space for the form.
        val showBars = maxHeight >= PulseTokens.minimumNavigationHeight
        val showNavigation = destination != AppDestination.Gallery && showBars
        val usesRail = navigationType == NavigationSuiteType.NavigationRail
        val tabs = if (usesRail) AppDestination.tabs else AppDestination.bottomTabs
        val showRail = usesRail && showNavigation
        val showBar = !usesRail && showNavigation && destination in tabs && hidingScreens.isEmpty()
        val selectedIndex = tabs.indexOf(destination?.tab)
        val navigationItems =
            tabs.map { tab ->
                PulseNavigationItem(stringResource(tab.label)) {
                    Icon(painterResource(checkNotNull(tab.icon)), null)
                }
            }
        val onNavigationSelected: (Int) -> Unit = { index ->
            val target = tabs[index]
            if (target != destination?.tab || destination == AppDestination.Notifications) selectDestination(target)
        }
        // The navigation already covers this edge, so content must not pad for those insets again.
        val navigationPadding =
            with(LocalDensity.current) {
                when {
                    showRail -> PaddingValues(start = navigationSize.width.toDp())
                    showBar -> PaddingValues(bottom = navigationSize.height.toDp())
                    else -> PaddingValues()
                }
            }
        NavigationSuiteScaffoldLayout(
            navigationSuite = {
                Box(Modifier.onSizeChanged { navigationSize = it }) {
                    val railInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
                    if (showRail && dockedRail) {
                        PulseNavigationRail(
                            navigationItems,
                            selectedIndex,
                            onNavigationSelected,
                            Modifier.fillMaxHeight(),
                            docked = true,
                            windowInsets = railInsets,
                        )
                    } else if (showRail) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(railInsets)
                                .padding(
                                    start = PulseTheme.spacing.cardPadding,
                                    end = PulseTheme.spacing.medium,
                                    top = PulseTheme.spacing.medium,
                                    bottom = PulseTheme.spacing.medium,
                                ),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            PulseNavigationRail(navigationItems, selectedIndex, onNavigationSelected)
                        }
                    } else if (showBar) {
                        PulseBottomNavigationBar(navigationItems, selectedIndex, onNavigationSelected)
                    }
                }
            },
            navigationSuiteType = navigationType,
        ) {
            Scaffold(
                containerColor = PulseTheme.colors.background,
                contentColor = PulseTheme.colors.textPrimary,
                modifier = Modifier.consumeWindowInsets(navigationPadding),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbar) { PulseSnackbar(it) } },
            ) { insets ->
                CompositionLocalProvider(LocalPulseNavigationHidingScreens provides hidingScreens) {
                    PulseSnackbarProvider(snackbar) {
                        content(Modifier.padding(insets).consumeWindowInsets(insets).clipToBounds())
                    }
                }
            }
        }
    }
}
