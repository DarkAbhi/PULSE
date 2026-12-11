package dev.abhishekan.pulse.feature.profile.password

import androidx.lifecycle.SavedStateHandle
import dev.abhishekan.pulse.core.domain.model.Failure
import dev.abhishekan.pulse.core.domain.usecase.ChangePassword
import dev.abhishekan.pulse.core.ui.uiText
import dev.abhishekan.pulse.feature.profile.AccountRepo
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChangePasswordViewModelTest {
    @Before fun before() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After fun after() {
        Dispatchers.resetMain()
    }

    private fun vm(
        repo: AccountRepo,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = ChangePasswordViewModel(ChangePassword(repo), saved)

    private fun ChangePasswordViewModel.enter(
        current: String,
        next: String = "",
        confirmation: String = "",
    ) {
        onAction(ChangePasswordAction.ChangeField(PasswordField.Current, current))
        onAction(ChangePasswordAction.ChangeField(PasswordField.Next, next))
        onAction(ChangePasswordAction.ChangeField(PasswordField.Confirmation, confirmation))
    }

    @Test fun invalidInputNeverSendsAWrite() =
        runTest {
            val repo = AccountRepo()
            val vm = vm(repo)
            vm.enter("current", "new password", "different")
            vm.onAction(ChangePasswordAction.Save)
            runCurrent()
            assertEquals(0, repo.writes)
            assertEquals(uiText(R.string.pulse_profile_password_validation), vm.uiState.value.error)
        }

    @Test fun incorrectPasswordPreservesInputButSuccessClearsIt() =
        runTest {
            val repo = AccountRepo().apply { failure = Failure.InvalidCredentials }
            val vm = vm(repo)
            vm.enter(" old ", " new password ", " new password ")
            vm.onAction(ChangePasswordAction.Save)
            runCurrent()
            assertEquals(" old | new password ", repo.received)
            assertEquals(uiText(R.string.pulse_profile_wrong_password), vm.uiState.value.error)
            assertEquals(" old ", vm.uiState.value.passwords.current)
            assertFalse(vm.uiState.value.busy)
            repo.failure = null
            vm.onAction(ChangePasswordAction.Save)
            runCurrent()
            assertEquals("", vm.uiState.value.passwords.current)
            assertEquals(ChangePasswordEvent.Finished(ChangePasswordResult.Changed), vm.events.first())
        }

    @Test fun duplicateSubmissionsAreBlockedAndSecretsAreNeverSaved() =
        runTest {
            val repo = AccountRepo().apply { gate = CompletableDeferred() }
            val saved = SavedStateHandle()
            val vm = vm(repo, saved)
            vm.enter("current-secret", "next-secret", "next-secret")
            vm.onAction(ChangePasswordAction.Save)
            vm.onAction(ChangePasswordAction.Save)
            runCurrent()
            assertEquals(1, repo.writes)
            assertFalse(saved.keys().any { saved.get<Any?>(it).toString().contains("secret") })
            repo.gate!!.complete(Unit)
            runCurrent()
            assertEquals("", vm.uiState.value.passwords.next)
        }

    @Test fun uncertainChangeClearsSecretsAndFinishesForReview() =
        runTest {
            val repo = AccountRepo().apply { failure = Failure.Connection }
            val vm = vm(repo)
            vm.enter("current", "new password", "new password")
            vm.onAction(ChangePasswordAction.Save)
            runCurrent()
            assertEquals("", vm.uiState.value.passwords.current)
            assertEquals(ChangePasswordEvent.Finished(ChangePasswordResult.NeedsReview), vm.events.first())
        }

    @Test fun clearingSecretsEmptiesEveryField() =
        runTest {
            val vm = vm(AccountRepo())
            vm.enter("a", "b", "c")
            vm.onAction(ChangePasswordAction.ClearSecrets)
            assertFalse(vm.uiState.value.dirty)
        }

    @Test fun processDeathDuringAChangeFinishesForReview() =
        runTest {
            val vm = vm(AccountRepo(), SavedStateHandle(mapOf("pending" to true)))
            runCurrent()
            assertNotNull(vm.events.first())
        }
}
