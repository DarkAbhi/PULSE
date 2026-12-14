package dev.abhishekan.pulse.feature.profile.password

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import dev.abhishekan.pulse.core.ui.components.PulsePasswordField
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.pagePadding
import dev.abhishekan.pulse.core.ui.patterns.PulseFormAction
import dev.abhishekan.pulse.core.ui.patterns.PulseFormActions
import dev.abhishekan.pulse.core.ui.patterns.PulseFormLayout
import dev.abhishekan.pulse.core.ui.patterns.PulseScreenScaffold
import dev.abhishekan.pulse.feature.profile.R
import org.koin.androidx.compose.koinViewModel
import dev.abhishekan.pulse.core.ui.R as CoreUiR

@Composable
fun ChangePasswordRoute(
    onBack: () -> Unit,
    onFinished: (ChangePasswordResult) -> Unit,
    viewModel: ChangePasswordViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val finished by rememberUpdatedState(onFinished)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        viewModel.events.flowWithLifecycle(lifecycle).collect { event ->
            when (event) {
                is ChangePasswordEvent.Finished -> finished(event.result)
            }
        }
    }
    PulseHideNavigation(true)
    val activity = LocalContext.current as? Activity
    DisposableEffect(viewModel, activity) {
        onDispose {
            if (activity?.isChangingConfigurations != true) {
                viewModel.onAction(ChangePasswordAction.ClearSecrets)
            }
        }
    }
    // The whole screen holds passwords, so keep it out of screenshots and recents for its lifetime.
    DisposableEffect(activity) {
        val window = activity?.window
        val flag = WindowManager.LayoutParams.FLAG_SECURE
        val addedSecureFlag = window != null && (window.attributes.flags and flag) == 0
        if (addedSecureFlag) window.addFlags(flag)
        onDispose { if (addedSecureFlag) window.clearFlags(flag) }
    }
    PulseScreenScaffold(
        title = stringResource(R.string.pulse_profile_password),
        backLabel = stringResource(R.string.pulse_profile_back_to_you),
        backEnabled = !state.busy,
    ) {
        ChangePasswordScreen(state, viewModel::onAction, onBack)
    }
}

@Composable
private fun ChangePasswordScreen(
    state: ChangePasswordUiState,
    onAction: (ChangePasswordAction) -> Unit,
    onBack: () -> Unit,
) {
    var discarding by rememberSaveable { mutableStateOf(false) }
    val cancel = { if (state.dirty) discarding = true else onBack() }
    // Plain back is left to the NavHost so the predictive-back animation still runs.
    BackHandler(state.busy || state.dirty) {
        if (!state.busy) cancel()
    }
    ChangePasswordScreenContent(state, onAction, cancel)
    if (discarding && state.dirty) {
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
private fun ChangePasswordScreenContent(
    state: ChangePasswordUiState,
    onAction: (ChangePasswordAction) -> Unit,
    onCancel: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val moveNext = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) })
    val passwordKeyboard = { imeAction: ImeAction ->
        KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = imeAction)
    }
    PulseAdaptiveLayout(Modifier.fillMaxSize().padding(LocalPulseContentPadding.current).imePadding()) { size ->
        PulseFormLayout(
            modifier = Modifier.widthIn(max = PulseTokens.contentWidth),
            scrollContentModifier = Modifier.padding(size.pagePadding),
            footer = {
                PulseFormActions(
                    primary =
                        PulseFormAction(
                            stringResource(CoreUiR.string.pulse_ui_save),
                            { onAction(ChangePasswordAction.Save) },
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
                PulsePasswordField(
                    state.passwords.current,
                    { onAction(ChangePasswordAction.ChangeField(PasswordField.Current, it)) },
                    stringResource(R.string.pulse_profile_current),
                    Modifier.fillMaxWidth().semantics { contentType = ContentType.Password },
                    enabled = state.canSubmit,
                    keyboardOptions = passwordKeyboard(ImeAction.Next),
                    keyboardActions = moveNext,
                )
                PulsePasswordField(
                    state.passwords.next,
                    { onAction(ChangePasswordAction.ChangeField(PasswordField.Next, it)) },
                    stringResource(R.string.pulse_profile_new),
                    Modifier.fillMaxWidth().semantics { contentType = ContentType.NewPassword },
                    enabled = state.canSubmit,
                    keyboardOptions = passwordKeyboard(ImeAction.Next),
                    keyboardActions = moveNext,
                )
                PulsePasswordField(
                    state.passwords.confirmation,
                    { onAction(ChangePasswordAction.ChangeField(PasswordField.Confirmation, it)) },
                    stringResource(R.string.pulse_profile_confirmation),
                    Modifier.fillMaxWidth().semantics { contentType = ContentType.NewPassword },
                    enabled = state.canSubmit,
                    keyboardOptions = passwordKeyboard(ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAction(ChangePasswordAction.Save) }),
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
private fun ChangePasswordScreenContentPreview() {
    PulseTheme {
        ChangePasswordScreenContent(ChangePasswordUiState(), onAction = {}, onCancel = {})
    }
}
