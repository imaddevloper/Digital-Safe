package com.vaultx.app.feature.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.auroraBackdrop
import com.vaultx.app.core.design.BrandLogoBadge
import com.vaultx.app.core.design.Dimens
import com.vaultx.app.core.design.LanguageSwitcher
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.TranslucentIconWell
import com.vaultx.app.core.design.VaultHairlineDivider
import com.vaultx.app.core.design.VaultIcons
import com.vaultx.app.core.design.VaultPrimaryButton
import com.vaultx.app.core.design.VaultSecondaryButton
import com.vaultx.app.core.design.VaultSurfaceCard
import com.vaultx.app.core.design.vaultx

@Composable
fun WelcomeScreen(onCreate: () -> Unit, onRestore: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            Modifier
                .fillMaxSize()
                .auroraBackdrop()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = Dimens.MaxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
                verticalArrangement = Arrangement.spacedBy(Spacing.xl),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    BrandLogoBadge(size = 56.dp)
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(
                        stringResource(R.string.welcome_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        stringResource(R.string.welcome_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                VaultSurfaceCard(Modifier.fillMaxWidth()) {
                    WelcomePillarRow(
                        icon = VaultIcons.Lock,
                        tint = MaterialTheme.colorScheme.primary,
                        text = stringResource(R.string.welcome_point_local),
                    )
                    VaultHairlineDivider()
                    WelcomePillarRow(
                        icon = VaultIcons.Security,
                        tint = MaterialTheme.vaultx.success,
                        text = stringResource(R.string.welcome_point_encrypted),
                    )
                    VaultHairlineDivider()
                    WelcomePillarRow(
                        icon = VaultIcons.Warning,
                        tint = MaterialTheme.vaultx.warning,
                        text = stringResource(R.string.welcome_point_recovery),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    VaultPrimaryButton(
                        text = stringResource(R.string.create_my_vault),
                        onClick = onCreate,
                        modifier = Modifier.fillMaxWidth(),
                        icon = VaultIcons.Add,
                    )
                    VaultSecondaryButton(
                        text = stringResource(R.string.backup_restore),
                        onClick = onRestore,
                        modifier = Modifier.fillMaxWidth(),
                        icon = VaultIcons.Restore,
                    )
                }

                VaultSurfaceCard(Modifier.fillMaxWidth()) {
                    Box(Modifier.padding(Spacing.l)) {
                        LanguageSwitcher()
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomePillarRow(
    icon: ImageVector,
    tint: Color,
    text: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        TranslucentIconWell(icon = icon, tint = tint, size = 40.dp, iconSize = 20.dp)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
