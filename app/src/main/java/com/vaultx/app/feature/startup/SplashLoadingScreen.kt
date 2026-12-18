package com.vaultx.app.feature.startup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.BrandLogoBadge
import com.vaultx.app.core.design.LocalReducedMotion
import com.vaultx.app.core.design.Radii
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.VaultMotion

/**
 * Branded launch surface shown during initial vault check and restrained brand reveal.
 * Performs zero crypto or I/O inside composition.
 */
@Composable
fun SplashLoadingScreen(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val logoAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val logoScale = remember { Animatable(if (reduced) 1f else 0.90f) }

    LaunchedEffect(reduced) {
        if (reduced) logoAlpha.snapTo(1f)
        else logoAlpha.animateTo(1f, tween(320, easing = VaultMotion.EaseStandard))
    }
    LaunchedEffect(reduced) {
        if (reduced) logoScale.snapTo(1f)
        else logoScale.animateTo(1f, tween(420, easing = VaultMotion.EaseEmphasized))
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(Spacing.xxl),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(logoAlpha.value)
                    .scale(logoScale.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                BrandLogoBadge(size = 88.dp)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = Spacing.xxxl)
                    .widthIn(max = 220.dp)
                    .fillMaxWidth()
                    .alpha(logoAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(Radii.full),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Text(
                    text = stringResource(R.string.splash_loading),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
