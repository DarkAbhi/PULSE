package dev.abhishekan.pulse.feature.profile.name

internal sealed interface EditNameEvent {
    data class Finished(
        val result: EditNameResult,
    ) : EditNameEvent
}
