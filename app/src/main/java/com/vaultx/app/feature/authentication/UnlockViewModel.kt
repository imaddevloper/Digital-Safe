package com.vaultx.app.feature.authentication

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vaultx.app.core.security.BiometricCryptoResult
import com.vaultx.app.core.security.BiometricEligibility
import com.vaultx.app.core.security.BiometricKeyManager
import com.vaultx.app.core.security.BiometricPromptError
import com.vaultx.app.core.storage.AppPreferencesRepository
import com.vaultx.app.data.repository.UnlockResult
import com.vaultx.app.data.repository.VaultService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.crypto.Cipher

enum class UnlockError {
    EMPTY,
    WRONG_PASSWORD,
    CORRUPT,
    UNSUPPORTED,
    STORAGE,
    BIOMETRIC_INVALIDATED,
    BIOMETRIC_UNAVAILABLE,
    BIOMETRIC_LOCKOUT,
    BIOMETRIC_LOCKOUT_PERMANENT,
}

sealed interface UnlockUiState {
    data object Idle : UnlockUiState
    data object Verifying : UnlockUiState
    data class Error(val error: UnlockError) : UnlockUiState
    data class Cooldown(val secondsLeft: Int) : UnlockUiState
}

/**
 * Single-flight unlock with Master Password (primary) and optional BIOMETRIC_STRONG Keystore unlock.
 * After 5 wrong attempts a bounded delay (max 30 s) applies; data is never erased.
 */
class UnlockViewModel(
    private val service: VaultService,
    private val preferences: AppPreferencesRepository? = null,
    private val biometricKeyManager: BiometricKeyManager? = null,
) : ViewModel() {
    var password by mutableStateOf("")
    var hasAutoPromptedBiometric by mutableStateOf(false)
    private val _ui = MutableStateFlow<UnlockUiState>(UnlockUiState.Idle)
    val ui: StateFlow<UnlockUiState> = _ui
    private var failures = 0

    fun unlock() {
        val s = _ui.value
        if (s is UnlockUiState.Verifying || s is UnlockUiState.Cooldown) return
        if (password.isEmpty()) {
            _ui.value = UnlockUiState.Error(UnlockError.EMPTY)
            return
        }
        _ui.value = UnlockUiState.Verifying
        val chars = password.toCharArray()
        viewModelScope.launch {
            val result = service.unlock(chars)
            chars.fill('\u0000')
            handleResult(result, isBiometric = false)
        }
    }

    fun prepareBiometricCipher(eligibility: BiometricEligibility): Cipher? {
        val mgr = biometricKeyManager ?: return null
        if (eligibility != BiometricEligibility.ELIGIBLE) {
            _ui.value = UnlockUiState.Error(UnlockError.BIOMETRIC_UNAVAILABLE)
            return null
        }
        return when (val prep = mgr.prepareDecryptCipher()) {
            is BiometricCryptoResult.Success -> prep.cipher
            BiometricCryptoResult.Invalidated -> {
                viewModelScope.launch { preferences?.setBiometricEnabled(false) }
                _ui.value = UnlockUiState.Error(UnlockError.BIOMETRIC_INVALIDATED)
                null
            }
            BiometricCryptoResult.Unavailable -> {
                _ui.value = UnlockUiState.Error(UnlockError.BIOMETRIC_UNAVAILABLE)
                null
            }
        }
    }

    fun unlockWithBiometric(cipher: Cipher) {
        val mgr = biometricKeyManager ?: return
        if (_ui.value is UnlockUiState.Verifying) return
        _ui.value = UnlockUiState.Verifying
        viewModelScope.launch {
            val result = service.unlockWithBiometric(cipher, mgr)
            handleResult(result, isBiometric = true)
        }
    }

    fun onBiometricError(error: BiometricPromptError) {
        when (error) {
            BiometricPromptError.CANCELED -> {
                if (_ui.value is UnlockUiState.Error) _ui.value = UnlockUiState.Idle
            }
            BiometricPromptError.LOCKOUT -> _ui.value = UnlockUiState.Error(UnlockError.BIOMETRIC_LOCKOUT)
            BiometricPromptError.LOCKOUT_PERMANENT -> _ui.value = UnlockUiState.Error(UnlockError.BIOMETRIC_LOCKOUT_PERMANENT)
            BiometricPromptError.NO_BIOMETRICS -> {
                viewModelScope.launch { preferences?.setBiometricEnabled(false) }
                _ui.value = UnlockUiState.Error(UnlockError.BIOMETRIC_UNAVAILABLE)
            }
            BiometricPromptError.UNAVAILABLE,
            BiometricPromptError.OTHER -> _ui.value = UnlockUiState.Error(UnlockError.BIOMETRIC_UNAVAILABLE)
        }
    }

    private fun handleResult(result: UnlockResult, isBiometric: Boolean) {
        when (result) {
            UnlockResult.SUCCESS -> {
                password = ""
                failures = 0
                hasAutoPromptedBiometric = false
                _ui.value = UnlockUiState.Idle
            }
            UnlockResult.WRONG_PASSWORD -> {
                if (isBiometric) {
                    _ui.value = UnlockUiState.Error(UnlockError.BIOMETRIC_UNAVAILABLE)
                } else {
                    failures++
                    _ui.value = UnlockUiState.Error(UnlockError.WRONG_PASSWORD)
                    if (failures >= 5) cooldown(minOf(30, (failures - 4) * 5))
                }
            }
            UnlockResult.CORRUPT -> _ui.value = UnlockUiState.Error(UnlockError.CORRUPT)
            UnlockResult.UNSUPPORTED -> _ui.value = UnlockUiState.Error(UnlockError.UNSUPPORTED)
            UnlockResult.STORAGE_ERROR -> _ui.value = UnlockUiState.Error(UnlockError.STORAGE)
            UnlockResult.BUSY -> _ui.value = UnlockUiState.Idle
        }
    }

    private fun cooldown(seconds: Int) {
        viewModelScope.launch {
            for (s in seconds downTo 1) {
                _ui.value = UnlockUiState.Cooldown(s)
                delay(1000)
            }
            _ui.value = UnlockUiState.Idle
        }
    }
}
