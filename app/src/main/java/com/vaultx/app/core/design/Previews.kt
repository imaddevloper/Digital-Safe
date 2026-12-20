package com.vaultx.app.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vaultx.app.core.security.Strength

@Composable
private fun DesignSystemPreviewContent(
    title: String = "Digital Safe",
    primaryAction: String = "Unlock Vault",
    secondaryAction: String = "Cancel",
) {
    val adaptive = rememberAdaptiveLayoutSpec()
    Surface {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .adaptiveContentWidth(adaptive.contentMaxWidth)
                    .padding(horizontal = adaptive.horizontalPadding, vertical = Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                BrandLogoBadge(size = 48.dp)
                VaultSurfaceCard {
                    Column(
                        Modifier.padding(Spacing.l),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        Text(title)
                        StrengthMeter(Strength.STRONG)
                        VaultPrimaryButton(text = primaryAction, onClick = {}, icon = VaultIcons.Lock)
                        VaultSecondaryButton(text = secondaryAction, onClick = {})
                    }
                }
            }
        }
    }
}

@Preview(name = "Light EN", showBackground = true, widthDp = 390)
@Composable
private fun PreviewLightEn() {
    VaultXTheme(darkTheme = false, layoutDirection = LayoutDirection.Ltr) {
        DesignSystemPreviewContent()
    }
}

@Preview(name = "Dark EN", showBackground = true, widthDp = 390)
@Composable
private fun PreviewDarkEn() {
    VaultXTheme(darkTheme = true, layoutDirection = LayoutDirection.Ltr) {
        DesignSystemPreviewContent()
    }
}

@Preview(name = "Light AR RTL", showBackground = true, widthDp = 390)
@Composable
private fun PreviewLightAr() {
    VaultXTheme(darkTheme = false, layoutDirection = LayoutDirection.Rtl) {
        DesignSystemPreviewContent(
            title = "الخزنة الرقمية",
            primaryAction = "افتح الخزنة",
            secondaryAction = "إلغاء",
        )
    }
}

@Preview(name = "Dark AR RTL", showBackground = true, widthDp = 390)
@Composable
private fun PreviewDarkAr() {
    VaultXTheme(darkTheme = true, layoutDirection = LayoutDirection.Rtl) {
        DesignSystemPreviewContent(
            title = "الخزنة الرقمية",
            primaryAction = "افتح الخزنة",
            secondaryAction = "إلغاء",
        )
    }
}

@Preview(name = "Large Font AR RTL (1.5x)", showBackground = true, widthDp = 390, fontScale = 1.5f)
@Composable
private fun PreviewLargeFontAr() {
    VaultXTheme(darkTheme = true, layoutDirection = LayoutDirection.Rtl) {
        DesignSystemPreviewContent(
            title = "الخزنة الرقمية",
            primaryAction = "افتح الخزنة",
            secondaryAction = "إلغاء",
        )
    }
}

@Preview(name = "Tablet Dark EN (840dp)", showBackground = true, widthDp = 840)
@Composable
private fun PreviewTabletDarkEn() {
    VaultXTheme(darkTheme = true, layoutDirection = LayoutDirection.Ltr) {
        DesignSystemPreviewContent()
    }
}
