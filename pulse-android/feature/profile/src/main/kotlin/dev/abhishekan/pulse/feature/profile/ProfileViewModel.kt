package dev.abhishekan.pulse.feature.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.model.Outcome
import dev.abhishekan.pulse.core.domain.repository.ProfileRepository
import dev.abhishekan.pulse.core.domain.usecase.RevokeAPIKey
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileCurrency
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileTimeZone
import dev.abhishekan.pulse.core.ui.UiText
import dev.abhishekan.pulse.core.ui.message
import dev.abhishekan.pulse.core.ui.uiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val profile: ProfileRepository,
    private val revokeKey: RevokeAPIKey,
    private val saved: SavedStateHandle,
    private val saveCurrency: SaveProfileCurrency,
    private val saveTimeZone: SaveProfileTimeZone,
) : ViewModel() {
    private val state = MutableStateFlow(restoreState())
    internal val uiState = state.asStateFlow()

    private val eventChannel = Channel<ProfileEvent>(Channel.BUFFERED)
    internal val events = eventChannel.receiveAsFlow()

    private var profileJob: Job? = null
    private var keysJob: Job? = null

    init {
        refreshAll()
    }

    internal fun onAction(action: ProfileAction) {
        when (action) {
            ProfileAction.Refresh -> refreshAll()
            ProfileAction.RefreshProfile -> refreshProfile()
            ProfileAction.RefreshKeys -> refreshKeys()
            ProfileAction.RefreshReview -> refreshReview()
            is ProfileAction.SaveCurrency -> saveCurrencyPreference(action.value)
            is ProfileAction.SaveTimeZone -> saveTimeZonePreference(action.value)
            is ProfileAction.RevokeKey -> revoke(action.id)
            ProfileAction.AcknowledgeReview -> acknowledgeReview()
            is ProfileAction.KeyCreationFinished -> keyCreationFinished(action.needsReview)
            is ProfileAction.NameEditFinished -> accountEditFinished(ProfileMutation.Name, action.needsReview)
            is ProfileAction.PasswordChangeFinished -> accountEditFinished(ProfileMutation.Password, action.needsReview)
        }
    }

    private fun restoreState(): ProfileUiState {
        val pending = saved.get<String>("pending")
        val review =
            when {
                pending != null -> ProfileMutation.entries.find { it.savedValue == pending } ?: ProfileMutation.Key
                saved.get<Boolean>("tokenNeedsReview") == true -> ProfileMutation.Key
                else -> null
            }
        return ProfileUiState(review = review)
    }

    private fun refreshAll() {
        refreshProfile()
        refreshKeys()
    }

    private fun refreshProfile(restart: Boolean = false) {
        if (!restart && profileJob?.isActive == true) return
        profileJob?.cancel()
        state.update { it.copy(profileLoad = ProfileLoad.Loading(it.profile)) }
        profileJob =
            viewModelScope.launch {
                val result = profile.profile()
                ensureActive()
                state.update {
                    when (result) {
                        is Outcome.Success -> it.copy(profileLoad = ProfileLoad.Loaded(result.value))
                        is Outcome.Error -> it.copy(profileLoad = ProfileLoad.Failed(result.failure, it.profile))
                    }
                }
            }
    }

    private fun refreshKeys(restart: Boolean = false) {
        if (!restart && keysJob?.isActive == true) return
        keysJob?.cancel()
        state.update { it.copy(keysLoad = ProfileLoad.Loading(it.keysLoad.data)) }
        keysJob =
            viewModelScope.launch {
                val result = profile.keys()
                ensureActive()
                state.update {
                    when (result) {
                        is Outcome.Success -> it.copy(keysLoad = ProfileLoad.Loaded(result.value))
                        is Outcome.Error -> it.copy(keysLoad = ProfileLoad.Failed(result.failure, it.keysLoad.data))
                    }
                }
            }
    }

    private fun refreshReview(restart: Boolean = false) {
        val review = state.value.review ?: return
        if (review.reviewsProfile) refreshProfile(restart)
        if (review.reviewsKeys) refreshKeys(restart)
    }

    private fun acknowledgeReview() {
        if (!state.value.reviewed || state.value.busy) return
        saved.remove<String>("pending")
        saved.remove<Boolean>("tokenNeedsReview")
        state.update { it.copy(review = null, currencyError = null, timeZoneError = null) }
    }

    private fun keyCreationFinished(needsReview: Boolean) {
        if (needsReview) {
            // The create screen may have made a key the user never saw; block mutations until reviewed.
            saved["tokenNeedsReview"] = true
            state.update { it.copy(review = ProfileMutation.Key) }
        }
        refreshKeys(restart = true)
    }

    private fun accountEditFinished(
        mutation: ProfileMutation,
        needsReview: Boolean,
    ) {
        if (needsReview) {
            // The edit screen could not confirm the change; block mutations until it is reviewed.
            saved["pending"] = mutation.savedValue
            state.update { it.copy(review = mutation) }
            refreshReview(restart = true)
            return
        }
        refreshProfile(restart = true)
        val message = if (mutation == ProfileMutation.Password) R.string.pulse_profile_password_changed else R.string.pulse_profile_saved
        viewModelScope.launch { eventChannel.send(ProfileEvent(uiText(message))) }
    }

    private fun saveTimeZonePreference(value: String) {
        if (!state.value.canEditPreferences) return
        mutate(ProfileMutation.TimeZone, R.string.pulse_profile_saved, { saveTimeZone(value) }) { updated ->
            copy(profileLoad = ProfileLoad.Loaded(checkNotNull(profile).copy(timezone = updated)))
        }
    }

    private fun saveCurrencyPreference(value: String) {
        if (!state.value.canEditPreferences) return
        mutate(ProfileMutation.Currency, R.string.pulse_profile_saved, { saveCurrency(value) }) { updated ->
            copy(profileLoad = ProfileLoad.Loaded(checkNotNull(profile).copy(currency = updated)))
        }
    }

    private fun revoke(id: Long) {
        if (!state.value.canMutate) return
        mutate(ProfileMutation.Revoke, R.string.pulse_profile_revoked, { revokeKey(id) }) {
            val remaining = keys.filterNot { key -> key.id == id }
            copy(keysLoad = ProfileLoad.Loaded(remaining))
        }
    }

    private fun <T> mutate(
        mutation: ProfileMutation,
        successMessage: Int? = null,
        request: suspend () -> Outcome<T>,
        applySuccess: ProfileUiState.(T) -> ProfileUiState,
    ) {
        saved["pending"] = mutation.savedValue
        state.update { it.withError(mutation, null).copy(busy = true) }
        viewModelScope.launch {
            val result = request()
            ensureActive()
            when (result) {
                is Outcome.Success -> {
                    saved.remove<String>("pending")
                    state.update { it.copy(busy = false, review = null).applySuccess(result.value) }
                    refreshProfile(restart = true)
                    refreshKeys(restart = true)
                    successMessage?.let { eventChannel.send(ProfileEvent(uiText(it))) }
                }
                is Outcome.Error -> handleMutationError(mutation, result.failure)
            }
        }
    }

    private suspend fun handleMutationError(
        mutation: ProfileMutation,
        failure: Failure,
    ) {
        val needsReview =
            when (failure) {
                Failure.Connection, Failure.Timeout, Failure.Server, Failure.Malformed -> true
                else -> false
            }
        if (!needsReview) saved.remove<String>("pending")
        val error = failure.message
        state.update { it.withError(mutation, error).copy(busy = false, review = mutation.takeIf { needsReview }) }
        if (needsReview) refreshReview(restart = true)
        if (!needsReview && mutation == ProfileMutation.Revoke) eventChannel.send(ProfileEvent(error))
    }

    private fun ProfileUiState.withError(
        mutation: ProfileMutation,
        error: UiText?,
    ): ProfileUiState =
        when (mutation) {
            ProfileMutation.Currency -> copy(currencyError = error)
            ProfileMutation.TimeZone -> copy(timeZoneError = error)
            else -> this
        }
}
