package dev.abhishekan.pulse.core.ui.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

/**
 * Pager state for a [PulseTabs] + `HorizontalPager` pair whose selected tab is owned by a ViewModel.
 *
 * The ViewModel stays the single source of truth: the pager follows [selectedIndex], and a swipe that
 * settles on a different page is reported through [onPageSettled] so the caller can dispatch the
 * selection back up. Pass the returned state to [PulseTabs] so its indicator tracks the swipe.
 *
 * @param active false while the screen is off-screen or the pager is hidden; no syncing happens then.
 * @param swipeSelectionEnabled false while a write is in flight, so a swipe cannot change the tab.
 */
@Composable
fun rememberPulseTabPagerState(
    selectedIndex: Int,
    pageCount: Int,
    active: Boolean,
    swipeSelectionEnabled: Boolean,
    onPageSettled: (Int) -> Unit,
): PagerState {
    val count by rememberUpdatedState(pageCount)
    val pager = remember { PagerState(currentPage = selectedIndex) { count } }
    val settled by rememberUpdatedState(onPageSettled)
    LaunchedEffect(pager, selectedIndex, active, swipeSelectionEnabled) {
        if (!active) return@LaunchedEffect
        if (pager.currentPage != selectedIndex || pager.currentPageOffsetFraction != 0f || pager.isScrollInProgress) {
            pager.scrollToPage(selectedIndex)
        }
        if (swipeSelectionEnabled) {
            settled(snapshotFlow { pager.settledPage }.first { it != selectedIndex })
        }
    }
    return pager
}
