package dev.abhishekan.pulse.feature.profile.password

internal sealed interface ChangePasswordEvent {
    data class Finished(
        val result: ChangePasswordResult,
    ) : ChangePasswordEvent
}
