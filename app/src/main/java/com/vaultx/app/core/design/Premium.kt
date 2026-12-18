package com.vaultx.app.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Premium visual layer: slow aurora light behind key screens, staggered entrances, a soft shine sweep
 * and an animated vault-health ring. Every effect is cheap (Canvas/graphicsLayer only, no blur or
 * offscreen layers) and falls back to a static or instant version when reduced motion is on.
 */

/**
 * Slowly drifting colored light blobs painted behind the content (top ~560dp of the viewport).
 * Apply before any scroll modifier so the light stays fixed to the viewport.
 */
fun Modifier.auroraBackdrop(
    colors: List<Color>? = null,
    intensity: Float? = null,
): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val isDark = MaterialTheme.vaultx.isDark
    val palette = colors ?: listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
    )
    val alpha = intensity ?: if (isDark) 0.26f else 0.16f
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "auroraDrift",
    )
    drawBehind {
        val t = if (reduced) 0.5f else drift.value
        val w = size.width
        val h = min(size.height, 560.dp.toPx())
        val r = maxOf(w, h * 0.9f)
        val blobs = listOf(
            Triple(Offset(w * (0.10f + 0.40f * t), h * (0.05f + 0.18f * t)), r * 0.62f, palette[0]),
            Triple(Offset(w * (0.95f - 0.40f * t), h * (0.28f + 0.12f * (1f - t))), r * 0.55f, palette[1 % palette.size]),
            Triple(Offset(w * (0.50f + 0.25f * sin(t * PI.toFloat())), h * (0.62f - 0.14f * t)), r * 0.50f, palette[2 % palette.size]),
        )
        blobs.forEach { (center, radius, color) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}

/** Fade + rise on first composition, delayed by [index] so sections cascade in. */
@Composable
fun Modifier.staggeredEntrance(index: Int, stepMillis: Int = 70): Modifier {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            progress.animateTo(
                1f,
                tween(560, delayMillis = index * stepMillis, easing = VaultMotion.EaseEmphasized),
            )
        }
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 28.dp.toPx()
    }
}

/** A diagonal band of light that periodically glides across the content (clip the modifier chain first). */
fun Modifier.shineSweep(
    periodMillis: Int = 4200,
    highlight: Color = Color.White.copy(alpha = 0.22f),
): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "shine")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "shinePhase",
    )
    if (reduced) {
        this
    } else {
        drawWithContent {
            drawContent()
            // The band only crosses during the first ~40% of each period, then rests.
            val p = (phase.value / 0.4f).coerceIn(0f, 1f)
            if (p > 0f && p < 1f) {
                val band = size.width * 0.45f
                val x = -band + p * (size.width + band * 2f)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, highlight, Color.Transparent),
                        start = Offset(x, 0f),
                        end = Offset(x + band, size.height),
                    ),
                )
            }
        }
    }
}

/** Integer that counts up from zero the first time it appears, then follows changes. */
@Composable
fun animatedCount(target: Int): Int {
    val reduced = LocalReducedMotion.current
    var seed by remember { mutableStateOf(if (reduced) target else 0) }
    LaunchedEffect(target) { seed = target }
    val value by animateIntAsState(
        targetValue = seed,
        animationSpec = tween(if (reduced) 0 else 900, easing = VaultMotion.EaseEmphasized),
        label = "count",
    )
    return value
}

/** Circular progress ring with a brand gradient that sweeps to [progress] when first shown. */
@Composable
fun SecurityRing(
    progress: Float,
    modifier: Modifier = Modifier,
    diameter: Dp = 92.dp,
    strokeWidth: Dp = 9.dp,
    startColor: Color = MaterialTheme.colorScheme.primary,
    endColor: Color = MaterialTheme.colorScheme.secondary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val reduced = LocalReducedMotion.current
    val target = progress.coerceIn(0f, 1f)
    val sweep = remember { Animatable(if (reduced) target else 0f) }
    LaunchedEffect(target) {
        sweep.animateTo(target, tween(if (reduced) 0 else 1200, easing = VaultMotion.EaseEmphasized))
    }
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = strokeWidth.toPx()
            val topLeft = Offset(s / 2f, s / 2f)
            val arcSize = Size(this.size.width - s, this.size.height - s)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = s, cap = StrokeCap.Round),
            )
            if (sweep.value > 0.001f) {
                rotate(degrees = -90f, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(listOf(startColor, endColor, startColor), center),
                        startAngle = 0f,
                        sweepAngle = 360f * sweep.value,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = s, cap = StrokeCap.Round),
                    )
                }
            }
        }
        content()
    }
}

/**
 * Home hero: gradient card with soft light and an animated vault-health ring.
 * Uses semantic tokens only; text stays on onSurface for guaranteed contrast over the gradient.
 */
@Composable
fun VaultHealthHeroCard(
    score: Int,
    title: String,
    statusText: String,
    statusIsGood: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    val scheme = MaterialTheme.colorScheme
    val shown = animatedCount(score)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.secondaryContainer)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(scheme.primary.copy(alpha = 0.55f), scheme.secondary.copy(alpha = 0.25f)),
                ),
                shape = shape,
            )
            .auroraBackdrop(intensity = 0.22f)
            .shineSweep(periodMillis = 5200, highlight = Color.White.copy(alpha = 0.10f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            SecurityRing(progress = score / 100f, diameter = 96.dp) {
                Text(
                    text = "$shown",
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    color = scheme.onSurface,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (statusIsGood) MaterialTheme.vaultx.success else MaterialTheme.vaultx.warning),
                    )
                    Text(statusText, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
                }
                TextButton(onClick = onAction, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                }
            }
        }
    }
}
