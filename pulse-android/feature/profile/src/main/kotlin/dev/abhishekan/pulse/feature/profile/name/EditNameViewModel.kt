package dev.abhishekan.pulse.feature.profile.name

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.model.Outcome
import dev.abhishekan.pulse.core.domain.usecase.AccountValidation
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileName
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

class EditNameViewModel(
    private val saveName: SaveProfileName,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val state =
        MutableStateFlow(
            saved.get<String>(INITIAL_NAME).orEmpty().let { initial ->
                EditNameUiState(initialName = initial, name = saved[DRAFT] ?: initial)
            },
        )
    internal val uiState = state.asStateFlow()

    private val eventChannel = Channel<EditNameEvent>(Channel.BUFFERED)
    internal val events = eventChannel.receiveAsFlow()

    init {
        // A save that was in flight did not survive process death, so its outcome is unknown.
        if (saved.get<Boolean>(PENDING) == true) finish(EditNameResult.NeedsReview)
    }

    internal fun onAction(action: EditNameAction) {
        when (action) {
            is EditNameAction.ChangeName -> changeName(action.value)
            EditNameAction.Save -> save()
        }
    }

    private fun changeName(value: String) {
        if (!state.value.canSubmit) return
        saved[DRAFT] = value
        state.update { it.copy(name = value, error = null) }
    }

    private fun save() {
        val current = state.value
        if (!current.canSubmit) return
        if (!AccountValidation.validName(current.name)) {
            state.update { it.copy(error = uiText(R.string.pulse_profile_name_validation)) }
            return
        }
        saved[PENDING] = true
        state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val result = saveName(current.name)
            ensureActive()
            when (result) {
                is Outcome.Success -> finish(EditNameResult.Saved)
                is Outcome.Error ->
                    if (result.failure.mayHaveSaved()) {
                        finish(EditNameResult.NeedsReview)
                    } else {
                        saved.remove<Boolean>(PENDING)
                        state.update { it.copy(busy = false, error = result.failure.message) }
                    }
            }
        }
    }

    private fun finish(result: EditNameResult) {
        saved.remove<String>(DRAFT)
        // Keep the pending marker until the screen is popped, so process death re-delivers the review.
        if (result == EditNameResult.NeedsReview) saved[PENDING] = true else saved.remove<Boolean>(PENDING)
        viewModelScope.launch { eventChannel.send(EditNameEvent.Finished(result)) }
    }

    private fun Failure.mayHaveSaved() =
        when (this) {
            Failure.Connection, Failure.Timeout, Failure.Server, Failure.Malformed -> true
            else -> false
        }

    companion object {
        /** Navigation argument carrying the name the server last reported. */
        const val INITIAL_NAME = "name"
        private const val DRAFT = "draft"
        private const val PENDING = "pending"
    }
}
