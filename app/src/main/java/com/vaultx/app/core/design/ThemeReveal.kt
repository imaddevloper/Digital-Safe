package com.vaultx.app.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import com.vaultx.app.core.storage.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * Coordinates a smooth circular reveal when switching themes (Light <-> Dark <-> System).
 * Captures the previous frame, applies the new theme immediately underneath, and peels away
 * the old-theme snapshot in an expanding circle originating from the tapped control.
 */
@Stable
class ThemeTransitionController(
    private val scope: CoroutineScope,
    private val graphicsLayer: GraphicsLayer,
    private val reducedMotion: () -> Boolean,
    private val onApplyTheme: (ThemeMode) -> Unit,
) {
    internal var snapshot by mutableStateOf<ImageBitmap?>(null)
        private set
    internal var origin by mutableStateOf(Offset.Zero)
        private set
    internal var maxRadius by mutableStateOf(0f)
        private set
    internal val progress = Animatable(0f)

    private var rootWidth = 0f
    private var rootHeight = 0f
    private var isTransitionRunning = false

    internal fun updateRootSize(width: Float, height: Float) {
        rootWidth = width
        rootHeight = height
    }

    fun switchTheme(target: ThemeMode, tapOriginInRoot: Offset?) {
        if (isTransitionRunning) return
        if (reducedMotion() || rootWidth <= 0f || rootHeight <= 0f) {
            onApplyTheme(target)
            return
        }

        // Lock before launching so rapid taps cannot start competing snapshot/reveal jobs.
        isTransitionRunning = true
        scope.launch {
            try {
                val captured = runCatching { graphicsLayer.toImageBitmap() }.getOrNull()
                if (captured == null) {
                    onApplyTheme(target)
                    return@launch
                }
                val center = tapOriginInRoot ?: Offset(rootWidth * 0.5f, rootHeight * 0.5f)
                val dx = maxOf(center.x, rootWidth - center.x)
                val dy = maxOf(center.y, rootHeight - center.y)
                origin = center
                maxRadius = hypot(dx, dy) + 16f
                snapshot = captured
                progress.snapTo(0f)
                onApplyTheme(target)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = VaultMotion.DurationThemeReveal,
                        easing = VaultMotion.EaseEmphasized,
                    ),
                )
            } finally {
                snapshot = null
                isTransitionRunning = false
            }
        }
    }
}

val LocalThemeTransitionController = staticCompositionLocalOf<ThemeTransitionController?> { null }

@Composable
fun rememberThemeTransitionController(
    onApplyTheme: (ThemeMode) -> Unit,
): Pair<GraphicsLayer, ThemeTransitionController> {
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    val reduced = LocalReducedMotion.current
    val currentReducedMotion by rememberUpdatedState(reduced)
    val currentOnApplyTheme by rememberUpdatedState(onApplyTheme)
    val controller = remember(scope, graphicsLayer) {
        ThemeTransitionController(
            scope = scope,
            graphicsLayer = graphicsLayer,
            reducedMotion = { currentReducedMotion },
            onApplyTheme = { mode -> currentOnApplyTheme(mode) },
        )
    }
    return graphicsLayer to controller
}

@Composable
fun ThemeRevealOverlay(
    graphicsLayer: GraphicsLayer,
    controller: ThemeTransitionController,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    controller.updateRootSize(size.width, size.height)
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(graphicsLayer)
                },
        ) {
            content()
        }

        val bmp = controller.snapshot
        if (bmp != null) {
            val radius = controller.maxRadius * controller.progress.value
            Canvas(Modifier.fillMaxSize()) {
                val revealCircle = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = controller.origin.x - radius,
                            top = controller.origin.y - radius,
                            right = controller.origin.x + radius,
                            bottom = controller.origin.y + radius,
                        ),
                    )
                }
                clipPath(revealCircle, clipOp = ClipOp.Difference) {
                    drawImage(bmp)
                }
            }
        }
    }
}
