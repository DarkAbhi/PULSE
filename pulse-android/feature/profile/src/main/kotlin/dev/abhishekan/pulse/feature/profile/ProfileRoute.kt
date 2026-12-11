package dev.abhishekan.pulse.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import dev.abhishekan.pulse.core.domain.model.ThemePreference
import dev.abhishekan.pulse.core.domain.model.UserTimeZone
import dev.abhishekan.pulse.core.ui.UiText
import dev.abhishekan.pulse.core.ui.components.PulseDialog
import dev.abhishekan.pulse.core.ui.patterns.PulseScreenScaffold
import dev.abhishekan.pulse.core.ui.patterns.PulseSnackbarEffect
import dev.abhishekan.pulse.feature.profile.apikey.CreateAPIKeyResult
import dev.abhishekan.pulse.feature.profile.name.EditNameResult
import dev.abhishekan.pulse.feature.profile.password.ChangePasswordResult
import kotlinx.coroutines.flow.map
import org.koin.androidx.compose.koinViewModel

@Composable
fun ProfileSetupPrompt(
    onSetup: () -> Unit,
    onSkip: () -> Unit,
) {
    PulseDialog(
        stringResource(R.string.pulse_profile_onboard_title),
        stringResource(R.string.pulse_profile_onboard_body),
        stringResource(R.string.pulse_profile_set_name),
        onSetup,
        onSkip,
        dismissLabel = stringResource(R.string.pulse_profile_not_now),
    )
}

@Composable
fun ProfileRoute(
    username: String,
    theme: ThemePreference,
    appearanceError: UiText?,
    onTheme: (ThemePreference) -> Unit,
    loggingOut: Boolean,
    otherEdits: Boolean,
    onLogout: () -> Unit,
    onEditName: (currentName: String) -> Unit,
    onChangePassword: () -> Unit,
    onCreateKey: () -> Unit,
    results: ProfileChildResults,
    onResultConsumed: (ProfileChildResult) -> Unit,
    viewModel: ProfileViewModel = koinViewModel(),
    backLabel: String? = null,
    debugContent: @Composable () -> Unit = {},
) {
    val timeZone by UserTimeZone.changes.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val messages =
        remember(viewModel, lifecycle) {
            viewModel.events.flowWithLifecycle(lifecycle).map { it.message }
        }
    PulseSnackbarEffect(messages)
    LaunchedEffect(viewModel, results.createKey) {
        results.createKey?.let {
            viewModel.onAction(ProfileAction.KeyCreationFinished(it == CreateAPIKeyResult.NeedsReview))
            onResultConsumed(ProfileChildResult.CreateKey)
        }
    }
    LaunchedEffect(viewModel, results.editName) {
        results.editName?.let {
            viewModel.onAction(ProfileAction.NameEditFinished(it == EditNameResult.NeedsReview))
            onResultConsumed(ProfileChildResult.EditName)
        }
    }
    LaunchedEffect(viewModel, results.changePassword) {
        results.changePassword?.let {
            viewModel.onAction(ProfileAction.PasswordChangeFinished(it == ChangePasswordResult.NeedsReview))
            onResultConsumed(ProfileChildResult.ChangePassword)
        }
    }
    PulseScreenScaffold(
        title = stringResource(R.string.pulse_profile_screen_title),
        showTopBar = backLabel != null,
        backLabel = backLabel,
        backEnabled = !state.busy,
    ) {
        ProfileScreen(
            state = state,
            username = username,
            theme = theme,
            appearanceError = appearanceError,
            loggingOut = loggingOut,
            otherEdits = otherEdits,
            timeZone = timeZone,
            onTheme = onTheme,
            onLogout = onLogout,
            onAction = viewModel::onAction,
            onEditName = onEditName,
            onChangePassword = onChangePassword,
            onCreateKey = onCreateKey,
            dashboardSettings = { DashboardViewSettings() },
            debugContent = debugContent,
        )
    }
}

/** The screens opened from the profile that hand a result back to it. */
enum class ProfileChildResult { CreateKey, EditName, ChangePassword }

/** Results handed back by screens opened from the profile, waiting to be applied. */
data class ProfileChildResults(
    val createKey: CreateAPIKeyResult? = null,
    val editName: EditNameResult? = null,
    val changePassword: ChangePasswordResult? = null,
)
