package dev.abhishekan.pulse.core.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import dev.abhishekan.pulse.core.ui.PulseTheme

/**
 * A search box: no title above it, just [hint] inside the input (for example "Search currencies"),
 * which disappears as soon as the user types. [hint] is also the input's accessibility label.
 */
@Composable
fun PulseSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    PulseInputBox(
        value,
        onValueChange,
        modifier.semantics { contentDescription = hint },
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        // The hint is already the input's description; hide the visible copy so TalkBack reads it once.
        placeholder = { PulseText(hint, Modifier.clearAndSetSemantics {}) },
    )
}

@Preview(showBackground = true)
@Composable
private fun PulseSearchFieldPreview() {
    PulseTheme {
        PulseSearchField("", {}, "Search currencies")
    }
}
