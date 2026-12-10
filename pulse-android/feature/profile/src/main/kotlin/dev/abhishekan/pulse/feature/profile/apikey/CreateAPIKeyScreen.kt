package dev.abhishekan.pulse.feature.profile.apikey

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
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
import dev.abhishekan.pulse.core.ui.asString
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
fun CreateAPIKeyRoute(
    onBack: () -> Unit,
    onFinished: (CreateAPIKeyResult) -> Unit,
    viewModel: CreateAPIKeyViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val finished by rememberUpdatedState(onFinished)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        viewModel.events.flowWithLifecycle(lifecycle).collect { event ->
            when (event) {
                is CreateAPIKeyEvent.Finished -> finished(event.result)
            }
        }
    }
    PulseHideNavigation(true)
    val context = LocalContext.current
    val activity = context as? Activity
    DisposableEffect(viewModel, activity) {
        onDispose {
            if (activity?.isChangingConfigurations != true) {
                viewModel.onAction(CreateAPIKeyAction.ClearSecrets)
            }
        }
    }
    val sensitive = state.token != null
    DisposableEffect(activity, sensitive) {
        val window = activity?.window
        val flag = WindowManager.LayoutParams.FLAG_SECURE
        val addedSecureFlag = sensitive && window != null && (window.attributes.flags and flag) == 0
        if (addedSecureFlag) window.addFlags(flag)
        onDispose { if (addedSecureFlag) window.clearFlags(flag) }
    }
    PulseScreenScaffold(
        title = stringResource(R.string.pulse_profile_create_key),
        backLabel = stringResource(R.string.pulse_profile_back_to_you),
        backEnabled = !state.busy,
    ) {
        CreateAPIKeyScreen(state, viewModel::onAction, onBack)
    }
    state.token?.let { created ->
        PulseDialog(
            stringResource(R.string.pulse_profile_token_title),
            stringResource(R.string.pulse_profile_token_content, created.token, state.tokenCopyMessage?.asString().orEmpty()),
            stringResource(R.string.pulse_profile_copy),
            { viewModel.onAction(CreateAPIKeyAction.TokenCopied(copySecret(context, created.token))) },
            { viewModel.onAction(CreateAPIKeyAction.CloseToken) },
            dismissLabel = stringResource(R.string.pulse_profile_close),
        )
    }
}

@Composable
private fun CreateAPIKeyScreen(
    state: CreateAPIKeyUiState,
    onAction: (CreateAPIKeyAction) -> Unit,
    onBack: () -> Unit,
) {
    var discarding by rememberSaveable { mutableStateOf(false) }
    val cancel = { if (state.dirty) discarding = true else onBack() }
    // Plain back is left to the NavHost so the predictive-back animation still runs.
    BackHandler(state.busy || state.token != null || state.dirty) {
        when {
            state.busy -> Unit
            state.token != null -> onAction(CreateAPIKeyAction.CloseToken)
            else -> cancel()
        }
    }
    CreateAPIKeyScreenContent(state, onAction, cancel)
    if (discarding && state.token == null) {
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
private fun CreateAPIKeyScreenContent(
    state: CreateAPIKeyUiState,
    onAction: (CreateAPIKeyAction) -> Unit,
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
                            stringResource(CoreUiR.string.pulse_ui_create),
                            { onAction(CreateAPIKeyAction.Create) },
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
                    state.keyName,
                    { onAction(CreateAPIKeyAction.ChangeName(it)) },
                    stringResource(R.string.pulse_profile_key_name),
                    Modifier.fillMaxWidth(),
                    enabled = state.canSubmit,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAction(CreateAPIKeyAction.Create) }),
                    labelAbove = true,
                    placeholder = {
                        PulseText(stringResource(R.string.pulse_profile_key_name_hint), color = PulseTheme.colors.textSecondary)
                    },
                    supportingText = { PulseText(stringResource(R.string.pulse_profile_key_name_helper)) },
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

// The string constant is inlined; older systems ignore this preview hint.
@SuppressLint("InlinedApi")
private fun copySecret(
    context: Context,
    token: String,
): Boolean =
    try {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText(context.getString(R.string.pulse_profile_clipboard_label), token)
        clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        @Suppress("UsePropertyAccessSyntax")
        clipboard.setPrimaryClip(clip)
        clipboard.primaryClip
            ?.getItemAt(0)
            ?.text
            ?.toString() == token
    } catch (_: Exception) {
        false
    }

@Preview(showBackground = true)
@Composable
private fun CreateAPIKeyScreenContentPreview() {
    PulseTheme {
        CreateAPIKeyScreenContent(CreateAPIKeyUiState(keyName = "Home Assistant"), onAction = {}, onCancel = {})
    }
}
