package com.vaultx.app.core.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.vaultx.app.R

/**
 * Digital Safe typography scale.
 *
 * Latin: Inter (bundled, SIL OFL 1.1, see docs/licenses). Arabic glyphs are not in Inter, so Compose falls
 * back per-glyph to the platform Arabic font (Noto Sans Arabic) until a dedicated Arabic family is bundled
 * (planned: IBM Plex Sans Arabic, see docs/FONTS.md). Line heights are generous so Arabic ascenders and
 * descenders never clip, including at 200% font scale. Numerals use tabular figures where aligned.
 *
 * Text direction follows each paragraph's content ([TextDirection.Content]) while the screen layout
 * direction stays fixed (see [AppLayoutDirection]). Technical fields (URLs, emails, passwords) force
 * LTR explicitly at their call sites.
 */
val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)
private val Sans = InterFamily
val MonoFont = FontFamily.Monospace

private fun style(weight: FontWeight, size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Sans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
    textDirection = TextDirection.Content,
)

internal val VaultXTypography = Typography(
    displaySmall = style(FontWeight.Bold, 32, 42, -0.3),
    headlineLarge = style(FontWeight.Bold, 28, 38, -0.2),
    headlineMedium = style(FontWeight.SemiBold, 24, 34),
    headlineSmall = style(FontWeight.SemiBold, 21, 30),
    titleLarge = style(FontWeight.SemiBold, 18, 26),
    titleMedium = style(FontWeight.SemiBold, 16, 24),
    titleSmall = style(FontWeight.SemiBold, 15, 22),
    bodyLarge = style(FontWeight.Normal, 16, 26),
    bodyMedium = style(FontWeight.Normal, 14, 22),
    bodySmall = style(FontWeight.Normal, 13, 20),
    labelLarge = style(FontWeight.SemiBold, 14, 20),
    labelMedium = style(FontWeight.Medium, 12, 18),
    labelSmall = style(FontWeight.Medium, 12, 18),
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
