package dev.abhishekan.pulse.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens

/**
 * Opens halfway by default, or sizes to its content when [fitContent] is set.
 * While [dismissEnabled] is false, swipes, scrim taps and back presses keep the sheet open,
 * for example while a form inside it is saving.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseBottomSheet(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    fullScreen: Boolean = false,
    fitContent: Boolean = false,
    titleTextAlign: TextAlign = TextAlign.Center,
    titleStyle: PulseTextStyle = PulseTextStyle.Title5,
    dismissEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val canDismiss by rememberUpdatedState(dismissEnabled)
    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = fullScreen || fitContent,
            confirmValueChange = { it != SheetValue.Hidden || canDismiss },
        )
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissEnabled),
        sheetMaxWidth = PulseTokens.bottomSheetMaxWidth,
        containerColor = PulseTheme.colors.surface,
        contentColor = PulseTheme.colors.textPrimary,
    ) {
        // The full-height surface keeps the half-height anchor available by default.
        Column(Modifier.fillMaxWidth().then(if (fitContent) Modifier else Modifier.fillMaxHeight())) {
            PulseText(
                title,
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = PulseTheme.spacing.medium,
                        vertical = PulseTheme.spacing.compact,
                    ).semantics { heading() },
                titleStyle,
                textAlign = titleTextAlign,
            )
            if (fitContent) {
                Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
            } else {
                Column(Modifier.weight(1f).fillMaxWidth(), content = content)
            }
        }
    }
}
