package dev.abhishekan.pulse.feature.profile.apikey

import androidx.lifecycle.SavedStateHandle
import dev.abhishekan.pulse.core.domain.model.APIKey
import dev.abhishekan.pulse.core.domain.model.CreatedAPIKey
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.model.Outcome
import dev.abhishekan.pulse.core.domain.model.Profile
import dev.abhishekan.pulse.core.domain.repository.ProfileRepository
import dev.abhishekan.pulse.core.domain.usecase.CreateAPIKey
import dev.abhishekan.pulse.core.ui.uiText
import dev.abhishekan.pulse.feature.profile.R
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
class CreateAPIKeyViewModelTest {
    @Before fun before() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After fun after() {
        Dispatchers.resetMain()
    }

    private class Repo : ProfileRepository {
        var writes = 0
        var received = ""
        var gate: CompletableDeferred<Unit>? = null
        var failure: Failure? = null
        val token = "lt_" + "a".repeat(64)

        override suspend fun createKey(name: String): Outcome<CreatedAPIKey> {
            writes++
            received = name
            gate?.await()
            failure?.let { return Outcome.Error(it) }
            return Outcome.Success(CreatedAPIKey(APIKey(2, name, "lt_aaaa", Instant.EPOCH), token))
        }

        override suspend fun profile(): Outcome<Profile> = error("unused")

        override suspend fun saveCurrency(currency: String): Outcome<String> = error("unused")

        override suspend fun saveTimeZone(timezone: String): Outcome<String> = error("unused")

        override suspend fun saveName(name: String): Outcome<Profile> = error("unused")

        override suspend fun changePassword(
            current: String,
            next: String,
        ): Outcome<Unit> = error("unused")

        override suspend fun keys(): Outcome<List<APIKey>> = error("unused")

        override suspend fun revokeKey(id: Long): Outcome<Unit> = error("unused")
    }

    private fun vm(
        repo: Repo,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = CreateAPIKeyViewModel(CreateAPIKey(repo), saved)

    private fun CreateAPIKeyViewModel.create(name: String) {
        onAction(CreateAPIKeyAction.ChangeName(name))
        onAction(CreateAPIKeyAction.Create)
    }

    private fun finished(result: CreateAPIKeyResult) = CreateAPIKeyEvent.Finished(result)

    @Test fun oneTimeTokenSurvivesStateReadsAndClosingReportsCreated() =
        runTest {
            val repo = Repo()
            val saved = SavedStateHandle()
            val vm = vm(repo, saved)
            vm.create(" Personal ")
            runCurrent()
            assertEquals("Personal", repo.received)
            assertEquals(
                repo.token,
                vm.uiState.value.token
                    ?.token,
            )
            assertFalse(
                vm.uiState.value
                    .toString()
                    .contains(repo.token),
            )
            assertFalse(saved.keys().any { saved.get<Any?>(it).toString().contains(repo.token) })
            vm.onAction(CreateAPIKeyAction.CloseToken)
            assertNull(vm.uiState.value.token)
            assertEquals(finished(CreateAPIKeyResult.Created), vm.events.first())
            assertNull(saved.get<Boolean>("tokenNeedsReview"))
        }

    @Test fun blankNameShowsAnErrorWithoutWriting() =
        runTest {
            val repo = Repo()
            val vm = vm(repo)
            vm.create("   ")
            runCurrent()
            assertEquals(0, repo.writes)
            assertEquals(uiText(R.string.pulse_profile_name_validation), vm.uiState.value.error)
        }

    @Test fun duplicateSubmissionsAreBlocked() =
        runTest {
            val repo = Repo().apply { gate = CompletableDeferred() }
            val vm = vm(repo)
            vm.create("Personal")
            vm.onAction(CreateAPIKeyAction.Create)
            runCurrent()
            assertEquals(1, repo.writes)
            assertTrue(vm.uiState.value.busy)
            repo.gate!!.complete(Unit)
            runCurrent()
            assertFalse(vm.uiState.value.busy)
        }

    @Test fun closedFlowCannotReceiveATokenFromLateCreationResponse() =
        runTest {
            val repo = Repo().apply { gate = CompletableDeferred() }
            val vm = vm(repo)
            vm.create("Late")
            runCurrent()
            vm.onAction(CreateAPIKeyAction.ClearSecrets)
            repo.gate!!.complete(Unit)
            runCurrent()
            assertNull(vm.uiState.value.token)
            assertEquals(finished(CreateAPIKeyResult.NeedsReview), vm.events.first())
        }

    @Test fun leavingAnOpenTokenRequiresReview() =
        runTest {
            val saved = SavedStateHandle()
            val vm = vm(Repo(), saved)
            vm.create("Personal")
            runCurrent()
            vm.onAction(CreateAPIKeyAction.ClearSecrets)
            assertNull(vm.uiState.value.token)
            assertEquals(finished(CreateAPIKeyResult.NeedsReview), vm.events.first())
            assertTrue(saved.get<Boolean>("tokenNeedsReview") == true)
        }

    @Test fun lostCreationResponseRequiresReviewInsteadOfARetry() =
        runTest {
            val repo = Repo().apply { failure = Failure.Timeout }
            val vm = vm(repo)
            vm.create("Lost")
            runCurrent()
            assertEquals(finished(CreateAPIKeyResult.NeedsReview), vm.events.first())
            assertNull(vm.uiState.value.error)
            assertEquals(1, repo.writes)
        }

    @Test fun definiteFailureStaysOnTheFormWithAnError() =
        runTest {
            val repo = Repo().apply { failure = Failure.InvalidInput }
            val vm = vm(repo)
            vm.create("Rejected")
            runCurrent()
            assertNotNull(vm.uiState.value.error)
            assertFalse(vm.uiState.value.busy)
            assertEquals("Rejected", vm.uiState.value.keyName)
        }

    @Test fun processRecreationRestoresTheDraftButNeverTheToken() =
        runTest {
            val draft = vm(Repo(), SavedStateHandle(mapOf("keyName" to "Draft")))
            assertEquals("Draft", draft.uiState.value.keyName)

            val lost = vm(Repo(), SavedStateHandle(mapOf("tokenNeedsReview" to true)))
            assertNull(lost.uiState.value.token)
            assertEquals(finished(CreateAPIKeyResult.NeedsReview), lost.events.first())

            val pending = vm(Repo(), SavedStateHandle(mapOf("pending" to true)))
            assertEquals(finished(CreateAPIKeyResult.NeedsReview), pending.events.first())
        }

    @Test fun copyFailureCannotBeReportedAsSuccess() =
        runTest {
            val vm = vm(Repo())
            vm.create("Personal")
            runCurrent()
            vm.onAction(CreateAPIKeyAction.TokenCopied(false))
            assertEquals(uiText(R.string.pulse_profile_copy_failed), vm.uiState.value.tokenCopyMessage)
            vm.onAction(CreateAPIKeyAction.TokenCopied(true))
            assertEquals(uiText(R.string.pulse_profile_copied), vm.uiState.value.tokenCopyMessage)
        }
}
