package com.vaultx.app.autofill

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.autofill.AutofillManager
import com.vaultx.app.domain.model.Categories
import com.vaultx.app.domain.model.LoginEntry
import java.util.Locale

/**
 * Pure, testable helpers for verifying whether Digital Safe is the currently selected
 * Android Autofill service.
 */
object AutofillStatusHelper {
    const val SERVICE_CLASS_NAME = "com.vaultx.app.autofill.DigitalSafeAutofillService"

    /**
     * Strictly verifies that a flattened `Settings.Secure.AUTOFILL_SERVICE` component string
     * (`pkg/class` or `pkg/.relative.Class`) matches [appPackage] and [serviceClassName].
     */
    fun isSelectedComponent(
        rawSettingValue: String?,
        appPackage: String,
        serviceClassName: String = SERVICE_CLASS_NAME,
    ): Boolean {
        val raw = rawSettingValue?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val slash = raw.indexOf('/')
        if (slash <= 0 || slash >= raw.lastIndex) return false
        if (raw.indexOf('/', slash + 1) != -1) return false

        val pkg = raw.substring(0, slash).trim()
        val cls = raw.substring(slash + 1).trim()
        if (pkg != appPackage) return false

        val normalizedClass = if (cls.startsWith('.')) "$pkg$cls" else cls
        return normalizedClass == serviceClassName
    }

    /**
     * Returns true when Digital Safe is the active Autofill service on API 26+.
     * Checks `Settings.Secure.AUTOFILL_SERVICE` when readable, falling back safely to
     * [AutofillManager.hasEnabledAutofillServices] if restricted by the OS.
     */
    fun isDigitalSafeSelected(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val rawSetting = runCatching {
            Settings.Secure.getString(context.contentResolver, "autofill_service")
        }.getOrNull()
        if (!rawSetting.isNullOrBlank()) {
            return isSelectedComponent(rawSetting, context.packageName)
        }
        val afManager = runCatching {
            context.getSystemService(AutofillManager::class.java)
        }.getOrNull()
        return runCatching { afManager?.hasEnabledAutofillServices() == true }.getOrDefault(false)
    }
}

data class ExtractedCredential(
    val username: String,
    val email: String,
    val password: String,
    val webDomain: String?,
    val packageName: String?,
) {
    val primaryIdentifier: String get() = username.ifBlank { email }.trim()
}

/**
 * Pure, conservative helpers for validating and converting Autofill save requests into
 * standard [LoginEntry] objects without changing the database schema or vault format.
 */
object AutofillSaveHelper {

    fun isValidForSave(credential: ExtractedCredential, ownPackageName: String): Boolean {
        if (credential.password.isEmpty()) return false
        val pkg = credential.packageName?.trim()
        if (!pkg.isNullOrEmpty() && pkg == ownPackageName) return false

        val hasValidDomain = AutofillDomainMatcher.normalizeHost(credential.webDomain) != null
        val hasValidPackage = !pkg.isNullOrEmpty() &&
            AutofillDomainMatcher.extractAndroidPackage("${AutofillDomainMatcher.ANDROID_APP_SCHEME}$pkg") != null
        return hasValidDomain || hasValidPackage
    }

    fun buildWebsiteAssociation(webDomain: String?, packageName: String?): String {
        val host = AutofillDomainMatcher.normalizeHost(webDomain)
        if (host != null) return "https://$host"

        val pkg = packageName?.trim().orEmpty()
        val validPkg = AutofillDomainMatcher.extractAndroidPackage("${AutofillDomainMatcher.ANDROID_APP_SCHEME}$pkg")
        return if (validPkg != null) "${AutofillDomainMatcher.ANDROID_APP_SCHEME}$validPkg" else ""
    }

    fun buildEntryTitle(
        webDomain: String?,
        packageName: String?,
        fallbackAppLabel: String? = null,
    ): String {
        val label = fallbackAppLabel?.trim().orEmpty()
        if (label.isNotEmpty()) return label
        val host = AutofillDomainMatcher.normalizeHost(webDomain)
        if (host != null) return host
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isNotEmpty()) return pkg
        return "Login"
    }

    fun findExactDuplicate(
        entries: List<LoginEntry>,
        credential: ExtractedCredential,
    ): LoginEntry? {
        val targetId = credential.primaryIdentifier.lowercase(Locale.ROOT)
        return entries.firstOrNull { entry ->
            if (entry.deletedAt != null) return@firstOrNull false
            if (!AutofillDomainMatcher.matches(entry, credential.webDomain, credential.packageName)) {
                return@firstOrNull false
            }
            val entryId = entry.username.ifBlank { entry.email }.trim().lowercase(Locale.ROOT)
            entryId == targetId && entry.password == credential.password
        }
    }

    fun buildLoginEntry(
        credential: ExtractedCredential,
        id: String,
        nowMs: Long,
        fallbackAppLabel: String? = null,
    ): LoginEntry {
        val rawId = credential.primaryIdentifier
        val isEmailLike = rawId.contains('@') &&
            rawId.indexOf('@') > 0 &&
            rawId.indexOf('@') < rawId.lastIndex
        val title = buildEntryTitle(credential.webDomain, credential.packageName, fallbackAppLabel)
        return LoginEntry(
            id = id,
            title = title,
            serviceName = title,
            username = if (isEmailLike) "" else rawId,
            email = if (isEmailLike) rawId else "",
            password = credential.password,
            websiteUrl = buildWebsiteAssociation(credential.webDomain, credential.packageName),
            categoryId = Categories.OTHER,
            createdAt = nowMs,
            updatedAt = nowMs,
        )
    }
}
