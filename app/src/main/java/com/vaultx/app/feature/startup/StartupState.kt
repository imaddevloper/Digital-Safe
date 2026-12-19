package com.vaultx.app.feature.startup

enum class StartupErrorKind { STORAGE, TIMEOUT }

/** Every state is terminal or transitions to a terminal state: no endless Loading. */
sealed interface StartupState {
    data object Loading : StartupState
    data object NoVault : StartupState
    data object VaultExists : StartupState
    data class Error(val kind: StartupErrorKind) : StartupState
}
