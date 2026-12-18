package com.vaultx.app.feature.startup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.design.LocalReducedMotion
import com.vaultx.app.core.design.Radii
import com.vaultx.app.core.design.Spacing
import com.vaultx.app.core.design.VaultMotion
import com.vaultx.app.core.design.VaultPalette
import com.vaultx.app.core.design.auroraBackdrop
import com.vaultx.app.core.design.shineSweep

/** Must match `ic_splash_logo.xml` (the OS splash icon) so the handoff has no visible jump. */
private val SplashBadgeSize = 132.dp

/**
 * Second half of one continuous startup. The OS splash shows the badge on flat brand navy; this screen
 * starts from the identical frame (same background, same badge, same position) and then lights up around
 * it: drifting aurora, a breathing glow, sonar rings, rising particles, a shine across the badge, a
 * gradient wordmark and a determinate gradient progress bar that fills across the minimum presentation
 * time. The splash is always dark (independent of the app theme) so it matches the OS splash exactly.
 * Zero I/O or crypto here; reduced motion keeps a calm static version.
 */
@Composable
fun SplashLoadingScreen(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val reveal = remember { Animatable(if (reduced) 1f else 0f) }
    val textReveal = remember { Animatable(if (reduced) 1f else 0f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(reduced) {
        if (!reduced) reveal.animateTo(1f, tween(1100, delayMillis = 80, easing = VaultMotion.EaseStandard))
    }
    LaunchedEffect(reduced) {
        if (!reduced) textReveal.animateTo(1f, tween(700, delayMillis = 350, easing = VaultMotion.EaseEmphasized))
    }
    LaunchedEffect(reduced) {
        val total = if (reduced) 800 else StartupViewModel.DEFAULT_MIN_PRESENTATION_MILLIS.toInt()
        progress.animateTo(1f, tween(total, easing = VaultMotion.EaseStandard))
    }

    val loop = rememberInfiniteTransition(label = "splashLoop")
    val rings by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "rings")
    val flow by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "flow")
    val glow by loop.animateFloat(
        0.55f, 1f,
        infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorResource(R.color.splash_background)),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            // Aurora fades in over the flat background so frame 0 equals the OS splash.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = reveal.value }
                    .auroraBackdrop(
                        colors = listOf(VaultPalette.DarkPrimary, VaultPalette.DarkSecondary, VaultPalette.DarkTertiary),
                        intensity = 0.34f,
                    ),
            )

            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = reveal.value },
            ) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val badge = SplashBadgeSize.toPx()

                val glowRadius = badge * (1.25f + 0.14f * glow)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            VaultPalette.DarkPrimary.copy(alpha = 0.42f * glow),
                            VaultPalette.DarkSecondary.copy(alpha = 0.14f * glow),
                            Color.Transparent,
                        ),
                        center = c,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = c,
                )

                if (!reduced) {
                    for (i in 0 until 3) {
                        val p = (rings + i / 3f) % 1f
                        drawCircle(
                            color = VaultPalette.DarkPrimary.copy(alpha = (1f - p) * (1f - p) * 0.55f),
                            radius = badge * 0.5f + p * badge * 1.9f,
                            center = c,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                    // Rising particles: integer speed multipliers keep the loop seamless.
                    for (i in 0 until 18) {
                        val ph = (flow * (1 + i % 3) + i * 0.137f) % 1f
                        val x = size.width * (((i * 37) % 100) / 100f)
                        val y = size.height * (1.05f - ph * 1.1f)
                        val twinkle = (1f - kotlin.math.abs(ph - 0.5f) * 2f).coerceIn(0f, 1f)
                        drawCircle(
                            color = (if (i % 2 == 0) VaultPalette.DarkSecondary else VaultPalette.DarkTertiary)
                                .copy(alpha = 0.55f * twinkle),
                            radius = (1.2f + (i % 3) * 0.8f).dp.toPx(),
                            center = Offset(x, y),
                        )
                    }
                }
            }

            // Badge sits at the exact screen center (equal weights above/below), like the OS splash icon.
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                val breathe = if (reduced) 1f else 1f + 0.03f * ((glow - 0.55f) / 0.45f)
                Box(
                    modifier = Modifier
                        .size(SplashBadgeSize)
                        .graphicsLayer { scaleX = breathe; scaleY = breathe }
                        .clip(RoundedCornerShape(SplashBadgeSize * 0.28f))
                        .background(Color.White)
                        .shineSweep(periodMillis = 3600, highlight = VaultPalette.LightPrimary.copy(alpha = 0.28f))
                        .padding(SplashBadgeSize * 0.14f),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_vaultx_mark),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = Spacing.xxl, start = Spacing.xxl, end = Spacing.xxl)
                        .graphicsLayer {
                            alpha = textReveal.value
                            translationY = (1f - textReveal.value) * 18.dp.toPx()
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            brush = Brush.horizontalGradient(
                                listOf(VaultPalette.DarkOnBackground, VaultPalette.DarkPrimary, VaultPalette.DarkSecondary),
                            ),
                        ),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorResource(R.color.splash_text_secondary),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(bottom = Spacing.xxxl)
                    .widthIn(max = 240.dp)
                    .fillMaxWidth()
                    .alpha(textReveal.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(Radii.full)
                        .background(colorResource(R.color.splash_progress_track))
                        .clearAndSetSemantics { },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value)
                            .fillMaxHeight()
                            .clip(Radii.full)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VaultPalette.DarkPrimary, VaultPalette.DarkSecondary, VaultPalette.DarkTertiary),
                                ),
                            )
                            .shineSweep(periodMillis = 1800, highlight = Color.White.copy(alpha = 0.45f)),
                    )
                }
                Text(
                    text = stringResource(R.string.splash_loading),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorResource(R.color.splash_text_secondary),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
