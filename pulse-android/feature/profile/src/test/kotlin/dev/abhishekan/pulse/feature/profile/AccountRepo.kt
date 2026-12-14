package dev.abhishekan.pulse.feature.profile

import dev.abhishekan.pulse.core.domain.model.APIKey
import dev.abhishekan.pulse.core.domain.model.CreatedAPIKey
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.model.Outcome
import dev.abhishekan.pulse.core.domain.model.Profile
import dev.abhishekan.pulse.core.domain.repository.ProfileRepository
import kotlinx.coroutines.CompletableDeferred

/** Fake for the account edit screens: records name and password writes only. */
internal class AccountRepo : ProfileRepository {
    var writes = 0
    var received = ""
    var gate: CompletableDeferred<Unit>? = null
    var failure: Failure? = null

    override suspend fun saveName(name: String): Outcome<Profile> {
        writes++
        received = name
        gate?.await()
        return failure?.let { Outcome.Error(it) } ?: Outcome.Success(Profile(name))
    }

    override suspend fun changePassword(
        current: String,
        next: String,
    ): Outcome<Unit> {
        writes++
        received = "$current|$next"
        gate?.await()
        return failure?.let { Outcome.Error(it) } ?: Outcome.Success(Unit)
    }

    override suspend fun profile(): Outcome<Profile> = error("unused")

    override suspend fun saveCurrency(currency: String): Outcome<String> = error("unused")

    override suspend fun saveTimeZone(timezone: String): Outcome<String> = error("unused")

    override suspend fun keys(): Outcome<List<APIKey>> = error("unused")

    override suspend fun createKey(name: String): Outcome<CreatedAPIKey> = error("unused")

    override suspend fun revokeKey(id: Long): Outcome<Unit> = error("unused")
}
