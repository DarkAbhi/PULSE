package dev.abhishekan.pulse.feature.profile.password

internal sealed interface ChangePasswordAction {
    // Not a data class, so the generated toString can never print a password.
    class ChangeField(
        val field: PasswordField,
        val value: String,
    ) : ChangePasswordAction

    data object Save : ChangePasswordAction

    data object ClearSecrets : ChangePasswordAction
}
