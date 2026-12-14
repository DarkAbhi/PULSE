package dev.abhishekan.pulse.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.UiText
import dev.abhishekan.pulse.core.ui.asString

/**
 * A titled text input. Pulse does not use Material's floating label or notched outline: a small
 * title sits above the input, an optional [placeholder] hint sits inside it until the user types,
 * and helper or error text sits below it, all aligned with the field edge.
 *
 * For search boxes, which have no title, use [PulseSearchField].
 */
@Composable
fun PulseTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    error: UiText? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = PulseTheme.typography.bodyBase,
    accessibilityLabel: String = label,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
) {
    val errorText = error?.asString()
    Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.small)) {
        PulseText(label, style = PulseTextStyle.BodySmallStrong)
        PulseInputBox(
            value,
            onValueChange,
            modifier.semantics {
                contentDescription = accessibilityLabel
                if (errorText != null) error(errorText)
            },
            enabled = enabled,
            isError = error != null,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            placeholder = placeholder,
            textStyle = textStyle,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
        )
        if (errorText != null) {
            PulseText(
                errorText,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = PulseTheme.colors.error,
            )
        } else if (supportingText != null) {
            CompositionLocalProvider(LocalContentColor provides PulseTheme.colors.textSecondary) { supportingText() }
        }
    }
}

/**
 * The bordered input box shared by every Pulse text field, built on [BasicTextField] so no Material
 * label, notch or floating animation can appear. [placeholder] shows only while [value] is empty.
 */
@Composable
internal fun PulseInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = PulseTheme.typography.bodyBase,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    shape: Shape = PulseTokens.controlShape,
) {
    val colors = PulseTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val borderColor =
        when {
            !enabled -> colors.border
            isError -> colors.error
            focused -> colors.ring
            else -> colors.outline
        }
    val borderWidth = if (enabled && (focused || isError)) PulseTokens.focusWidth else PulseTokens.focusWidth / 2
    val contentStyle = textStyle.copy(color = if (enabled) colors.textPrimary else colors.textSecondary)
    BasicTextField(
        value,
        onValueChange,
        modifier,
        enabled = enabled,
        textStyle = contentStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        visualTransformation = visualTransformation,
        interactionSource = interaction,
        cursorBrush = SolidColor(if (isError) colors.error else colors.action),
        decorationBox = { input ->
            Row(
                Modifier
                    .defaultMinSize(minHeight = FieldMinHeight)
                    .background(colors.surfaceMuted, shape)
                    .border(borderWidth, borderColor, shape)
                    .padding(horizontal = PulseTheme.spacing.medium, vertical = PulseTheme.spacing.compact),
                horizontalArrangement = Arrangement.spacedBy(PulseTheme.spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalContentColor provides colors.textSecondary) {
                    leadingIcon?.invoke()
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder != null) {
                        CompositionLocalProvider(
                            LocalContentColor provides colors.textSecondary,
                            LocalTextStyle provides contentStyle.copy(color = colors.textSecondary),
                        ) { placeholder() }
                    }
                    input()
                }
                CompositionLocalProvider(LocalContentColor provides colors.textSecondary) {
                    trailingIcon?.invoke()
                }
            }
        },
    )
}

// Matches the touch height of the previous outlined field so screen layouts do not shift.
private val FieldMinHeight = 56.dp
