package dev.abhishekan.pulse.feature.profile.password

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.model.Outcome
import dev.abhishekan.pulse.core.domain.usecase.AccountValidation
import dev.abhishekan.pulse.core.domain.usecase.ChangePassword
import dev.abhishekan.pulse.core.ui.DraftSource
import dev.abhishekan.pulse.core.ui.UnsavedChanges
import dev.abhishekan.pulse.core.ui.message
import dev.abhishekan.pulse.core.ui.uiText
import dev.abhishekan.pulse.feature.profile.R
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChangePasswordViewModel(
    private val changePassword: ChangePassword,
    private val saved: SavedStateHandle,
    unsavedChanges: UnsavedChanges = UnsavedChanges(),
) : ViewModel() {
    // Passwords are never written to saved state; only the pending marker is.
    private val state = MutableStateFlow(ChangePasswordUiState())
    internal val uiState = state.asStateFlow()

    private val eventChannel = Channel<ChangePasswordEvent>(Channel.BUFFERED)
    internal val events = eventChannel.receiveAsFlow()

    init {
        unsavedChanges.track(DraftSource.Profile, state.map { it.dirty }, viewModelScope)
        // A request that was in flight did not survive process death, so its outcome is unknown.
        if (saved.get<Boolean>(PENDING) == true) finish(ChangePasswordResult.NeedsReview)
    }

    internal fun onAction(action: ChangePasswordAction) {
        when (action) {
            is ChangePasswordAction.ChangeField -> changeField(action.field, action.value)
            ChangePasswordAction.Save -> save()
            ChangePasswordAction.ClearSecrets -> clearSecrets()
        }
    }

    private fun changeField(
        field: PasswordField,
        value: String,
    ) {
        if (!state.value.canSubmit) return
        state.update { it.copy(passwords = it.passwords.change(field, value), error = null) }
    }

    private fun save() {
        val current = state.value
        if (!current.canSubmit) return
        val draft = current.passwords
        if (!AccountValidation.validPassword(draft.current, draft.next, draft.confirmation)) {
            state.update { it.copy(error = uiText(R.string.pulse_profile_password_validation)) }
            return
        }
        saved[PENDING] = true
        state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val result = changePassword(draft.current, draft.next, draft.confirmation)
            ensureActive()
            when (result) {
                is Outcome.Success -> finish(ChangePasswordResult.Changed)
                is Outcome.Error ->
                    if (result.failure.mayHaveChanged()) {
                        finish(ChangePasswordResult.NeedsReview)
                    } else {
                        saved.remove<Boolean>(PENDING)
                        val error =
                            if (result.failure == Failure.InvalidCredentials) {
                                uiText(R.string.pulse_profile_wrong_password)
                            } else {
                                result.failure.message
                            }
                        state.update { it.copy(busy = false, error = error) }
                    }
            }
        }
    }

    private fun clearSecrets() {
        state.update { it.copy(passwords = PasswordFields()) }
    }

    private fun finish(result: ChangePasswordResult) {
        clearSecrets()
        // Keep the pending marker until the screen is popped, so process death re-delivers the review.
        if (result == ChangePasswordResult.NeedsReview) saved[PENDING] = true else saved.remove<Boolean>(PENDING)
        viewModelScope.launch { eventChannel.send(ChangePasswordEvent.Finished(result)) }
    }

    override fun onCleared() {
        clearSecrets()
    }

    private fun Failure.mayHaveChanged() =
        when (this) {
            Failure.Connection, Failure.Timeout, Failure.Server, Failure.Malformed -> true
            else -> false
        }

    private companion object {
        const val PENDING = "pending"
    }
}
