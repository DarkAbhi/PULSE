package dev.abhishekan.pulse.feature.profile
import androidx.lifecycle.SavedStateHandle
import dev.abhishekan.pulse.core.domain.model.APIKey
import dev.abhishekan.pulse.core.domain.model.CreatedAPIKey
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.model.Outcome
import dev.abhishekan.pulse.core.domain.model.Profile
import dev.abhishekan.pulse.core.domain.repository.ProfileRepository
import dev.abhishekan.pulse.core.domain.usecase.RevokeAPIKey
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileCurrency
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileTimeZone
import dev.abhishekan.pulse.core.ui.uiText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @Before fun before() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After fun after() {
        Dispatchers.resetMain()
    }

    private class Repo : ProfileRepository {
        var value = Profile("Asha")
        var loadFailure: Failure? = null
        var profileReadGate: CompletableDeferred<Unit>? = null
        var keysReadGate: CompletableDeferred<Unit>? = null
        var keyReads = 0
        var keyValues = listOf(APIKey(1, "Fixture", "lt_aaaa", Instant.EPOCH))
        var writes = 0
        var gate: CompletableDeferred<Unit>? = null
        var failure: Failure? = null
        var received = ""
        val token = "lt_" + "a".repeat(64)

        override suspend fun profile(): Outcome<Profile> {
            val snapshot = value
            profileReadGate?.await()
            return loadFailure?.let { Outcome.Error(it) } ?: Outcome.Success(snapshot)
        }

        override suspend fun saveCurrency(currency: String): Outcome<String> {
            writes++
            failure?.let { return Outcome.Error(it) }
            value = value.copy(currency = currency)
            return Outcome.Success(currency)
        }

        override suspend fun saveTimeZone(timezone: String): Outcome<String> {
            writes++
            failure?.let { return Outcome.Error(it) }
            value = value.copy(timezone = timezone)
            return Outcome.Success(timezone)
        }

        override suspend fun saveName(name: String): Outcome<Profile> {
            writes++
            received = name
            value = Profile(name)
            return failure?.let { Outcome.Error(it) }
                ?: Outcome.Success(value)
        }

        override suspend fun changePassword(
            current: String,
            next: String,
        ): Outcome<Unit> {
            writes++
            received = current + "|" + next
            gate?.await()
            return failure?.let { Outcome.Error(it) }
                ?: Outcome.Success(Unit)
        }

        override suspend fun keys(): Outcome<List<APIKey>> {
            keyReads++
            val snapshot = keyValues
            keysReadGate?.await()
            return Outcome.Success(snapshot)
        }

        override suspend fun createKey(name: String): Outcome<CreatedAPIKey> {
            writes++
            gate?.await()
            failure?.let { return Outcome.Error(it) }
            val key = APIKey(2, name, "lt_aaaa", Instant.EPOCH)
            keyValues = keyValues + key
            return Outcome.Success(CreatedAPIKey(key, token))
        }

        override suspend fun revokeKey(id: Long) = Outcome.Success(Unit)
    }

    private fun vm(
        repo: Repo,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = ProfileViewModel(
        repo,
        RevokeAPIKey(repo),
        saved,
        SaveProfileCurrency(repo),
        SaveProfileTimeZone(repo),
    )

    @Test fun currencySavePreservesProfileAndFailureKeepsPreference() =
        runTest {
            val repo = Repo()
            val vm = vm(repo)
            runCurrent()
            vm.onAction(ProfileAction.SaveCurrency("INR"))
            runCurrent()
            assertEquals(
                "INR",
                vm.uiState.value.profile
                    ?.currency,
            )
            assertEquals(
                repo.value.name,
                vm.uiState.value.profile
                    ?.name,
            )
            val writes = repo.writes
            vm.onAction(ProfileAction.SaveCurrency("ZZZ"))
            runCurrent()
            assertEquals(writes, repo.writes)
            assertEquals(
                "INR",
                vm.uiState.value.profile
                    ?.currency,
            )
            repo.failure = Failure.InvalidInput
            vm.onAction(ProfileAction.SaveCurrency("USD"))
            runCurrent()
            assertEquals(
                "INR",
                vm.uiState.value.profile
                    ?.currency,
            )
        }

    @Test fun timeZoneSaveUpdatesProfileAndFailureKeepsPreviousPreference() =
        runTest {
            val repo = Repo()
            val vm = vm(repo)
            runCurrent()
            vm.onAction(ProfileAction.SaveTimeZone("America/New_York"))
            runCurrent()
            assertEquals(
                "America/New_York",
                vm.uiState.value.profile
                    ?.timezone,
            )
            repo.failure = Failure.InvalidInput
            vm.onAction(ProfileAction.SaveTimeZone("Europe/London"))
            runCurrent()
            assertEquals(
                "America/New_York",
                vm.uiState.value.profile
                    ?.timezone,
            )
            assertNotNull(vm.uiState.value.timeZoneError)
            assertNull(vm.uiState.value.currencyError)
        }

    @Test fun uncertainCurrencyRequiresAFreshProfileEvenWhileKeysAreStillLoading() =
        runTest {
            val keysGate = CompletableDeferred<Unit>()
            val repo = Repo().apply { keysReadGate = keysGate }
            val vm = vm(repo)
            runCurrent()
            repo.failure = Failure.Timeout
            repo.loadFailure = Failure.Connection
            vm.onAction(ProfileAction.SaveCurrency("INR"))
            runCurrent()

            assertEquals(ProfileMutation.Currency, vm.uiState.value.review)
            assertFalse(vm.uiState.value.reviewed)
            assertTrue(vm.uiState.value.keysLoading)
            assertNotNull(vm.uiState.value.currencyError)
            assertNull(vm.uiState.value.timeZoneError)
            vm.onAction(ProfileAction.AcknowledgeReview)
            assertTrue(vm.uiState.value.uncertain)

            repo.loadFailure = null
            vm.onAction(ProfileAction.RefreshReview)
            runCurrent()
            assertTrue(vm.uiState.value.reviewed)
            assertEquals(1, repo.keyReads)
            vm.onAction(ProfileAction.AcknowledgeReview)
            assertFalse(vm.uiState.value.uncertain)
            keysGate.complete(Unit)
            runCurrent()
        }

    @Test fun pendingCurrencyRestoresUsingTheExistingSavedStateValue() =
        runTest {
            val keysGate = CompletableDeferred<Unit>()
            val repo = Repo().apply { keysReadGate = keysGate }
            val saved = SavedStateHandle(mapOf("pending" to "Currency"))
            val vm = vm(repo, saved)
            runCurrent()
            assertEquals(ProfileMutation.Currency, vm.uiState.value.review)
            assertTrue(vm.uiState.value.reviewed)
            assertTrue(vm.uiState.value.keysLoading)
            vm.onAction(ProfileAction.AcknowledgeReview)
            assertNull(saved.get<String>("pending"))
            keysGate.complete(Unit)
            runCurrent()
        }

    @Test fun invalidTimeZoneNeverSendsAWrite() =
        runTest {
            val repo = Repo()
            val vm = vm(repo)
            runCurrent()
            vm.onAction(ProfileAction.SaveTimeZone("Not/AZone"))
            runCurrent()
            assertEquals(0, repo.writes)
        }

    @Test fun failedProfileFetchIsNeverMissingProfileAndOtherSectionsStillLoad() =
        runTest {
            val repo = Repo().apply { loadFailure = Failure.Connection }
            val vm = vm(repo)
            runCurrent()
            assertNull(vm.uiState.value.profile)
            assertEquals(Failure.Connection, vm.uiState.value.profileError)
            vm.onAction(ProfileAction.RefreshKeys)
            runCurrent()
            assertEquals(1, vm.uiState.value.keys.size)
        }

    @Test fun repeatedIdenticalSuccessMessagesAreDeliveredAsSeparateEvents() =
        runTest {
            val vm = vm(Repo())
            runCurrent()
            vm.onAction(ProfileAction.SaveCurrency("INR"))
            runCurrent()
            vm.onAction(ProfileAction.SaveTimeZone("Europe/London"))
            runCurrent()

            val expected = ProfileEvent(uiText(R.string.pulse_profile_saved))
            assertEquals(expected, vm.events.first())
            assertEquals(expected, vm.events.first())
        }

    @Test fun keyCreationThatNeedsReviewBlocksMutationsUntilAcknowledged() =
        runTest {
            val repo = Repo()
            val saved = SavedStateHandle()
            val vm = vm(repo, saved)
            runCurrent()
            val reads = repo.keyReads
            vm.onAction(ProfileAction.KeyCreationFinished(needsReview = true))
            runCurrent()
            assertEquals(ProfileMutation.Key, vm.uiState.value.review)
            assertTrue(saved.get<Boolean>("tokenNeedsReview") == true)
            assertEquals(reads + 1, repo.keyReads)
            assertFalse(vm.uiState.value.canMutate)
            vm.onAction(ProfileAction.AcknowledgeReview)
            assertFalse(vm.uiState.value.uncertain)
            assertNull(saved.get<Boolean>("tokenNeedsReview"))
        }

    @Test fun processRecreationRequiresReviewForALostToken() =
        runTest {
            val saved = SavedStateHandle(mapOf("tokenNeedsReview" to true))
            val vm = vm(Repo(), saved)
            runCurrent()
            assertTrue(vm.uiState.value.uncertain)
            assertTrue(vm.uiState.value.reviewed)
        }

    @Test fun olderKeyReadCannotHideANewlyCreatedKey() =
        runTest {
            val repo = Repo().apply { keysReadGate = CompletableDeferred() }
            val vm = vm(repo)
            runCurrent()
            repo.keyValues = repo.keyValues + APIKey(2, "New", "lt_aaaa", Instant.EPOCH)
            vm.onAction(ProfileAction.KeyCreationFinished(needsReview = false))
            runCurrent()
            repo.keysReadGate!!.complete(Unit)
            runCurrent()
            assertEquals(
                listOf("Fixture", "New"),
                vm.uiState.value.keys
                    .map { it.name },
            )
            assertFalse(vm.uiState.value.keysLoading)
            assertFalse(vm.uiState.value.uncertain)
        }

    @Test fun savedNameRefreshesTheProfileAndAnnouncesIt() =
        runTest {
            val repo = Repo()
            val vm = vm(repo)
            runCurrent()
            repo.value = Profile("Updated")
            vm.onAction(ProfileAction.NameEditFinished(needsReview = false))
            runCurrent()
            assertEquals(
                "Updated",
                vm.uiState.value.profile
                    ?.name,
            )
            assertFalse(vm.uiState.value.uncertain)
            assertEquals(ProfileEvent(uiText(R.string.pulse_profile_saved)), vm.events.first())
        }

    @Test fun uncertainNameBlocksMutationsUntilTheRefreshedProfileIsReviewed() =
        runTest {
            val repo = Repo()
            val saved = SavedStateHandle()
            val vm = vm(repo, saved)
            runCurrent()
            vm.onAction(ProfileAction.NameEditFinished(needsReview = true))
            assertEquals(ProfileMutation.Name, vm.uiState.value.review)
            assertEquals("Name", saved.get<String>("pending"))
            assertFalse(vm.uiState.value.canMutate)
            runCurrent()
            assertTrue(vm.uiState.value.reviewed)
            vm.onAction(ProfileAction.AcknowledgeReview)
            assertFalse(vm.uiState.value.uncertain)
            assertNull(saved.get<String>("pending"))
        }

    @Test fun changedPasswordIsAnnouncedAndUncertainPasswordNeedsAcknowledging() =
        runTest {
            val saved = SavedStateHandle()
            val vm = vm(Repo(), saved)
            runCurrent()
            vm.onAction(ProfileAction.PasswordChangeFinished(needsReview = false))
            runCurrent()
            assertEquals(ProfileEvent(uiText(R.string.pulse_profile_password_changed)), vm.events.first())
            assertFalse(vm.uiState.value.uncertain)

            vm.onAction(ProfileAction.PasswordChangeFinished(needsReview = true))
            assertTrue(vm.uiState.value.passwordUncertain)
            assertTrue(vm.uiState.value.reviewed)
            assertEquals("Password", saved.get<String>("pending"))
            vm.onAction(ProfileAction.AcknowledgeReview)
            assertFalse(vm.uiState.value.uncertain)
        }
}
