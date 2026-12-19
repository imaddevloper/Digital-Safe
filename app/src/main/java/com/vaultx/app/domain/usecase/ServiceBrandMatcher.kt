package com.vaultx.app.domain.usecase

/**
 * Well-known services and social networks that get a recognizable brand badge in the vault.
 * Pure Kotlin (no Compose / Android) so detection is unit-testable on the JVM.
 *
 * [glyph] is the text mark drawn on the badge; an empty glyph means the UI draws a vector mark instead.
 * [darkGlyph] is true for light brand colors (e.g. Snapchat yellow) where a white mark would be unreadable.
 */
enum class ServiceBrand(
    val label: String,
    val colorArgb: Long,
    val glyph: String,
    val keywords: List<String>,
    val darkGlyph: Boolean = false,
    val exactNames: List<String> = emptyList(),
) {
    FACEBOOK("Facebook", 0xFF1877F2, "f", listOf("facebook", "fb.com", "messenger")),
    INSTAGRAM("Instagram", 0xFFC13584, "", listOf("instagram")),
    X("X", 0xFF111111, "", listOf("twitter", "//x.com", "www.x.com"), exactNames = listOf("x")),
    WHATSAPP("WhatsApp", 0xFF1FA855, "", listOf("whatsapp")),
    TELEGRAM("Telegram", 0xFF229ED9, "", listOf("telegram", "//t.me")),
    SNAPCHAT("Snapchat", 0xFFFFFC00, "S", listOf("snapchat"), darkGlyph = true),
    TIKTOK("TikTok", 0xFF161823, "T", listOf("tiktok")),
    YOUTUBE("YouTube", 0xFFE62117, "", listOf("youtube", "youtu.be")),
    LINKEDIN("LinkedIn", 0xFF0A66C2, "in", listOf("linkedin")),
    GITHUB("GitHub", 0xFF24292F, "", listOf("github")),
    GOOGLE("Google", 0xFF4285F4, "G", listOf("google", "gmail")),
    MICROSOFT("Microsoft", 0xFF2F6FD6, "", listOf("microsoft", "outlook", "hotmail", "//live.com", "account.live.com", "office365")),
    APPLE("Apple", 0xFF1D1D1F, "A", listOf("apple.com", "appleid", "icloud"), exactNames = listOf("apple")),
    NETFLIX("Netflix", 0xFFE50914, "N", listOf("netflix")),
    SPOTIFY("Spotify", 0xFF1DB954, "S", listOf("spotify"), darkGlyph = true),
    DISCORD("Discord", 0xFF5865F2, "", listOf("discord")),
    REDDIT("Reddit", 0xFFFF4500, "r", listOf("reddit")),
    PINTEREST("Pinterest", 0xFFE60023, "P", listOf("pinterest")),
    AMAZON("Amazon", 0xFFFF9900, "", listOf("amazon"), darkGlyph = true),
    PAYPAL("PayPal", 0xFF003087, "P", listOf("paypal")),
    STEAM("Steam", 0xFF171A21, "", listOf("steampowered", "steamcommunity"), exactNames = listOf("steam")),
    TWITCH("Twitch", 0xFF9146FF, "T", listOf("twitch")),
}

object ServiceBrandMatcher {

    /**
     * Returns the first brand whose keyword appears in any of [texts] (title, service name, URL), or whose
     * short name matches a whole word (so "X" matches but "Dropbox" does not), or null.
     */
    fun match(vararg texts: String): ServiceBrand? {
        val haystacks = texts.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (haystacks.isEmpty()) return null
        val tokenSplitter = Regex("[^\\p{L}\\p{N}]+")
        return ServiceBrand.entries.firstOrNull { brand ->
            haystacks.any { text ->
                val tokens = text.split(tokenSplitter)
                brand.keywords.any { k -> text.contains(k) } || brand.exactNames.any { n -> n in tokens }
            }
        }
    }
}
