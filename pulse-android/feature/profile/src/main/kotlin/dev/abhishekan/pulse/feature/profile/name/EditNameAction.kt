package dev.abhishekan.pulse.feature.profile.name

internal sealed interface EditNameAction {
    data class ChangeName(
        val value: String,
    ) : EditNameAction

    data object Save : EditNameAction
}
