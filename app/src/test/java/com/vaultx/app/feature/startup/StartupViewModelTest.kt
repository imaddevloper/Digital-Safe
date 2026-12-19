package com.vaultx.app.feature.startup

import com.vaultx.app.data.local.SetupStatus

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class StartupViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: VaultSetupRepository, timeout: Long = 1_000, minPresentation: Long = 0) =
        StartupViewModel(repo, io = dispatcher, timeoutMillis = timeout, minPresentationMillis = minPresentation)

    @Test fun noVault_routesToWelcome() = runTest(dispatcher) {
        val vm = vm(object : VaultSetupRepository { override fun readStatus() = SetupStatus.NONE })
        assertEquals(StartupState.Loading, vm.state.value)
        advanceUntilIdle()
        assertEquals(StartupState.NoVault, vm.state.value)
    }

    @Test fun existingVault_routesToLock() = runTest(dispatcher) {
        val vm = vm(object : VaultSetupRepository { override fun readStatus() = SetupStatus.EXISTS })
        advanceUntilIdle()
        assertEquals(StartupState.VaultExists, vm.state.value)
    }

    @Test fun ioFailure_endsInErrorNotLoading() = runTest(dispatcher) {
        val vm = vm(object : VaultSetupRepository { override fun readStatus(): SetupStatus = throw IOException("x") })
        advanceUntilIdle()
        assertEquals(StartupState.Error(StartupErrorKind.STORAGE), vm.state.value)
    }

    @Test fun retryAfterError_canSucceed() = runTest(dispatcher) {
        var fail = true
        val vm = vm(object : VaultSetupRepository {
            override fun readStatus(): SetupStatus = if (fail) throw IOException() else SetupStatus.NONE
        })
        advanceUntilIdle()
        fail = false
        vm.load(); advanceUntilIdle()
        assertEquals(StartupState.NoVault, vm.state.value)
    }

    @Test fun presentation_staysIncompleteUntilMinimumElapsed_thenCompletes() = runTest(dispatcher) {
        val vm = vm(object : VaultSetupRepository { override fun readStatus() = SetupStatus.NONE }, minPresentation = 4_500)
        advanceTimeBy(4_000)
        assertEquals(false, vm.presentationComplete.value)
        advanceTimeBy(600)
        assertEquals(true, vm.presentationComplete.value)
    }
}
