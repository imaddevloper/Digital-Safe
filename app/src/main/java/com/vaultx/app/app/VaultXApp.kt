package com.vaultx.app.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.core.design.LocalReducedMotion
import com.vaultx.app.core.design.VaultMotion
import com.vaultx.app.domain.model.VaultState
import com.vaultx.app.feature.authentication.UnlockScreen
import com.vaultx.app.feature.authentication.UnlockViewModel
import com.vaultx.app.feature.onboarding.OnboardingFlow
import com.vaultx.app.feature.onboarding.OnboardingViewModel
import com.vaultx.app.feature.shell.MainShell
import com.vaultx.app.feature.startup.SplashLoadingScreen
import com.vaultx.app.feature.startup.StartupErrorScreen
import com.vaultx.app.feature.startup.StartupState
import com.vaultx.app.feature.startup.StartupViewModel
import kotlinx.coroutines.delay

private enum class AppDestination { SPLASH, UNLOCKED, ONBOARDING, UNLOCK, ERROR }

/** Top-level router: startup state machine + vault session state. Back can never bypass Unlock. */
@Composable
fun VaultXApp(startupVm: StartupViewModel) {
    val app = LocalContext.current.applicationContext as VaultXApplication
    val startup by startupVm.state.collectAsStateWithLifecycle()
    val vault by app.vaultService.state.collectAsStateWithLifecycle()
    val reduced = LocalReducedMotion.current

    var splashRevealed by remember(startupVm) { mutableStateOf(startupVm.hasCompletedBrandedSplash()) }
    LaunchedEffect(startup, reduced) {
        // The system splash is held while startup work runs. Continue seamlessly in the
        // in-app branded surface only for the remainder of the five-second total target.
        if (startup !is StartupState.Loading) {
            val remaining = startupVm.remainingBrandedSplashMillis()
            if (remaining > 0L) delay(remaining)
            splashRevealed = true
            startupVm.markBrandedSplashCompleted()
        }
    }

    LaunchedEffect(vault) {
        if (vault is VaultState.Unlocked) startupVm.markVaultCreated()
    }

    val destination = when {
        vault is VaultState.Unlocked -> AppDestination.UNLOCKED
        !splashRevealed || startup is StartupState.Loading -> AppDestination.SPLASH
        startup is StartupState.NoVault -> AppDestination.ONBOARDING
        startup is StartupState.VaultExists -> AppDestination.UNLOCK
        else -> AppDestination.ERROR
    }

    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            if (reduced) {
                fadeIn(tween(100)) togetherWith fadeOut(tween(100))
            } else {
                (fadeIn(tween(VaultMotion.DurationMedium, easing = VaultMotion.EaseStandard)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(VaultMotion.DurationMedium, easing = VaultMotion.EaseEmphasized)))
                    .togetherWith(fadeOut(tween(VaultMotion.DurationFast, easing = VaultMotion.EaseStandard)))
            }
        },
        label = "rootTransition",
    ) { dest ->
        when (dest) {
            AppDestination.SPLASH -> SplashLoadingScreen()
            AppDestination.UNLOCKED -> MainShell(onVaultWiped = startupVm::load)
            AppDestination.ONBOARDING -> OnboardingFlow(appViewModel { OnboardingViewModel(it.vaultService) })
            AppDestination.UNLOCK -> UnlockScreen(
                appViewModel { UnlockViewModel(it.vaultService, it.preferences, it.biometricKeyManager) },
            )
            AppDestination.ERROR -> {
                val err = startup as? StartupState.Error
                if (err != null) StartupErrorScreen(err.kind, onRetry = startupVm::load)
            }
        }
    }
}
