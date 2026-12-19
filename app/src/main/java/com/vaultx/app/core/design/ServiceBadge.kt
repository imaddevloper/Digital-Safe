package com.vaultx.app.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vaultx.app.domain.usecase.ServiceBrand
import com.vaultx.app.domain.usecase.ServiceBrandMatcher

/** Vector mark for brands that are drawn instead of typed; null means the brand uses its text glyph. */
private fun ServiceBrand.markVector(): ImageVector? = when (this) {
    ServiceBrand.INSTAGRAM -> VaultIcons.BrandCamera
    ServiceBrand.X -> VaultIcons.BrandX
    ServiceBrand.WHATSAPP -> VaultIcons.Chat
    ServiceBrand.TELEGRAM -> VaultIcons.BrandSend
    ServiceBrand.YOUTUBE -> VaultIcons.BrandYouTube
    ServiceBrand.GITHUB -> VaultIcons.BrandCode
    ServiceBrand.MICROSOFT -> VaultIcons.BrandGrid
    ServiceBrand.DISCORD, ServiceBrand.STEAM -> VaultIcons.Gamepad
    ServiceBrand.AMAZON -> VaultIcons.Cart
    else -> null
}

/**
 * Recognizable badge for a saved service: brand color + mark for well-known social networks and services,
 * or the title's first letter on the theme's container color for everything else.
 * Detection is local (title / service name / URL) - no network, no favicon fetching.
 */
@Composable
fun ServiceBadge(
    title: String,
    modifier: Modifier = Modifier,
    serviceName: String = "",
    websiteUrl: String = "",
    size: Dp = 44.dp,
) {
    val brand = remember(title, serviceName, websiteUrl) { ServiceBrandMatcher.match(title, serviceName, websiteUrl) }
    BrandOrInitialBadge(brand = brand, fallbackText = title, modifier = modifier, size = size)
}

/** Badge for a known [ServiceBrand] (used by the editor's service picker). */
@Composable
fun BrandOrInitialBadge(
    brand: ServiceBrand?,
    fallbackText: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val shape = RoundedCornerShape((size.value * 0.28f).dp)
    if (brand == null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = fallbackText.trim().firstOrNull()?.uppercase() ?: "?",
                color = MaterialTheme.colorScheme.primary,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        return
    }
    val markColor = if (brand.darkGlyph) Color(0xFF111111) else Color.White
    val vector = brand.markVector()
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(brand.colorArgb)),
        contentAlignment = Alignment.Center,
    ) {
        if (vector != null) {
            Icon(
                imageVector = vector,
                contentDescription = null,
                tint = markColor,
                modifier = Modifier.size((size.value * 0.54f).dp),
            )
        } else {
            Text(
                text = brand.glyph,
                color = markColor,
                fontSize = (size.value * 0.44f).sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}
