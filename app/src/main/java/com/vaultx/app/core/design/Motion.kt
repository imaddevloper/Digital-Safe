package com.vaultx.app.core.design

import android.animation.ValueAnimator
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavBackStackEntry

object VaultMotion {
    const val DurationFast = 160
    const val DurationMedium = 260
    const val DurationSlow = 420
    const val DurationThemeReveal = 1000

    val EaseStandard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EaseEmphasized = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseAccelerate = FastOutSlowInEasing

    fun navEnter(reduced: Boolean, isRtl: Boolean): EnterTransition {
        if (reduced) return fadeIn(tween(120))
        val dir = if (isRtl) -1 else 1
        return fadeIn(tween(DurationMedium, easing = EaseStandard)) +
            slideInHorizontally(tween(DurationMedium, easing = EaseEmphasized)) { full -> (full * 0.08f * dir).toInt() }
    }

    fun navExit(reduced: Boolean, isRtl: Boolean): ExitTransition {
        if (reduced) return fadeOut(tween(120))
        val dir = if (isRtl) 1 else -1
        return fadeOut(tween(DurationFast, easing = EaseStandard)) +
            slideOutHorizontally(tween(DurationMedium, easing = EaseStandard)) { full -> (full * 0.05f * dir).toInt() }
    }

    fun navPopEnter(reduced: Boolean, isRtl: Boolean): EnterTransition {
        if (reduced) return fadeIn(tween(120))
        val dir = if (isRtl) 1 else -1
        return fadeIn(tween(DurationMedium, easing = EaseStandard)) +
            slideInHorizontally(tween(DurationMedium, easing = EaseEmphasized)) { full -> (full * 0.06f * dir).toInt() }
    }

    fun navPopExit(reduced: Boolean, isRtl: Boolean): ExitTransition {
        if (reduced) return fadeOut(tween(120))
        val dir = if (isRtl) -1 else 1
        return fadeOut(tween(DurationFast, easing = EaseStandard)) +
            slideOutHorizontally(tween(DurationMedium, easing = EaseStandard)) { full -> (full * 0.08f * dir).toInt() }
    }

    fun tabEnter(reduced: Boolean): EnterTransition =
        if (reduced) fadeIn(tween(100))
        else fadeIn(tween(200, easing = EaseStandard)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = EaseEmphasized))

    fun tabExit(reduced: Boolean): ExitTransition =
        if (reduced) fadeOut(tween(90))
        else fadeOut(tween(150, easing = EaseStandard))
}

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            scale == 0f ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled())
        }.getOrDefault(false)
    }
}
