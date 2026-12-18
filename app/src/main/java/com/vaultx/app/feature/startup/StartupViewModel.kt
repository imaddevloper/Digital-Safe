package com.vaultx.app.feature.startup

import com.vaultx.app.data.local.SetupStatus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    /** Minimum time the branded startup stays visible (OS splash + in-app splash), ~5s total. */
    private val minPresentationMillis: Long = DEFAULT_MIN_PRESENTATION_MILLIS,
) : ViewModel() {

    private val _state = MutableStateFlow<StartupState>(StartupState.Loading)
    val state: StateFlow<StartupState> = _state

    private val _presentationComplete = MutableStateFlow(minPresentationMillis <= 0)

    /**
     * Flips to true once [minPresentationMillis] has elapsed since this ViewModel was created. Because a
     * ViewModel survives configuration changes, rotation/theme/language changes never replay the splash;
     * only a fresh process start does. Auth routing is never delayed beyond this fixed bound.
     */
    val presentationComplete: StateFlow<Boolean> = _presentationComplete

    private var job: Job? = null

    init {
        if (minPresentationMillis > 0) {
            viewModelScope.launch {
                delay(minPresentationMillis)
                _presentationComplete.value = true
            }
        }
        load()
    }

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

    companion object {
        const val DEFAULT_MIN_PRESENTATION_MILLIS = 4_500L
    }
}
