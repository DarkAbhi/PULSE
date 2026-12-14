package dev.abhishekan.pulse

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.components.PulseNavigationItem
import dev.abhishekan.pulse.core.ui.components.PulseNavigationRail
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import dev.abhishekan.pulse.core.ui.R as UiR

class NavigationRailDeviceTest {
    @get:Rule val compose = createComposeRule()

    private val labels = listOf("Home", "Fitness", "Horizon", "Garage", "Meals", "You")

    /** A landscape phone with a large font: the rail fills the height and scrolls to every destination. */
    @Test fun shortViewportAndLargeTextKeepEveryDestinationReachable() {
        val selected = mutableIntStateOf(0)
        compose.setContent {
            PulseTheme {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                    Box(Modifier.height(240.dp).testTag("viewport")) {
                        PulseNavigationRail(
                            labels.map { label ->
                                PulseNavigationItem(label) { Icon(painterResource(UiR.drawable.pulse_home), null) }
                            },
                            selected.intValue,
                            { selected.intValue = it },
                            Modifier.fillMaxHeight().testTag("rail"),
                        )
                    }
                }
            }
        }
        val viewport = compose.onNodeWithTag("viewport").fetchSemanticsNode().boundsInRoot
        val rail = compose.onNodeWithTag("rail").fetchSemanticsNode().boundsInRoot
        assertEquals(viewport.top, rail.top, 1f)
        assertEquals(viewport.height, rail.height, 1f)
        labels.reversed().forEachIndexed { reversedIndex, label ->
            compose
                .onNode(hasText(label) and isSelectable())
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
                .assertIsSelected()
            compose.runOnIdle { assertEquals(labels.lastIndex - reversedIndex, selected.intValue) }
        }
        assertEquals(rail, compose.onNodeWithTag("rail").fetchSemanticsNode().boundsInRoot)
    }
}
