package com.vaultx.app.core.design

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vaultx.app.R
import com.vaultx.app.core.localization.LanguageManager
import com.vaultx.app.core.security.Strength

/**
 * Digital Safe D+S emblem wrapped in a crisp badge.
 * Forces LTR layout direction so the brand mark never mirrors in Arabic RTL.
 */
@Composable
fun BrandLogoBadge(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val corner = (size.value * 0.28f).dp
    val innerPad = (size.value * 0.14f).dp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(corner),
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            shadowElevation = if (MaterialTheme.vaultx.isDark) 0.dp else 1.dp,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_vaultx_mark),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPad),
            )
        }
    }
}

/**
 * Icon container used across cards, rows and empty states: a soft tint gradient with a hairline tint border,
 * so every icon in the app shares one optical weight and one color family (the tint passed in).
 */
@Composable
fun TranslucentIconWell(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = tint.copy(alpha = if (MaterialTheme.vaultx.isDark) 0.16f else 0.12f),
    size: Dp = Dimens.IconWellSize,
    iconSize: Dp = (size.value * 0.5f).dp,
    contentDescription: String? = null,
) {
    val shape = RoundedCornerShape((size.value * 0.3f).dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(containerColor.copy(alpha = (containerColor.alpha * 1.5f).coerceAtMost(1f)), containerColor.copy(alpha = containerColor.alpha * 0.6f)),
                ),
            )
            .border(1.dp, tint.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Standard Digital Safe card surface with clean hairline border and optional press-scale feedback. */
@Composable
fun VaultSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    shape: RoundedCornerShape = Radii.l,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed && !reduced) 0.995f else 1f,
        animationSpec = tween(VaultMotion.DurationFast, easing = VaultMotion.EaseStandard),
        label = "cardScale",
    )

    val cardModifier = modifier
        .scale(scale)
        .then(
            if (onClick != null) {
                Modifier.clip(shape).clickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    onClick = onClick,
                )
            } else {
                Modifier
            },
        )

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(content = content)
    }
}

@Composable
fun VaultPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val reduced = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading && !reduced) 0.99f else 1f,
        animationSpec = tween(VaultMotion.DurationFast),
        label = "primaryBtnScale",
    )
    val scheme = MaterialTheme.colorScheme
    val active = enabled && !loading
    val endColor = lerp(scheme.primary, MaterialTheme.vaultx.primaryPressed, 0.12f)
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(scheme.primary, endColor))
    } else {
        Brush.horizontalGradient(listOf(scheme.surfaceVariant, scheme.surfaceVariant))
    }
    Button(
        onClick = onClick,
        enabled = active,
        interactionSource = interaction,
        shape = Radii.s,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = scheme.onPrimary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = if (loading) scheme.onPrimary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
        ),
        contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.m),
        modifier = modifier
            .scale(scale)
            .heightIn(min = Dimens.ButtonHeight)
            .clip(Radii.s)
            .background(brush)
            .then(if (active) Modifier.shineSweep(periodMillis = 5200, highlight = Color.White.copy(alpha = 0.025f)) else Modifier),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(Spacing.s))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun VaultSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = Radii.s,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.m),
        modifier = modifier.heightIn(min = Dimens.ButtonHeight),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun VaultDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = Radii.s,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.vaultx.errorContainer.copy(alpha = 0.45f),
            contentColor = MaterialTheme.colorScheme.error,
        ),
        contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.m),
        modifier = modifier.heightIn(min = Dimens.ButtonHeight),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Neutral segmented selector with a clearly defined navy active option. */
