package com.vaultx.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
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
    when (vm.step) {
        OnboardingStep.WELCOME -> WelcomeScreen(onCreate = vm::start, onRestore = { restoreMode = true })
        OnboardingStep.PROFILE -> ProfileStep(vm)
        OnboardingStep.PASSWORD -> PasswordStep(vm)
        OnboardingStep.CONFIRM -> ConfirmStep(vm, create)
    }
}

@Composable
private fun ProfileStep(vm: OnboardingViewModel) {
    FormScaffold(stringResource(R.string.profile_title), onBack = vm::back) {
        Text(
            stringResource(R.string.profile_helper),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ValueField(
            vm.firstName,
            { vm.firstName = it },
            stringResource(R.string.first_name),
            ltrValue = false,
            error = if (vm.showProfileErrors && !vm.firstNameValid) stringResource(R.string.error_first_name_required) else null,
        )
        ValueField(
            vm.surname,
            { vm.surname = it },
            stringResource(R.string.surname),
            ltrValue = false,
            error = if (vm.showProfileErrors && !vm.surnameValid) stringResource(R.string.error_surname_required) else null,
        )
        Button(onClick = vm::submitProfile, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(R.string.continue_label))
        }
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
        Text(
            stringResource(R.string.password_explain),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SecretField(
            vm.password,
            { vm.password = it },
            stringResource(R.string.master_password),
            error = error,
            hint = hint,
            imeAction = ImeAction.Done,
            onDone = vm::submitPassword,
        )
        if (vm.password.isNotEmpty()) StrengthMeter(strength)
        Button(onClick = vm::submitPassword, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(R.string.continue_label))
        }
    }
}

@Composable
private fun ConfirmStep(vm: OnboardingViewModel, create: CreateUiState) {
    val busy = create is CreateUiState.InProgress
    FormScaffold(stringResource(R.string.confirm_title), onBack = if (busy) null else vm::back) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Text(
                stringResource(R.string.welcome_point_recovery),
                modifier = Modifier.padding(Spacing.l),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        SecretField(
            vm.confirm,
            { vm.confirm = it; vm.showMismatch = false },
            stringResource(R.string.confirm_master_password),
            error = if (vm.showMismatch) stringResource(R.string.error_password_mismatch) else null,
            imeAction = ImeAction.Done,
            onDone = vm::createVault,
            enabled = !busy,
        )
        if (create is CreateUiState.Failed) {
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
        if (create is CreateUiState.InProgress) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                Text(
                    stringResource(
                        when (create.stage) {
                            CreateStage.VALIDATING -> R.string.stage_validating
                            CreateStage.DERIVING -> R.string.stage_deriving
                            CreateStage.WRITING -> R.string.stage_writing
                            CreateStage.VERIFYING -> R.string.stage_verifying
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Button(
            onClick = vm::createVault,
            enabled = !busy && vm.confirm.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Text(stringResource(R.string.create_secure_vault))
        }
    }
}
