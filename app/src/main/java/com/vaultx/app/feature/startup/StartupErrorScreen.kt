package com.vaultx.app.feature.startup

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.vaultx.app.R
import com.vaultx.app.core.design.Spacing

@Composable
fun StartupErrorScreen(kind: StartupErrorKind, onRetry: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.error_startup_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.s))
            Text(
                stringResource(if (kind == StartupErrorKind.TIMEOUT) R.string.error_startup_timeout else R.string.error_startup_storage),
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.l))
            Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
    }
}
