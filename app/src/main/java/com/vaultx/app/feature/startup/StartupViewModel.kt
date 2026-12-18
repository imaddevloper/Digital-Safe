package com.vaultx.app.feature.startup

import com.vaultx.app.data.local.SetupStatus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException

class StartupViewModel(
    private val repository: VaultSetupRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val timeoutMillis: Long = 3_000,
    private val elapsedRealtime: () -> Long = { System.nanoTime() / 1_000_000L },
) : ViewModel() {

    private val startupStartedAtMillis = elapsedRealtime()
    @Volatile private var brandedSplashCompleted = false

    /** Remaining part of the requested branded startup presentation, including system splash time. */
    fun remainingBrandedSplashMillis(minimumDurationMillis: Long = 5_000L): Long =
        (minimumDurationMillis - (elapsedRealtime() - startupStartedAtMillis)).coerceAtLeast(0L)

    /** Retained by the activity ViewModel so configuration recreation does not replay the splash. */
    fun hasCompletedBrandedSplash(): Boolean = brandedSplashCompleted

    fun markBrandedSplashCompleted() {
        brandedSplashCompleted = true
    }

    private val _state = MutableStateFlow<StartupState>(StartupState.Loading)
    val state: StateFlow<StartupState> = _state

    private var job: Job? = null

    init { load() }

    /** Called once a vault has been created in this process so a later lock shows Unlock, not Welcome. */
    fun markVaultCreated() {
        if (_state.value == StartupState.NoVault) _state.value = StartupState.VaultExists
    }

    /** Single-flight: repeated calls while a load is running are ignored. */
    fun load() {
        if (job?.isActive == true) return
        _state.value = StartupState.Loading
        job = viewModelScope.launch {
            _state.value = try {
                val status = withTimeout(timeoutMillis) { withContext(io) { repository.readStatus() } }
                when (status) {
                    SetupStatus.NONE, SetupStatus.INCOMPLETE -> StartupState.NoVault
                    SetupStatus.EXISTS -> StartupState.VaultExists
                }
            } catch (e: TimeoutCancellationException) {
                StartupState.Error(StartupErrorKind.TIMEOUT)
            } catch (e: IOException) {
                StartupState.Error(StartupErrorKind.STORAGE)
            } catch (e: SecurityException) {
                StartupState.Error(StartupErrorKind.STORAGE)
            }
        }
    }
}
