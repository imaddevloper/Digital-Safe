package com.vaultx.app.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vaultx.app.core.security.Strength

@Composable
private fun DesignSystemPreviewContent() {
    Surface {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            BrandLogoBadge(size = 48.dp)
            VaultSurfaceCard {
                Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text("Digital Safe")
                    StrengthMeter(Strength.STRONG)
                    VaultPrimaryButton(text = "Unlock Vault", onClick = {}, icon = VaultIcons.Lock)
                    VaultSecondaryButton(text = "Cancel", onClick = {})
                }
            }
        }
    }
}

@Preview(name = "Light EN", showBackground = true)
@Composable
private fun PreviewLightEn() {
    VaultXTheme(darkTheme = false, layoutDirection = LayoutDirection.Ltr) {
        DesignSystemPreviewContent()
    }
}

@Preview(name = "Dark EN", showBackground = true)
@Composable
private fun PreviewDarkEn() {
    VaultXTheme(darkTheme = true, layoutDirection = LayoutDirection.Ltr) {
        DesignSystemPreviewContent()
    }
}

@Preview(name = "Light AR", showBackground = true)
@Composable
private fun PreviewLightAr() {
    VaultXTheme(darkTheme = false, layoutDirection = LayoutDirection.Rtl) {
        DesignSystemPreviewContent()
    }
}

@Preview(name = "Dark AR", showBackground = true)
@Composable
private fun PreviewDarkAr() {
    VaultXTheme(darkTheme = true, layoutDirection = LayoutDirection.Rtl) {
        DesignSystemPreviewContent()
    }
}
