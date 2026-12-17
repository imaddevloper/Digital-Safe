package com.vaultx.app.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.domain.model.VaultState
import com.vaultx.app.feature.authentication.UnlockScreen
import com.vaultx.app.feature.authentication.UnlockViewModel
import com.vaultx.app.feature.onboarding.OnboardingFlow
import com.vaultx.app.feature.onboarding.OnboardingViewModel
import com.vaultx.app.feature.shell.MainShell
import com.vaultx.app.feature.startup.StartupErrorScreen
import com.vaultx.app.feature.startup.StartupState
import com.vaultx.app.feature.startup.StartupViewModel

/** Top-level router: startup state machine (spec 25.3) + vault session state. Back can never bypass Unlock. */
@Composable
fun VaultXApp(startupVm: StartupViewModel) {
    val app = LocalContext.current.applicationContext as VaultXApplication
    val startup by startupVm.state.collectAsStateWithLifecycle()
    val vault by app.vaultService.state.collectAsStateWithLifecycle()

    LaunchedEffect(vault) {
        if (vault is VaultState.Unlocked) startupVm.markVaultCreated()
    }

    if (vault is VaultState.Unlocked) {
        MainShell(onVaultWiped = startupVm::load)
    } else when (val s = startup) {
        StartupState.Loading -> Unit // system splash still visible
        StartupState.NoVault -> OnboardingFlow(appViewModel { OnboardingViewModel(it.vaultService) })
        StartupState.VaultExists -> UnlockScreen(
            appViewModel { UnlockViewModel(it.vaultService, it.preferences, it.biometricKeyManager) },
        )
        is StartupState.Error -> StartupErrorScreen(s.kind, onRetry = startupVm::load)
    }
}
