package com.vaultx.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vaultx.app.R
import com.vaultx.app.app.appViewModel
import com.vaultx.app.core.design.*
import com.vaultx.app.core.security.PasswordStrength
import com.vaultx.app.data.repository.CreateStage
import com.vaultx.app.domain.usecase.PasswordIssue
import com.vaultx.app.domain.usecase.PasswordPolicy

@Composable
fun OnboardingFlow(vm: OnboardingViewModel) {
    val create by vm.create.collectAsStateWithLifecycle()
    var restoreMode by remember { mutableStateOf(false) }
    val reduced = LocalReducedMotion.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    if (restoreMode) {
        BackHandler { restoreMode = false }
        RestoreNewVaultScreen(
            vm = appViewModel { RestoreNewVaultViewModel(it.vaultService, it.preferences, it.biometricKeyManager, allowReplaceExisting = false) },
            allowReplaceExisting = false,
            onBack = { restoreMode = false },
        )
        return
    }

    BackHandler(enabled = vm.step != OnboardingStep.WELCOME && !vm.isCreating) { vm.back() }

    AnimatedContent(
        targetState = vm.step,
        transitionSpec = {
            if (reduced) {
                fadeIn(tween(100)) togetherWith fadeOut(tween(100))
            } else {
                val forward = targetState.ordinal >= initialState.ordinal
                if (forward) {
                    VaultMotion.navEnter(false, isRtl) togetherWith VaultMotion.navExit(false, isRtl)
                } else {
                    VaultMotion.navPopEnter(false, isRtl) togetherWith VaultMotion.navPopExit(false, isRtl)
                }
            }
        },
        label = "onboardingStep",
    ) { step ->
        when (step) {
            OnboardingStep.WELCOME -> WelcomeScreen(onCreate = vm::start, onRestore = { restoreMode = true })
            OnboardingStep.PROFILE -> ProfileStep(vm)
            OnboardingStep.PASSWORD -> PasswordStep(vm)
            OnboardingStep.CONFIRM -> ConfirmStep(vm, create)
        }
    }
}

