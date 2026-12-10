package dev.abhishekan.pulse.feature.profile.apikey

internal sealed interface CreateAPIKeyAction {
    data class ChangeName(
        val value: String,
    ) : CreateAPIKeyAction

    data object Create : CreateAPIKeyAction

    data class TokenCopied(
        val success: Boolean,
    ) : CreateAPIKeyAction

    data object CloseToken : CreateAPIKeyAction

    data object ClearSecrets : CreateAPIKeyAction
}
