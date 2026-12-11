package dev.abhishekan.pulse.feature.profile.name

import dev.abhishekan.pulse.core.ui.UiText

/** How the edit-name flow ended, handed back to the profile screen. */
enum class EditNameResult {
    /** The server confirmed the new name. */
    Saved,

    /** The server may have saved the name without confirming it, so the profile must be reviewed. */
    NeedsReview,
}

internal data class EditNameUiState(
    val initialName: String = "",
    val name: String = "",
    val busy: Boolean = false,
    val error: UiText? = null,
) {
    val canSubmit get() = !busy
    val dirty get() = name != initialName
}
