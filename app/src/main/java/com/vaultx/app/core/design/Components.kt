package com.vaultx.app.core.design

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import com.vaultx.app.R
import com.vaultx.app.core.security.Strength

/** Standard form page: top bar + centered, width-limited, scrollable content (spec 5.3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScaffold(
    title: String,
    onBack: (() -> Unit)?,
    inShell: Boolean = false,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val none = WindowInsets(0.dp)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                windowInsets = if (inShell) none else TopAppBarDefaults.windowInsets,
            )
        },
        bottomBar = bottomBar,
        contentWindowInsets = if (inShell) none else ScaffoldDefaults.contentWindowInsets,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .imePadding().padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
                content = content,
            )
        }
    }
}

private val ltr = TextDirection.Ltr

/** Secret input: show/hide, no suggestions, stable LTR text direction inside RTL screens (spec 17.3). */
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
        value = value, onValueChange = onValueChange, label = { Text(label) }, singleLine = true, enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        textStyle = LocalTextStyle.current.copy(textDirection = ltr),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }, enabled = enabled) {
                Text(stringResource(if (visible) R.string.hide else R.string.show))
            }
        },
        isError = error != null,
        supportingText = (error ?: hint)?.let { { Text(it) } },
    )
}

/** Plain value field (username, email, URL): LTR value, localized label. */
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
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) }, singleLine = singleLine, enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = if (ltrValue) LocalTextStyle.current.copy(textDirection = ltr) else LocalTextStyle.current,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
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

/** Text label always accompanies the bar: status is never color-only (spec 22). */
@Composable
fun StrengthMeter(strength: Strength, modifier: Modifier = Modifier) {
    val color = when (strength) {
        Strength.VERY_WEAK, Strength.WEAK -> MaterialTheme.colorScheme.error
        Strength.FAIR -> MaterialTheme.vaultx.warning
        else -> MaterialTheme.vaultx.success
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        LinearProgressIndicator(
            progress = { (strength.ordinal + 1) / 5f }, modifier = Modifier.fillMaxWidth(),
            color = color, trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Text(stringResource(R.string.strength_label, stringResource(strength.labelRes())), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun LanguageSwitcher() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(stringResource(R.string.language), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            OutlinedButton(onClick = { com.vaultx.app.core.localization.LanguageManager.setLanguage("en") }) {
                Text(stringResource(R.string.language_english))
            }
            OutlinedButton(onClick = { com.vaultx.app.core.localization.LanguageManager.setLanguage("ar") }) {
                Text(stringResource(R.string.language_arabic))
            }
        }
    }
}
