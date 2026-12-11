package dev.abhishekan.pulse.feature.profile.name

import androidx.lifecycle.SavedStateHandle
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileName
import dev.abhishekan.pulse.feature.profile.AccountRepo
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

@OptIn(ExperimentalCoroutinesApi::class)
class EditNameViewModelTest {
    @Before fun before() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After fun after() {
        Dispatchers.resetMain()
    }

    private fun vm(
        repo: AccountRepo,
        saved: SavedStateHandle = SavedStateHandle(mapOf(EditNameViewModel.INITIAL_NAME to "Asha")),
    ) = EditNameViewModel(SaveProfileName(repo), saved)

    @Test fun startsFromTheCurrentNameAndRestoresTheDraft() =
        runTest {
            val saved = SavedStateHandle(mapOf(EditNameViewModel.INITIAL_NAME to "Asha"))
            val first = vm(AccountRepo(), saved)
            assertEquals("Asha", first.uiState.value.name)
            assertFalse(first.uiState.value.dirty)
            first.onAction(EditNameAction.ChangeName(" 😀 Draft "))
            assertTrue(first.uiState.value.dirty)
            val recreated = vm(AccountRepo(), saved)
            assertEquals(" 😀 Draft ", recreated.uiState.value.name)
            assertEquals("Asha", recreated.uiState.value.initialName)
        }

    @Test fun validationAndSavePreserveUnicodeAndTrimOnlyEdges() =
        runTest {
            val repo = AccountRepo()
            val vm = vm(repo)
            vm.onAction(EditNameAction.ChangeName(" "))
            vm.onAction(EditNameAction.Save)
            runCurrent()
            assertEquals(0, repo.writes)
            assertNotNull(vm.uiState.value.error)
            vm.onAction(EditNameAction.ChangeName(" 😀 Asha "))
            assertNull(vm.uiState.value.error)
            vm.onAction(EditNameAction.Save)
            runCurrent()
            assertEquals("😀 Asha", repo.received)
            assertEquals(EditNameEvent.Finished(EditNameResult.Saved), vm.events.first())
        }

    @Test fun duplicateSubmissionsAreBlockedWhileSaving() =
        runTest {
            val repo = AccountRepo().apply { gate = CompletableDeferred() }
            val vm = vm(repo)
            vm.onAction(EditNameAction.ChangeName("New"))
            vm.onAction(EditNameAction.Save)
            vm.onAction(EditNameAction.Save)
            vm.onAction(EditNameAction.ChangeName("Ignored"))
            runCurrent()
            assertEquals(1, repo.writes)
            assertEquals("New", vm.uiState.value.name)
            repo.gate!!.complete(Unit)
            runCurrent()
        }

    @Test fun rejectedSaveKeepsTheDraftAndShowsAnError() =
        runTest {
            val repo = AccountRepo().apply { failure = Failure.InvalidInput }
            val vm = vm(repo)
            vm.onAction(EditNameAction.ChangeName("New"))
            vm.onAction(EditNameAction.Save)
            runCurrent()
            assertFalse(vm.uiState.value.busy)
            assertEquals("New", vm.uiState.value.name)
            assertNotNull(vm.uiState.value.error)
        }

    @Test fun uncertainSaveFinishesForReview() =
        runTest {
            val repo = AccountRepo().apply { failure = Failure.Timeout }
            val vm = vm(repo)
            vm.onAction(EditNameAction.ChangeName("New"))
            vm.onAction(EditNameAction.Save)
            runCurrent()
            assertEquals(EditNameEvent.Finished(EditNameResult.NeedsReview), vm.events.first())
        }

    @Test fun processDeathDuringASaveFinishesForReview() =
        runTest {
            val saved = SavedStateHandle(mapOf(EditNameViewModel.INITIAL_NAME to "Asha", "pending" to true))
            val vm = vm(AccountRepo(), saved)
            runCurrent()
            assertEquals(EditNameEvent.Finished(EditNameResult.NeedsReview), vm.events.first())
        }
}
