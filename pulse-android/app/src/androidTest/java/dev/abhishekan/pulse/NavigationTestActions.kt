package dev.abhishekan.pulse

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry

/** Mirrors the app's rule: the rail follows the current window width, not the device. */
internal fun usesNavigationRail(): Boolean =
    InstrumentationRegistry
        .getInstrumentation()
        .targetContext.resources.configuration.screenWidthDp >= 600

/**
 * A text input titled [label]. Pulse fields show their title above the input and expose it to
 * accessibility as the input's content description; a placeholder still matches as text.
 */
internal fun hasInputLabel(label: String): SemanticsMatcher = hasSetTextAction() and (hasText(label) or hasContentDescription(label))

internal fun SemanticsNodeInteractionsProvider.onInput(label: String): SemanticsNodeInteraction = onNode(hasInputLabel(label))

internal fun ComposeTestRule.awaitInput(label: String) =
    waitUntil(15_000) { onAllNodes(hasInputLabel(label)).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty() }

internal fun ComposeTestRule.openProfileFromNavigation() {
    if (usesNavigationRail()) {
        onNode(hasText("You") and isSelectable()).performScrollTo().performClick()
    } else {
        onNode(hasText("Home") and isSelectable()).performClick()
        onNodeWithContentDescription("Profile").performScrollTo().performClick()
    }
}

internal fun ComposeTestRule.assertNestedNavigationForLayout() {
    listOf("Home", "Fitness", "Horizon", "Garage", "Meals", "You").forEach { label ->
        val item = onNode(hasText(label) and isSelectable())
        if (usesNavigationRail()) {
            item.performScrollTo().assertIsDisplayed()
        } else {
            item.assertDoesNotExist()
        }
    }
}

internal fun ComposeTestRule.returnHomeFromProfile() {
    if (usesNavigationRail()) {
        onNode(hasText("Home") and isSelectable()).performScrollTo().performClick()
    } else {
        onNodeWithContentDescription("Back to Home").performClick()
    }
}
