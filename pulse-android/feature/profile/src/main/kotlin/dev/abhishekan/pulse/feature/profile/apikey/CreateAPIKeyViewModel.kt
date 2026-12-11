package dev.abhishekan.pulse.feature.profile.apikey

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.model.Outcome
import dev.abhishekan.pulse.core.domain.usecase.AccountValidation
import dev.abhishekan.pulse.core.domain.usecase.CreateAPIKey
import dev.abhishekan.pulse.core.ui.message
import dev.abhishekan.pulse.core.ui.uiText
import dev.abhishekan.pulse.feature.profile.R
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CreateAPIKeyViewModel(
    private val createKey: CreateAPIKey,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val state = MutableStateFlow(CreateAPIKeyUiState(keyName = saved[KEY_NAME] ?: ""))
    internal val uiState = state.asStateFlow()

    private val eventChannel = Channel<CreateAPIKeyEvent>(Channel.BUFFERED)
    internal val events = eventChannel.receiveAsFlow()

    // Bumped whenever secrets are wiped, so a late response cannot surface a token nobody is watching.
    private var secretGeneration = 0L

    init {
        // A request that was in flight, or a token that was never closed, did not survive process death.
        if (saved.get<Boolean>(PENDING) == true || saved.get<Boolean>(TOKEN_NEEDS_REVIEW) == true) {
            finish(CreateAPIKeyResult.NeedsReview)
        }
    }

    internal fun onAction(action: CreateAPIKeyAction) {
        when (action) {
            is CreateAPIKeyAction.ChangeName -> changeName(action.value)
            CreateAPIKeyAction.Create -> create()
            is CreateAPIKeyAction.TokenCopied -> tokenCopied(action.success)
            CreateAPIKeyAction.CloseToken -> closeToken()
            CreateAPIKeyAction.ClearSecrets -> clearSecrets()
        }
    }

    private fun changeName(value: String) {
        if (!state.value.canSubmit) return
        saved[KEY_NAME] = value
        state.update { it.copy(keyName = value, error = null) }
    }

    private fun create() {
        val current = state.value
        if (!current.canSubmit) return
        if (!AccountValidation.validName(current.keyName)) {
            state.update { it.copy(error = uiText(R.string.pulse_profile_name_validation)) }
            return
        }
        saved[PENDING] = true
        state.update { it.copy(busy = true, error = null) }
        val generation = secretGeneration
        viewModelScope.launch {
            val result = createKey(current.keyName)
            ensureActive()
            saved.remove<Boolean>(PENDING)
            when (result) {
                is Outcome.Success -> {
                    saved.remove<String>(KEY_NAME)
                    if (generation != secretGeneration) {
                        state.update { it.copy(busy = false) }
                        finish(CreateAPIKeyResult.NeedsReview)
                    } else {
                        saved[TOKEN_NEEDS_REVIEW] = true
                        state.update { it.copy(busy = false, keyName = "", token = result.value) }
                    }
                }
                is Outcome.Error -> {
                    state.update { it.copy(busy = false) }
                    if (result.failure.mayHaveCreatedKey()) {
                        finish(CreateAPIKeyResult.NeedsReview)
                    } else {
                        state.update { it.copy(error = result.failure.message) }
                    }
                }
            }
        }
    }

    private fun tokenCopied(success: Boolean) {
        if (state.value.token == null) return
        state.update {
            it.copy(tokenCopyMessage = uiText(if (success) R.string.pulse_profile_copied else R.string.pulse_profile_copy_failed))
        }
    }

    private fun closeToken() {
        if (state.value.token == null) return
        saved.remove<Boolean>(TOKEN_NEEDS_REVIEW)
        state.update { it.copy(token = null, tokenCopyMessage = null) }
        finish(CreateAPIKeyResult.Created)
    }

    private fun clearSecrets() {
        secretGeneration++
        if (state.value.token == null) return
        state.update { it.copy(token = null, tokenCopyMessage = null) }
        // The user left without closing the token, so they never confirmed they kept it.
        finish(CreateAPIKeyResult.NeedsReview)
    }

    private fun finish(result: CreateAPIKeyResult) {
        saved.remove<Boolean>(PENDING)
        saved.remove<String>(KEY_NAME)
        // Keep the review marker until the screen is popped, so process death re-delivers it.
        if (result == CreateAPIKeyResult.NeedsReview) saved[TOKEN_NEEDS_REVIEW] = true else saved.remove<Boolean>(TOKEN_NEEDS_REVIEW)
        viewModelScope.launch { eventChannel.send(CreateAPIKeyEvent.Finished(result)) }
    }

    override fun onCleared() {
        secretGeneration++
        state.update { it.copy(token = null, tokenCopyMessage = null) }
    }

    private fun Failure.mayHaveCreatedKey() =
        when (this) {
            Failure.Connection, Failure.Timeout, Failure.Server, Failure.Malformed -> true
            else -> false
        }

    private companion object {
        const val KEY_NAME = "keyName"
        const val PENDING = "pending"
        const val TOKEN_NEEDS_REVIEW = "tokenNeedsReview"
    }
}
