package com.vaultx.app.domain.model

data class Profile(
    val firstName: String,
    val surname: String,
    val avatarKey: String = "initials",
)

data class CustomCategory(
    val id: String,
    val name: String,
    val iconKey: String = "folder",
    val sortOrder: Int = 0,
)

data class LoginEntry(
    val id: String,
    val title: String,
    val serviceName: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val websiteUrl: String = "",
    val categoryId: String = Categories.OTHER,
    val notes: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val lastUsedAt: Long? = null,
    val tags: List<String> = emptyList(),
    val iconKey: String = "",
    val deletedAt: Long? = null,
)

data class SecureNote(
    val id: String,
    val title: String,
    val content: String = "",
    val categoryId: String = Categories.OTHER,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

/** The whole decrypted vault. Lives in memory only while unlocked. */
data class VaultPayload(
    val schemaVersion: Int = CURRENT_SCHEMA,
    val profile: Profile? = null,
    val entries: List<LoginEntry> = emptyList(),
    val customCategories: List<CustomCategory> = emptyList(),
    val notes: List<SecureNote> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA = 2
    }
}

/** Stable IDs, independent of translated labels (spec 35.1). */
object Categories {
    const val OTHER = "other"
    val builtIn = listOf("social", "email", "work", "finance", "shopping", "gaming", "education", "wifi", OTHER)
    val controlledIcons = listOf("folder", "lock", "work", "star", "home", "card", "school", "globe")
}

data class ServicePreset(
    val title: String,
    val categoryId: String,
    val defaultUrl: String = "",
    val iconKey: String = "",
)

/** Optional suggestions (spec 33.4); users can always save any arbitrary service. */
object ServicePresets {
    val suggested = listOf(
        ServicePreset("Instagram", "social", "https://instagram.com", "social"),
        ServicePreset("Facebook", "social", "https://facebook.com", "social"),
        ServicePreset("WhatsApp", "social", "https://web.whatsapp.com", "social"),
        ServicePreset("Telegram", "social", "https://web.telegram.org", "social"),
        ServicePreset("X", "social", "https://x.com", "social"),
        ServicePreset("TikTok", "social", "https://tiktok.com", "social"),
        ServicePreset("Snapchat", "social", "https://snapchat.com", "social"),
        ServicePreset("YouTube", "social", "https://youtube.com", "social"),
        ServicePreset("LinkedIn", "work", "https://linkedin.com", "work"),
        ServicePreset("GitHub", "work", "https://github.com", "work"),
        ServicePreset("Google", "email", "https://accounts.google.com", "email"),
        ServicePreset("Microsoft", "work", "https://account.microsoft.com", "work"),
        ServicePreset("Apple", "email", "https://appleid.apple.com", "email"),
        ServicePreset("Discord", "gaming", "https://discord.com", "gaming"),
        ServicePreset("Steam", "gaming", "https://store.steampowered.com", "gaming"),
        ServicePreset("Netflix", "shopping", "https://netflix.com", "shopping"),
        ServicePreset("Spotify", "shopping", "https://spotify.com", "shopping"),
        ServicePreset("Amazon", "shopping", "https://amazon.com", "shopping"),
        ServicePreset("PayPal", "finance", "https://paypal.com", "finance"),
        ServicePreset("Reddit", "social", "https://reddit.com", "social"),
        ServicePreset("Pinterest", "social", "https://pinterest.com", "social"),
        ServicePreset("Email", "email", "", "email"),
        ServicePreset("Wi-Fi", "wifi", "", "wifi"),
        ServicePreset("Work", "work", "", "work"),
    )
}

enum class VaultSortOrder {
    RECENTLY_UPDATED,
    ALPHABETICAL,
    RECENTLY_USED,
    FAVORITES_FIRST,
}

sealed interface VaultState {
    data object Locked : VaultState
    data class Unlocked(val payload: VaultPayload) : VaultState
}
