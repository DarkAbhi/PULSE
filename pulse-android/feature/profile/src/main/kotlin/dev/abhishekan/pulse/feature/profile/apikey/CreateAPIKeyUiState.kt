package dev.abhishekan.pulse.feature.profile.apikey

import dev.abhishekan.pulse.core.domain.model.CreatedAPIKey
import dev.abhishekan.pulse.core.ui.UiText

/** How the create flow ended, handed back to the profile screen. */
enum class CreateAPIKeyResult {
    /** The key was created and its one-time token was shown. */
    Created,

    /** The server may have created a key the user never saw, so the key list must be reviewed. */
    NeedsReview,
}

internal data class CreateAPIKeyUiState(
    val keyName: String = "",
    val busy: Boolean = false,
    val error: UiText? = null,
    val token: CreatedAPIKey? = null,
    val tokenCopyMessage: UiText? = null,
) {
    val canSubmit get() = !busy && token == null
    val dirty get() = keyName.isNotBlank()
}
