package com.vaultx.app.feature.onboarding

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vaultx.app.core.backup.SafBackupStorage
import com.vaultx.app.core.security.BiometricKeyManager
import com.vaultx.app.core.storage.AppPreferencesRepository
import com.vaultx.app.data.repository.CreateFailure
import com.vaultx.app.data.repository.CreateResult
import com.vaultx.app.data.repository.CreateStage
import com.vaultx.app.data.repository.VaultService
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.model.VaultPayload
import com.vaultx.app.domain.usecase.PasswordIssue
import com.vaultx.app.domain.usecase.PasswordPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class RestoreNewStep { PICK_FILE, ENTER_BACKUP_PW, PREVIEW_AND_SET_MASTER }
enum class RestoreNewError { INVALID_FILE, WRONG_PASSWORD, UNSUPPORTED, TIMEOUT, STORAGE, EXISTS, OTHER }

sealed interface RestoreNewUiState {
    data object Idle : RestoreNewUiState
    data object Reading : RestoreNewUiState
    data class Creating(val stage: CreateStage) : RestoreNewUiState
    data class Failed(val error: RestoreNewError) : RestoreNewUiState
}

/**
 * Restores an encrypted `.vxb` backup as a fresh local vault with a new Master Password (spec 26.2, 30.1, 44).
 * Secrets remain only in this ViewModel's memory and are cleared on success/cancel.
 */
class RestoreNewVaultViewModel(
    private val service: VaultService,
    private val preferences: AppPreferencesRepository,
    private val biometricKeyManager: BiometricKeyManager,
    private val allowReplaceExisting: Boolean,
) : ViewModel() {

    var step by mutableStateOf(RestoreNewStep.PICK_FILE)
    var backupPassword by mutableStateOf("")
    var firstName by mutableStateOf("")
    var surname by mutableStateOf("")
    var masterPassword by mutableStateOf("")
    var confirmMaster by mutableStateOf("")
    var replaceConfirmed by mutableStateOf(!allowReplaceExisting)
    var showMasterIssue by mutableStateOf<PasswordIssue?>(null)
    var showMismatch by mutableStateOf(false)
    var showProfileError by mutableStateOf(false)

    private val _ui = MutableStateFlow<RestoreNewUiState>(RestoreNewUiState.Idle)
    val ui: StateFlow<RestoreNewUiState> = _ui

    var decodedPayload by mutableStateOf<VaultPayload?>(null)
        private set

    private var fileBytes: ByteArray? = null

    fun onFilePicked(resolver: ContentResolver, uri: Uri?) {
        if (uri == null) return
        _ui.value = RestoreNewUiState.Reading
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { runCatching { SafBackupStorage.readBounded(resolver, uri) }.getOrNull() }
            if (bytes == null) {
                _ui.value = RestoreNewUiState.Failed(RestoreNewError.INVALID_FILE)
                return@launch
            }
            fileBytes = bytes
            backupPassword = ""
            step = RestoreNewStep.ENTER_BACKUP_PW
            _ui.value = RestoreNewUiState.Idle
        }
    }

    fun decryptBackup() {
        val bytes = fileBytes ?: return
        if (_ui.value is RestoreNewUiState.Reading || _ui.value is RestoreNewUiState.Creating) return
        if (backupPassword.isEmpty()) {
            _ui.value = RestoreNewUiState.Failed(RestoreNewError.WRONG_PASSWORD)
            return
        }
        _ui.value = RestoreNewUiState.Reading
        val pw = backupPassword.toCharArray()
        viewModelScope.launch {
            val res = service.readBackup(bytes, pw)
            pw.fill('\u0000')
            when (res) {
                is VaultService.BackupReadResult.Success -> {
                    decodedPayload = res.payload
                    firstName = res.payload.profile?.firstName.orEmpty()
                    surname = res.payload.profile?.surname.orEmpty()
                    backupPassword = ""
                    step = RestoreNewStep.PREVIEW_AND_SET_MASTER
                    _ui.value = RestoreNewUiState.Idle
                }
                VaultService.BackupReadResult.WrongPasswordOrDamaged ->
                    _ui.value = RestoreNewUiState.Failed(RestoreNewError.WRONG_PASSWORD)
                VaultService.BackupReadResult.Invalid ->
                    _ui.value = RestoreNewUiState.Failed(RestoreNewError.INVALID_FILE)
                VaultService.BackupReadResult.Unsupported ->
                    _ui.value = RestoreNewUiState.Failed(RestoreNewError.UNSUPPORTED)
            }
        }
    }

    fun completeRestore() {
        val payload = decodedPayload ?: return
        if (_ui.value is RestoreNewUiState.Creating) return
        if (firstName.isBlank() || surname.isBlank()) {
            showProfileError = true
            return
        }
        showProfileError = false
        showMasterIssue = PasswordPolicy.validate(masterPassword)
        if (showMasterIssue != null) return
        showMismatch = !PasswordPolicy.matches(masterPassword, confirmMaster)
        if (showMismatch) return
        if (allowReplaceExisting && !replaceConfirmed) return

        _ui.value = RestoreNewUiState.Creating(CreateStage.VALIDATING)
        val chars = masterPassword.toCharArray()
        viewModelScope.launch {
            val result = service.restoreAsNewVault(
                restoredPayload = payload,
                profileOverride = Profile(firstName.trim(), surname.trim(), payload.profile?.avatarKey ?: "initials"),
                newMasterPassword = chars,
                allowReplaceExisting = allowReplaceExisting,
            ) { stage ->
                _ui.value = RestoreNewUiState.Creating(stage)
            }
            chars.fill('\u0000')
            when (result) {
                CreateResult.Success -> {
                    if (allowReplaceExisting) {
                        biometricKeyManager.clearEnrollment()
                        preferences.setBiometricEnabled(false)
                    }
                    clearSecrets()
                    _ui.value = RestoreNewUiState.Idle
                }
                CreateResult.Timeout -> _ui.value = RestoreNewUiState.Failed(RestoreNewError.TIMEOUT)
                CreateResult.AlreadyExists -> _ui.value = RestoreNewUiState.Failed(RestoreNewError.EXISTS)
                CreateResult.Busy -> Unit
                is CreateResult.Failure -> _ui.value = RestoreNewUiState.Failed(
                    if (result.reason == CreateFailure.STORAGE) RestoreNewError.STORAGE else RestoreNewError.OTHER,
                )
            }
        }
    }

    fun clearSecrets() {
        fileBytes = null
        decodedPayload = null
        backupPassword = ""
        masterPassword = ""
        confirmMaster = ""
        step = RestoreNewStep.PICK_FILE
        _ui.value = RestoreNewUiState.Idle
    }
}
