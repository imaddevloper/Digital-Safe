package com.vaultx.app.core.design

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.vaultx.app.R

/**
 * The single control that switches between Light and Dark. It shows the icon of the mode you will switch TO
 * (sun while dark, moon while light) and reports its own center so the theme change can reveal in a circle
 * from the button. Pure UI: the caller decides how the new mode is applied.
 */
@Composable
fun ThemeToggleIconButton(
    isDark: Boolean,
    onToggle: (center: Offset?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var center by remember { mutableStateOf<Offset?>(null) }
    val label = stringResource(if (isDark) R.string.theme_switch_to_light else R.string.theme_switch_to_dark)
    Surface(
        modifier = modifier
            .size(44.dp)
            .onGloballyPositioned { center = it.boundsInRoot().center }
            .clip(CircleShape)
            .clickable(onClickLabel = label, role = Role.Button) { onToggle(center) },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Crossfade(targetState = isDark, animationSpec = tween(VaultMotion.DurationMedium), label = "themeToggleIcon") { dark ->
                Icon(
                    imageVector = if (dark) VaultIcons.Sun else VaultIcons.Moon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
