package dev.abhishekan.pulse.feature.profile.name

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import dev.abhishekan.pulse.core.ui.LocalPulseContentPadding
import dev.abhishekan.pulse.core.ui.PulseAdaptiveLayout
import dev.abhishekan.pulse.core.ui.PulseHideNavigation
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.components.PulseCard
import dev.abhishekan.pulse.core.ui.components.PulseDialog
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextField
import dev.abhishekan.pulse.core.ui.pagePadding
import dev.abhishekan.pulse.core.ui.patterns.PulseFormAction
import dev.abhishekan.pulse.core.ui.patterns.PulseFormActions
import dev.abhishekan.pulse.core.ui.patterns.PulseFormLayout
import dev.abhishekan.pulse.core.ui.patterns.PulseScreenScaffold
import dev.abhishekan.pulse.feature.profile.R
import org.koin.androidx.compose.koinViewModel
import dev.abhishekan.pulse.core.ui.R as CoreUiR

@Composable
fun EditNameRoute(
    onBack: () -> Unit,
    onFinished: (EditNameResult) -> Unit,
    viewModel: EditNameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val finished by rememberUpdatedState(onFinished)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        viewModel.events.flowWithLifecycle(lifecycle).collect { event ->
            when (event) {
                is EditNameEvent.Finished -> finished(event.result)
            }
        }
    }
    PulseHideNavigation(true)
    PulseScreenScaffold(
        title = stringResource(R.string.pulse_profile_edit_name),
        backLabel = stringResource(R.string.pulse_profile_back_to_you),
        backEnabled = !state.busy,
    ) {
        EditNameScreen(state, viewModel::onAction, onBack)
    }
}

@Composable
private fun EditNameScreen(
    state: EditNameUiState,
    onAction: (EditNameAction) -> Unit,
    onBack: () -> Unit,
) {
    var discarding by rememberSaveable { mutableStateOf(false) }
    val cancel = { if (state.dirty) discarding = true else onBack() }
    // Plain back is left to the NavHost so the predictive-back animation still runs.
    BackHandler(state.busy || state.dirty) {
        if (!state.busy) cancel()
    }
    EditNameScreenContent(state, onAction, cancel)
    if (discarding) {
        PulseDialog(
            stringResource(R.string.pulse_profile_discard_title),
            stringResource(R.string.pulse_profile_discard_body),
            stringResource(R.string.pulse_profile_discard),
            {
                discarding = false
                onBack()
            },
            { discarding = false },
        )
    }
}

@Composable
private fun EditNameScreenContent(
    state: EditNameUiState,
    onAction: (EditNameAction) -> Unit,
    onCancel: () -> Unit,
) {
    PulseAdaptiveLayout(Modifier.fillMaxSize().padding(LocalPulseContentPadding.current).imePadding()) { size ->
        PulseFormLayout(
            modifier = Modifier.widthIn(max = PulseTokens.contentWidth),
            scrollContentModifier = Modifier.padding(size.pagePadding),
            footer = {
                PulseFormActions(
                    primary =
                        PulseFormAction(
                            stringResource(CoreUiR.string.pulse_ui_save),
                            { onAction(EditNameAction.Save) },
                            enabled = state.canSubmit,
                            loading = state.busy,
                        ),
                    secondary = PulseFormAction(stringResource(CoreUiR.string.pulse_ui_cancel), onCancel, enabled = !state.busy),
                    modifier =
                        Modifier
                            .align(Alignment.Start)
                            .padding(horizontal = size.pagePadding)
                            .widthIn(max = PulseTokens.readingWidth),
                )
            },
        ) {
            PulseCard(Modifier.widthIn(max = PulseTokens.readingWidth).fillMaxWidth()) {
                PulseTextField(
                    state.name,
                    { onAction(EditNameAction.ChangeName(it)) },
                    stringResource(R.string.pulse_profile_name),
                    Modifier.fillMaxWidth().semantics { contentType = ContentType.PersonFullName },
                    enabled = state.canSubmit,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAction(EditNameAction.Save) }),
                )
                state.error?.let {
                    PulseText(
                        it,
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = PulseTheme.colors.error,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditNameScreenContentPreview() {
    PulseTheme {
        EditNameScreenContent(EditNameUiState(initialName = "Asha", name = "Asha"), onAction = {}, onCancel = {})
    }
}
