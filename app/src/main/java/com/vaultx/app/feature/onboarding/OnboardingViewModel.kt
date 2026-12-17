package com.vaultx.app.feature.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vaultx.app.data.repository.CreateFailure
import com.vaultx.app.data.repository.CreateResult
import com.vaultx.app.data.repository.CreateStage
import com.vaultx.app.data.repository.VaultService
import com.vaultx.app.domain.model.Profile
import com.vaultx.app.domain.usecase.PasswordIssue
import com.vaultx.app.domain.usecase.PasswordPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class OnboardingStep { WELCOME, PROFILE, PASSWORD, CONFIRM }
enum class CreateError { TIMEOUT, STORAGE, EXISTS, OTHER }

sealed interface CreateUiState {
    data object Idle : CreateUiState
    data class InProgress(val stage: CreateStage) : CreateUiState
    data class Failed(val error: CreateError) : CreateUiState
}

/**
 * Passwords live only in this ViewModel's memory (never saved state, never a route argument)
 * and are cleared when creation succeeds. Creation is single-flight and always reaches a terminal state.
 */
class OnboardingViewModel(private val service: VaultService) : ViewModel() {
    var step by mutableStateOf(OnboardingStep.WELCOME)
    var firstName by mutableStateOf("")
    var surname by mutableStateOf("")
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")
    var showProfileErrors by mutableStateOf(false)
    var showPasswordErrors by mutableStateOf(false)
    var showMismatch by mutableStateOf(false)

    private val _create = MutableStateFlow<CreateUiState>(CreateUiState.Idle)
    val create: StateFlow<CreateUiState> = _create

    val isCreating get() = _create.value is CreateUiState.InProgress
    val firstNameValid get() = firstName.isNotBlank()
    val surnameValid get() = surname.isNotBlank()
    val passwordIssue: PasswordIssue? get() = PasswordPolicy.validate(password)

    fun start() { step = OnboardingStep.PROFILE }

    fun submitProfile() {
        showProfileErrors = true
        if (firstNameValid && surnameValid) step = OnboardingStep.PASSWORD
    }

    fun submitPassword() {
        showPasswordErrors = true
        if (passwordIssue == null) { confirm = ""; showMismatch = false; step = OnboardingStep.CONFIRM }
    }

    fun back() {
        if (isCreating) return
        _create.value = CreateUiState.Idle
        step = when (step) {
            OnboardingStep.CONFIRM -> OnboardingStep.PASSWORD
            OnboardingStep.PASSWORD -> OnboardingStep.PROFILE
            else -> OnboardingStep.WELCOME
        }
    }

    fun createVault() {
        if (isCreating) return
        if (!PasswordPolicy.matches(password, confirm)) { showMismatch = true; return }
        showMismatch = false
        _create.value = CreateUiState.InProgress(CreateStage.VALIDATING)
        val chars = password.toCharArray()
        viewModelScope.launch {
            val result = service.createVault(Profile(firstName.trim(), surname.trim()), chars) { stage ->
                _create.value = CreateUiState.InProgress(stage)
            }
            chars.fill('\u0000')
            when (result) {
                CreateResult.Success -> { password = ""; confirm = ""; _create.value = CreateUiState.Idle }
                CreateResult.Timeout -> _create.value = CreateUiState.Failed(CreateError.TIMEOUT)
                CreateResult.AlreadyExists -> _create.value = CreateUiState.Failed(CreateError.EXISTS)
                CreateResult.Busy -> Unit
                is CreateResult.Failure ->
                    _create.value = CreateUiState.Failed(if (result.reason == CreateFailure.STORAGE) CreateError.STORAGE else CreateError.OTHER)
            }
        }
    }
}
