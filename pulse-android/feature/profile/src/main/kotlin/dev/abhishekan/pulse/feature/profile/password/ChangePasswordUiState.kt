package dev.abhishekan.pulse.feature.profile.password

import dev.abhishekan.pulse.core.ui.UiText

/** How the change-password flow ended, handed back to the profile screen. */
enum class ChangePasswordResult {
    /** The server confirmed the new password. */
    Changed,

    /** The password may have changed without confirmation, so the user must be told. */
    NeedsReview,
}

internal enum class PasswordField { Current, Next, Confirmation }

// Passwords must stay in memory and out of generated toString output.
internal class PasswordFields(
    val current: String = "",
    val next: String = "",
    val confirmation: String = "",
) {
    val isDirty: Boolean
        get() = current.isNotEmpty() || next.isNotEmpty() || confirmation.isNotEmpty()

    fun change(
        field: PasswordField,
        value: String,
    ): PasswordFields =
        when (field) {
            PasswordField.Current -> PasswordFields(value, next, confirmation)
            PasswordField.Next -> PasswordFields(current, value, confirmation)
            PasswordField.Confirmation -> PasswordFields(current, next, value)
        }
}

internal data class ChangePasswordUiState(
    val passwords: PasswordFields = PasswordFields(),
    val busy: Boolean = false,
    val error: UiText? = null,
) {
    val canSubmit get() = !busy
    val dirty get() = passwords.isDirty
}