@Composable
private fun OnboardingProgressHeader(stepIndex: Int, totalSteps: Int = 3) {
    val progress by animateFloatAsState(
        targetValue = stepIndex / totalSteps.toFloat(),
        animationSpec = tween(VaultMotion.DurationMedium, easing = VaultMotion.EaseEmphasized),
        label = "onboardingProgress",
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = stringResource(R.string.onboarding_step_of, stepIndex, totalSteps),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = MaterialTheme.colorScheme.primary,
        )
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(Radii.full),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

@Composable
private fun ProfileStep(vm: OnboardingViewModel) {
    FormScaffold(stringResource(R.string.profile_title), onBack = vm::back) {
        OnboardingProgressHeader(stepIndex = 1)
        Text(
            stringResource(R.string.profile_helper),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                ValueField(
                    value = vm.firstName,
                    onValueChange = { vm.firstName = it },
                    label = stringResource(R.string.first_name),
                    ltrValue = false,
                    leadingIcon = VaultIcons.Person,
                    error = if (vm.showProfileErrors && !vm.firstNameValid) stringResource(R.string.error_first_name_required) else null,
                )
                ValueField(
                    value = vm.surname,
                    onValueChange = { vm.surname = it },
                    label = stringResource(R.string.surname),
                    ltrValue = false,
                    leadingIcon = VaultIcons.Person,
                    imeAction = ImeAction.Done,
                    error = if (vm.showProfileErrors && !vm.surnameValid) stringResource(R.string.error_surname_required) else null,
                )
            }
        }
        VaultPrimaryButton(
            text = stringResource(R.string.continue_label),
            onClick = vm::submitProfile,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PasswordStep(vm: OnboardingViewModel) {
    val strength = remember(vm.password) { PasswordStrength.estimate(vm.password) }
    val error = if (vm.showPasswordErrors) when (vm.passwordIssue) {
        PasswordIssue.EMPTY -> stringResource(R.string.error_password_empty)
        PasswordIssue.TOO_SHORT -> stringResource(R.string.error_password_short)
        null -> null
    } else null
    val hint = if (error == null && vm.password.isNotEmpty() && !PasswordPolicy.meetsRecommendedLength(vm.password)) {
        stringResource(R.string.hint_password_recommend)
    } else null

    FormScaffold(stringResource(R.string.password_title), onBack = vm::back) {
        OnboardingProgressHeader(stepIndex = 2)
        Text(
            stringResource(R.string.password_explain),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                SecretField(
                    value = vm.password,
                    onValueChange = { vm.password = it },
                    label = stringResource(R.string.master_password),
                    error = error,
                    hint = hint,
                    imeAction = ImeAction.Done,
                    onDone = vm::submitPassword,
                )
                AnimatedVisibility(visible = vm.password.isNotEmpty()) {
                    StrengthMeter(strength)
                }
            }
        }
        VaultPrimaryButton(
            text = stringResource(R.string.continue_label),
            onClick = vm::submitPassword,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ConfirmStep(vm: OnboardingViewModel, create: CreateUiState) {
    val busy = create is CreateUiState.InProgress
    FormScaffold(stringResource(R.string.confirm_title), onBack = if (busy) null else vm::back) {
        OnboardingProgressHeader(stepIndex = 3)

        VaultSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.vaultx.warningContainer,
            borderColor = MaterialTheme.vaultx.warning.copy(alpha = 0.45f),
        ) {
            Row(
                Modifier.padding(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                TranslucentIconWell(
                    icon = VaultIcons.Warning,
                    tint = MaterialTheme.vaultx.warning,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
                Text(
                    stringResource(R.string.welcome_point_recovery),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                SecretField(
                    value = vm.confirm,
                    onValueChange = { vm.confirm = it; vm.showMismatch = false },
                    label = stringResource(R.string.confirm_master_password),
                    error = if (vm.showMismatch) stringResource(R.string.error_password_mismatch) else null,
                    imeAction = ImeAction.Done,
                    onDone = vm::createVault,
                    enabled = !busy,
                )

                AnimatedVisibility(visible = create is CreateUiState.Failed) {
                    if (create is CreateUiState.Failed) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                        ) {
                            Icon(
                                VaultIcons.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                stringResource(
                                    when (create.error) {
                                        CreateError.TIMEOUT -> R.string.error_create_timeout
                                        CreateError.STORAGE -> R.string.error_create_storage
                                        CreateError.EXISTS -> R.string.error_create_exists
                                        CreateError.OTHER -> R.string.error_create_other
                                    },
                                ),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = create is CreateUiState.InProgress) {
                    if (create is CreateUiState.InProgress) {
                        VaultCreationStageStepper(stage = create.stage)
                    }
                }
            }
        }

        VaultPrimaryButton(
            text = stringResource(R.string.create_secure_vault),
            onClick = vm::createVault,
            enabled = !busy && vm.confirm.isNotEmpty(),
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
            icon = VaultIcons.Security,
        )
    }
}

@Composable
fun VaultCreationStageStepper(stage: CreateStage) {
    val stages = remember {
        listOf(
            CreateStage.VALIDATING to R.string.stage_validating,
            CreateStage.DERIVING to R.string.stage_deriving,
            CreateStage.WRITING to R.string.stage_writing,
            CreateStage.VERIFYING to R.string.stage_verifying,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        stages.forEach { (itemStage, labelRes) ->
            val completed = itemStage.ordinal < stage.ordinal
            val active = itemStage == stage
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                when {
                    completed -> Icon(
                        VaultIcons.Check,
                        contentDescription = null,
                        tint = MaterialTheme.vaultx.success,
                        modifier = Modifier.size(18.dp),
                    )
                    active -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    else -> Box(Modifier.size(18.dp))
                }
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        active -> MaterialTheme.colorScheme.onSurface
                        completed -> MaterialTheme.vaultx.success
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}
