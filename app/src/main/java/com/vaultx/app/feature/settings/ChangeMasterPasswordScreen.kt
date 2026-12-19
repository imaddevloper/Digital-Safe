package com.vaultx.app.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.core.design.*
import com.vaultx.app.core.security.PasswordStrength
import com.vaultx.app.data.repository.ChangePasswordResult
import com.vaultx.app.domain.usecase.PasswordIssue
import com.vaultx.app.domain.usecase.PasswordPolicy
import kotlinx.coroutines.launch

/** Change Master Password: verifies current password, re-wraps DEK with fresh salt, rolls back on error. */
@Composable
fun ChangeMasterPasswordScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as VaultXApplication
    val scope = rememberCoroutineScope()

    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var newIssue by remember { mutableStateOf<PasswordIssue?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var succeeded by remember { mutableStateOf(false) }

    fun submit() {
        if (busy) return
        if (currentPw.isEmpty()) {
            errorRes = R.string.error_password_empty
            return
        }
        newIssue = PasswordPolicy.validate(newPw)
        if (newIssue != null) return
        mismatch = !PasswordPolicy.matches(newPw, confirmPw)
        if (mismatch) return

        busy = true
        errorRes = null
        val cur = currentPw.toCharArray()
        val nxt = newPw.toCharArray()
        scope.launch {
            val result = app.vaultService.changeMasterPassword(cur, nxt)
            cur.fill('\u0000')
            nxt.fill('\u0000')
            busy = false
            when (result) {
                ChangePasswordResult.SUCCESS -> {
                    currentPw = ""; newPw = ""; confirmPw = ""
                    succeeded = true
                }
                ChangePasswordResult.WRONG_CURRENT -> errorRes = R.string.error_wrong_current_password
                ChangePasswordResult.STORAGE_ERROR -> errorRes = R.string.error_storage
                ChangePasswordResult.CRYPTO_ERROR,
                ChangePasswordResult.LOCKED,
                ChangePasswordResult.BUSY -> errorRes = R.string.error_create_other
            }
        }
    }

    FormScaffold(stringResource(R.string.change_master_password), onBack = if (busy) null else onBack, inShell = true) {
        if (succeeded) {
            VaultSurfaceCard(
                Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.vaultx.successContainer,
                borderColor = MaterialTheme.vaultx.success.copy(alpha = 0.4f),
            ) {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        TranslucentIconWell(icon = VaultIcons.Check, tint = MaterialTheme.vaultx.success, size = 40.dp, iconSize = 20.dp)
                        Text(stringResource(R.string.change_password_success), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.vaultx.success)
                    }
                    VaultPrimaryButton(text = stringResource(R.string.done), onClick = onBack, modifier = Modifier.fillMaxWidth())
                }
            }
            return@FormScaffold
        }

        Text(
            stringResource(R.string.change_password_explain),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        VaultSurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                SecretField(
                    currentPw,
                    { currentPw = it; errorRes = null },
                    stringResource(R.string.current_master_password),
                    enabled = !busy,
                )

                val strength = remember(newPw) { PasswordStrength.estimate(newPw) }
                val pwError = when (newIssue) {
                    PasswordIssue.EMPTY -> stringResource(R.string.error_password_empty)
                    PasswordIssue.TOO_SHORT -> stringResource(R.string.error_password_short)
                    null -> null
                }
                val hint = if (pwError == null && newPw.isNotEmpty() && !PasswordPolicy.meetsRecommendedLength(newPw)) {
                    stringResource(R.string.hint_password_recommend)
                } else null

                SecretField(
                    newPw,
                    { newPw = it; newIssue = null },
                    stringResource(R.string.new_master_password),
                    enabled = !busy,
                    error = pwError,
                    hint = hint,
                )
                AnimatedVisibility(visible = newPw.isNotEmpty()) {
                    StrengthMeter(strength)
                }

                SecretField(
                    confirmPw,
                    { confirmPw = it; mismatch = false },
                    stringResource(R.string.confirm_master_password),
                    enabled = !busy,
                    imeAction = ImeAction.Done,
                    onDone = ::submit,
                    error = if (mismatch) stringResource(R.string.error_password_mismatch) else null,
                )

                errorRes?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text(stringResource(R.string.stage_deriving), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        VaultPrimaryButton(
            text = stringResource(R.string.save),
            onClick = ::submit,
            enabled = !busy,
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
            icon = VaultIcons.Key,
        )
    }
}
