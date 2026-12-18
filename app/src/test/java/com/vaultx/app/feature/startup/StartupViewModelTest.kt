package com.vaultx.app.feature.startup

import com.vaultx.app.data.local.SetupStatus

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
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

    private fun vm(repo: VaultSetupRepository, timeout: Long = 1_000) =
        StartupViewModel(repo, io = dispatcher, timeoutMillis = timeout)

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
    @Test fun brandedSplashUsesOnlyTheRemainingMinimumDuration() = runTest(dispatcher) {
        var now = 1_000L
        val vm = StartupViewModel(
            repository = object : VaultSetupRepository { override fun readStatus() = SetupStatus.NONE },
            io = dispatcher,
            elapsedRealtime = { now },
        )
        advanceUntilIdle()
        assertEquals(5_000L, vm.remainingBrandedSplashMillis())
        now += 1_750L
        assertEquals(3_250L, vm.remainingBrandedSplashMillis())
        now += 4_000L
        assertEquals(0L, vm.remainingBrandedSplashMillis())
        assertEquals(false, vm.hasCompletedBrandedSplash())
        vm.markBrandedSplashCompleted()
        assertEquals(true, vm.hasCompletedBrandedSplash())
    }

}
