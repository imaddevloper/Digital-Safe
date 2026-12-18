package com.vaultx.app.feature.startup

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.Dimens
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.TranslucentIconWell
import com.vaultx.app.core.design.VaultIcons
import com.vaultx.app.core.design.VaultPrimaryButton
import com.vaultx.app.core.design.VaultSurfaceCard

@Composable
fun StartupErrorScreen(kind: StartupErrorKind, onRetry: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(Spacing.xl),
            contentAlignment = Alignment.Center,
        ) {
            VaultSurfaceCard(Modifier.widthIn(max = Dimens.MaxContentWidth).fillMaxWidth()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xxl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    TranslucentIconWell(
                        icon = VaultIcons.Warning,
                        tint = MaterialTheme.colorScheme.error,
                        size = 56.dp,
                        iconSize = 26.dp,
                    )
                    Text(
                        stringResource(R.string.error_startup_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(
                            if (kind == StartupErrorKind.TIMEOUT) R.string.error_startup_timeout
                            else R.string.error_startup_storage,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    VaultPrimaryButton(
                        text = stringResource(R.string.retry),
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth(),
                        icon = VaultIcons.Refresh,
                    )
                }
            }
        }
    }
}