@Composable
fun <T> VaultSegmentedControl(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = Radii.m,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            items.forEach { item ->
                val isSelected = item == selected
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.vaultx.surfaceElevated else Color.Transparent,
                    animationSpec = tween(VaultMotion.DurationFast),
                    label = "segBg",
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(VaultMotion.DurationFast),
                    label = "segFg",
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(Radii.xs)
                        .clickable(role = Role.Tab, onClick = { onSelect(item) }),
                    shape = Radii.xs,
                    color = bg,
                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null,
                ) {
                    Box(Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs), contentAlignment = Alignment.Center) {
                        Text(
                            text = label(item),
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VaultSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = Spacing.s, vertical = Spacing.xs)) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun VaultSettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
        VaultSurfaceCard(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun VaultSettingsItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    destructive: Boolean = false,
    trailing: @Composable (() -> Unit)? = null,
) {
    val titleColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val iconTint = if (destructive) MaterialTheme.colorScheme.error else tint
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (icon != null) {
            TranslucentIconWell(icon = icon, tint = iconTint, size = 40.dp, iconSize = 20.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (!subtitle.isNullOrEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = VaultIcons.ChevronEnd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun VaultSettingsToggle(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (icon != null) {
            TranslucentIconWell(
                icon = icon,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 40.dp,
                iconSize = 20.dp,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

/** Compact icon + label tile used for shortcut rows (Home quick actions, Settings shortcuts). */
@Composable
fun VaultShortcutTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    VaultSurfaceCard(
        modifier = modifier,
        onClick = onClick,
        shape = Radii.m,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 92.dp)
                .padding(horizontal = Spacing.xs, vertical = Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
        ) {
            TranslucentIconWell(icon = icon, tint = tint, size = 40.dp, iconSize = 20.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Single-choice dialog with radio rows: replaces crowded chip rows with one tidy settings row + dialog. */
@Composable
fun <T> VaultChoiceDialog(
    title: String,
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    label: @Composable (T) -> String,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.vaultx.surfaceElevated,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                items.forEach { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .clip(Radii.s)
                            .selectable(
                                selected = item == selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(item); onDismiss() },
                            )
                            .padding(horizontal = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        RadioButton(selected = item == selected, onClick = null)
                        Text(label(item), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } },
    )
}

@Composable
fun VaultHairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** Standard form page: clean top bar + centered, width-limited, scrollable content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScaffold(
    title: String,
    onBack: (() -> Unit)?,
    inShell: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val none = WindowInsets(0.dp)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(VaultIcons.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        }
                    },
                    actions = actions,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    windowInsets = if (inShell) none else TopAppBarDefaults.windowInsets,
                )
                VaultHairlineDivider()
            }
        },
        bottomBar = bottomBar,
        contentWindowInsets = if (inShell) none else ScaffoldDefaults.contentWindowInsets,
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = Dimens.MaxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
                content = content,
            )
        }
    }
}

private val LtrTextDirection = TextDirection.Ltr

@Composable
fun vaultFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorLabelColor = MaterialTheme.colorScheme.error,
)

/** Secret input: show/hide icon toggle, no suggestions, guaranteed LTR text direction inside RTL screens. */
@Composable
fun SecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    onDone: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    var visible by remember { mutableStateOf(false) } // intentionally not saved across process death
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        shape = Radii.m,
        colors = vaultFieldColors(),
        modifier = modifier.fillMaxWidth(),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            autoCorrectEnabled = false,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        textStyle = LocalTextStyle.current.copy(textDirection = LtrTextDirection),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }, enabled = enabled) {
                Icon(
                    imageVector = if (visible) VaultIcons.EyeOff else VaultIcons.Eye,
                    contentDescription = stringResource(if (visible) R.string.hide else R.string.show),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        isError = error != null,
        supportingText = (error ?: hint)?.let { { Text(it) } },
    )
}

/** Plain value field (username, email, URL): LTR value by default, localized label. */
@Composable
fun ValueField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    ltrValue: Boolean = true,
    singleLine: Boolean = true,
    error: String? = null,
    hint: String? = null,
    leadingIcon: ImageVector? = null,
    imeAction: ImeAction = if (singleLine) ImeAction.Next else ImeAction.Default,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        enabled = enabled,
        shape = Radii.m,
        colors = vaultFieldColors(),
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            autoCorrectEnabled = !ltrValue,
            imeAction = imeAction,
        ),
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        textStyle = if (ltrValue) LocalTextStyle.current.copy(textDirection = LtrTextDirection) else LocalTextStyle.current,
        isError = error != null,
        supportingText = (error ?: hint)?.let { { Text(it) } },
    )
}

@StringRes
fun Strength.labelRes(): Int = when (this) {
    Strength.VERY_WEAK -> R.string.strength_very_weak
    Strength.WEAK -> R.string.strength_weak
    Strength.FAIR -> R.string.strength_fair
    Strength.STRONG -> R.string.strength_strong
    Strength.VERY_STRONG -> R.string.strength_very_strong
}

/** Animated password strength meter with semantic color + explicit text label. */
@Composable
fun StrengthMeter(strength: Strength, modifier: Modifier = Modifier) {
    val targetColor = when (strength) {
        Strength.VERY_WEAK, Strength.WEAK -> MaterialTheme.colorScheme.error
        Strength.FAIR -> MaterialTheme.vaultx.warning
        Strength.STRONG, Strength.VERY_STRONG -> MaterialTheme.vaultx.success
    }
    val color by animateColorAsState(targetColor, animationSpec = tween(VaultMotion.DurationMedium), label = "strengthColor")
    val progress by animateFloatAsState(
        targetValue = (strength.ordinal + 1) / 5f,
        animationSpec = tween(VaultMotion.DurationMedium, easing = VaultMotion.EaseEmphasized),
        label = "strengthProgress",
    )

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(Radii.full)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(Radii.full)
                    .background(color),
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.strength_label, stringResource(strength.labelRes())),
                style = MaterialTheme.typography.labelMedium,
                color = color,
            )
            Text(
                text = "${strength.ordinal + 1}/5",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Intentional empty state with translucent icon badge, clear guidance, and optional primary CTA. */
@Composable
fun VaultEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val reduced = LocalReducedMotion.current
    var visible by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = if (reduced) fadeIn(tween(80)) else fadeIn(tween(VaultMotion.DurationMedium)) + slideInVertically(tween(VaultMotion.DurationMedium)) { it / 12 },
        modifier = modifier,
    ) {
        VaultSurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                TranslucentIconWell(
                    icon = icon,
                    size = 60.dp,
                    iconSize = 28.dp,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(Spacing.xs))
                    VaultPrimaryButton(
                        text = actionLabel,
                        onClick = onAction,
                        icon = VaultIcons.Add,
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageSwitcher(modifier: Modifier = Modifier) {
    val activeTag by LanguageManager.languageTag.collectAsState()
    val options = remember { listOf("en", "ar") }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(stringResource(R.string.language), style = MaterialTheme.typography.labelLarge)
        VaultSegmentedControl(
            items = options,
            selected = if (activeTag == "ar") "ar" else "en",
            onSelect = { LanguageManager.setLanguage(it) },
            label = { tag ->
                if (tag == "ar") stringResource(R.string.language_arabic)
                else stringResource(R.string.language_english)
            },
        )
    }
}
