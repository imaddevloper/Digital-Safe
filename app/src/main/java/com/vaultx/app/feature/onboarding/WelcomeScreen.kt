package com.vaultx.app.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.LanguageSwitcher
import com.vaultx.app.core.design.Spacing

@Composable
fun WelcomeScreen(onCreate: () -> Unit, onRestore: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.xxl),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                Image(painterResource(R.drawable.ic_vaultx_mark), contentDescription = null, modifier = Modifier.size(72.dp))
                Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.welcome_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(stringResource(R.string.welcome_point_local), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.welcome_point_encrypted), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.welcome_point_recovery), style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onCreate, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.create_my_vault))
                }
                OutlinedButton(onClick = onRestore, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.backup_restore))
                }
                LanguageSwitcher()
            }
        }
    }
}
