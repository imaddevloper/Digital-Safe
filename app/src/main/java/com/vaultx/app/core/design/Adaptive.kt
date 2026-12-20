package com.vaultx.app.core.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Window width breakpoints following Material 3 adaptive guidance without extra dependencies.
 */
enum class WindowWidthTier {
    Compact,   // < 600dp (phones in portrait)
    Medium,    // 600..839dp (foldables, small tablets, landscape phones)
    Expanded,  // >= 840dp (tablets, desktop windows)
}

@Immutable
data class AdaptiveLayoutSpec(
    val widthTier: WindowWidthTier,
    val contentMaxWidth: Dp,
    val horizontalPadding: Dp,
    val useNavigationRail: Boolean,
)

/**
 * Pure, testable breakpoint resolver for [AdaptiveLayoutSpec].
 */
fun resolveAdaptiveLayoutSpec(screenWidthDp: Int): AdaptiveLayoutSpec {
    return when {
        screenWidthDp >= 840 -> AdaptiveLayoutSpec(
            widthTier = WindowWidthTier.Expanded,
            contentMaxWidth = 720.dp,
            horizontalPadding = Spacing.xxl,
            useNavigationRail = true,
        )
        screenWidthDp >= 600 -> AdaptiveLayoutSpec(
            widthTier = WindowWidthTier.Medium,
            contentMaxWidth = 640.dp,
            horizontalPadding = Spacing.xl,
            useNavigationRail = true,
        )
        else -> AdaptiveLayoutSpec(
            widthTier = WindowWidthTier.Compact,
            contentMaxWidth = Dimens.MaxContentWidth,
            horizontalPadding = Spacing.l,
            useNavigationRail = false,
        )
    }
}

@Composable
fun rememberAdaptiveLayoutSpec(): AdaptiveLayoutSpec {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    return remember(screenWidthDp) { resolveAdaptiveLayoutSpec(screenWidthDp) }
}

/**
 * Constrains content width on larger screens so text, forms, and cards stay comfortable to scan
 * while preserving full-width edge rhythm on compact phones.
 */
fun Modifier.adaptiveContentWidth(maxWidth: Dp = Dimens.MaxContentWidth): Modifier =
    this.widthIn(max = maxWidth).fillMaxWidth()
