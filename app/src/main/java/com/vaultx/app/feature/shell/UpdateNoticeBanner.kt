package com.vaultx.app.feature.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vaultx.app.R
import com.vaultx.app.core.design.Radii
import com.vaultx.app.core.design.adaptiveContentWidth
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.VaultSurfaceCard
import com.vaultx.app.core.update.ReleaseInfo

/**
 * Subtle, non-intrusive, theme-aware and RTL-friendly in-app notice shown when a newer
 * official stable release is available on GitHub.
 */
@Composable
internal fun UpdateNoticeBanner(
    release: ReleaseInfo,
    onViewUpdate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultSurfaceCard(
        modifier = modifier
            .adaptiveContentWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        borderColor = MaterialTheme.colorScheme.outlineVariant,
        shape = Radii.m,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.update_available_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = stringResource(R.string.update_available_body, release.version.toTag()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s, androidx.compose.ui.Alignment.End),
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.update_action_later))
                }
                FilledTonalButton(onClick = onViewUpdate) {
                    Text(stringResource(R.string.update_action_view))
                }
            }
        }
    }
}
