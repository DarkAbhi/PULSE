package dev.abhishekan.pulse.feature.horizon.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.ui.PulseWindowSize
import dev.abhishekan.pulse.core.ui.components.PulseTabs
import dev.abhishekan.pulse.feature.horizon.presentation.state.HorizonTab

@Composable
internal fun HorizonTabs(
    current: HorizonTab,
    pager: PagerState,
    enabled: Boolean,
    width: PulseWindowSize,
    onSelect: (HorizonTab) -> Unit,
) {
    PulseTabs(
        labels = HorizonTab.entries.map { stringResource(it.label) },
        selectedIndex = current.ordinal,
        onSelect = { onSelect(HorizonTab.entries[it]) },
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = if (width == PulseWindowSize.Compact) 8.dp else 24.dp),
        enabled = enabled,
        pagerState = pager,
    )
}

/**
 * One page per [HorizonTab]. Only the settled page is exposed to accessibility services, so
 * TalkBack never reads a neighbouring tab that is partially visible mid-swipe.
 */
@Composable
internal fun HorizonTabPager(
    pager: PagerState,
    swipeEnabled: Boolean,
    modifier: Modifier = Modifier,
    page: @Composable (tab: HorizonTab, settled: Boolean) -> Unit,
) {
    HorizontalPager(
        state = pager,
        modifier = modifier,
        userScrollEnabled = swipeEnabled,
        key = { HorizonTab.entries[it].name },
    ) { index ->
        val settled = index == pager.settledPage
        val semantics = if (settled) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() }
        Box(Modifier.fillMaxSize().then(semantics)) {
            page(HorizonTab.entries[index], settled)
        }
    }
}
