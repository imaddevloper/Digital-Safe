package com.vaultx.app.core.localization

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Per-app language (spec 17.4). Uses AppCompat per-app locales, which persists the choice and
 * works on API 24+. Layout direction then follows the selected locale automatically.
 */
object LanguageManager {
    fun setLanguage(tag: String) =
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))

    fun currentLanguageTag(): String =
        AppCompatDelegate.getApplicationLocales().toLanguageTags().ifEmpty { "en" }
}
