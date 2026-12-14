package dev.abhishekan.pulse.feature.profile.apikey

internal sealed interface CreateAPIKeyEvent {
    data class Finished(
        val result: CreateAPIKeyResult,
    ) : CreateAPIKeyEvent
}
