package com.vaultx.app.core.localization

import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * Per-app language manager using AppCompat per-app locales (persists across launches on API 24+).
 * Also exposes an observable [languageTag] flow so Compose layout direction updates immediately
 * even when `locale|layoutDirection` are handled via `configChanges` without activity recreation.
 */
object LanguageManager {
    private val _languageTag = MutableStateFlow(resolveInitialTag())
    val languageTag: StateFlow<String> = _languageTag

    fun setLanguage(tag: String) {
        val normalized = normalizeTag(tag)
        _languageTag.value = normalized
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(normalized))
    }

    fun syncFromConfiguration(config: Configuration? = null) {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val tag = if (!appLocales.isEmpty) {
            appLocales.toLanguageTags()
        } else {
            val cfgLocale = config?.locales?.takeIf { !it.isEmpty }?.get(0)
            cfgLocale?.language ?: Locale.getDefault().language
        }
        _languageTag.value = normalizeTag(tag)
    }

    fun currentLanguageTag(): String = _languageTag.value

    private fun resolveInitialTag(): String {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val raw = if (!appLocales.isEmpty) appLocales.toLanguageTags() else Locale.getDefault().language
        return normalizeTag(raw)
    }

    private fun normalizeTag(raw: String): String =
        if (raw.lowercase(Locale.ROOT).startsWith("ar")) "ar" else "en"
}
