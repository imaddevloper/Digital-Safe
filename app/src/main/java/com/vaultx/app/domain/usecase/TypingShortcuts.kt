package com.vaultx.app.domain.usecase

/**
 * Pure helpers behind the editor's "quick fill" chips (email domains, URL prefixes/suffixes).
 * They only transform what the user already typed; nothing here touches storage or secrets.
 */
object TypingShortcuts {

    val emailDomains = listOf("gmail.com", "outlook.com", "hotmail.com", "yahoo.com", "icloud.com", "proton.me")

    /** Domain chips that fit what has been typed after '@' (all of them while no '@' is typed yet). */
    fun emailSuggestions(input: String): List<String> {
        val text = input.trim()
        if (text.isEmpty() || text.any { it.isWhitespace() }) return emptyList()
        val local = text.substringBefore('@')
        if (local.isEmpty()) return emptyList()
        if (!text.contains('@')) return emailDomains
        val typed = text.substringAfter('@').lowercase()
        if (typed.contains('.')) return emptyList()
        return emailDomains.filter { it.startsWith(typed) }
    }

    fun applyEmailDomain(input: String, domain: String): String {
        val local = input.trim().substringBefore('@')
        return "$local@$domain"
    }

    fun withHttps(input: String): String {
        val text = input.trim()
        return when {
            text.isEmpty() -> "https://"
            text.startsWith("https://", ignoreCase = true) || text.startsWith("http://", ignoreCase = true) -> text
            else -> "https://$text"
        }
    }

    fun withWww(input: String): String {
        val https = withHttps(input)
        val scheme = if (https.startsWith("http://", ignoreCase = true)) "http://" else "https://"
        val rest = https.substring(scheme.length)
        return if (rest.startsWith("www.", ignoreCase = true)) https else "${scheme}www.$rest"
    }

    fun withSuffix(input: String, suffix: String): String {
        val text = input.trim()
        return if (text.endsWith(suffix, ignoreCase = true)) text else text + suffix
    }
}
