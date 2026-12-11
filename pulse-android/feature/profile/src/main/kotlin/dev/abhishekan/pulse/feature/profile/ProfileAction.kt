package dev.abhishekan.pulse.feature.profile

internal sealed interface ProfileAction {
    data object Refresh : ProfileAction

    data object RefreshProfile : ProfileAction

    data object RefreshKeys : ProfileAction

    data object RefreshReview : ProfileAction

    data class SaveCurrency(
        val value: String,
    ) : ProfileAction

    data class SaveTimeZone(
        val value: String,
    ) : ProfileAction

    data class RevokeKey(
        val id: Long,
    ) : ProfileAction

    data object AcknowledgeReview : ProfileAction

    data class KeyCreationFinished(
        val needsReview: Boolean,
    ) : ProfileAction

    data class NameEditFinished(
        val needsReview: Boolean,
    ) : ProfileAction

    data class PasswordChangeFinished(
        val needsReview: Boolean,
    ) : ProfileAction
}
