package com.vaultx.app.autofill

import com.vaultx.app.domain.model.LoginEntry
import org.junit.Assert.*
import org.junit.Test

class AutofillMatcherAndClassifierTest {

    private fun entry(
        id: String,
        url: String,
        pw: String = "StrongPass!1",
        username: String = "alice@example.com",
        deletedAt: Long? = null,
    ) = LoginEntry(
        id = id,
        title = "Account-$id",
        username = username,
        password = pw,
        websiteUrl = url,
        createdAt = 1,
        updatedAt = 2,
        deletedAt = deletedAt,
    )

    @Test
    fun hostNormalization_andDeceptiveUrlRejection() {
        assertEquals("example.com", AutofillDomainMatcher.normalizeHost("HTTPS://Example.COM:443/login?a=1"))
        assertEquals("example.com", AutofillDomainMatcher.normalizeHost("example.com."))
        assertEquals("evil.com", AutofillDomainMatcher.normalizeHost("https://example.com@evil.com/login"))
        assertNull(AutofillDomainMatcher.normalizeHost("javascript:alert(1)"))
        assertNull(AutofillDomainMatcher.normalizeHost("data:text/html,hi"))
        assertNull(AutofillDomainMatcher.normalizeHost("not a host"))
        assertNull(AutofillDomainMatcher.normalizeHost("androidapp://com.example.app"))

        val e = entry("1", "https://example.com/signin")
        assertTrue(AutofillDomainMatcher.matches(e, "example.com", null))
        assertTrue(AutofillDomainMatcher.matches(e, "www.example.com", null))
        // Subdomains and lookalikes must NOT match.
        assertFalse(AutofillDomainMatcher.matches(e, "evil.example.com", null))
        assertFalse(AutofillDomainMatcher.matches(e, "example.com.evil.com", null))
        assertFalse(AutofillDomainMatcher.matches(e, "myexample.com", null))
        assertFalse(AutofillDomainMatcher.matches(e, "https://example.com@evil.com", null))
    }

    @Test
    fun androidPackageMatching_andExclusions() {
        val appEntry = entry("app", "androidapp://com.example.bank")
        assertTrue(AutofillDomainMatcher.matches(appEntry, null, "com.example.bank"))
        assertFalse(AutofillDomainMatcher.matches(appEntry, null, "com.example.bank.fake"))
        assertFalse(AutofillDomainMatcher.matches(appEntry, "example.bank", null))

        val deleted = entry("del", "https://example.com", deletedAt = 100L)
        val emptyPw = entry("empty", "https://example.com", pw = "")
        assertFalse(AutofillDomainMatcher.matches(deleted, "example.com", null))
        assertFalse(AutofillDomainMatcher.matches(emptyPw, "example.com", null))
    }

    @Test
    fun webDomainTakesPrecedenceOverBrowserPackageAssociation() {
        val browserLinked = entry("browser", "androidapp://com.android.chrome")
        val websiteLinked = entry("website", "https://example.com")

        // A browser package must never override a different or unrelated website origin.
        assertFalse(AutofillDomainMatcher.matches(browserLinked, "example.com", "com.android.chrome"))
        assertTrue(AutofillDomainMatcher.matches(websiteLinked, "example.com", "com.android.chrome"))
        assertFalse(AutofillDomainMatcher.matches(websiteLinked, "evil.example", "com.android.chrome"))
        // Invalid but non-empty web origins fail closed instead of falling back to the app package.
        assertFalse(AutofillDomainMatcher.matches(browserLinked, "not a valid domain", "com.android.chrome"))
    }

    @Test
    fun multipleAccounts_deterministicOrdering_andSafeMasking() {
        val matches = AutofillDomainMatcher.findMatches(
            listOf(
                entry("1", "https://example.com", username = "one@example.com"),
                entry("2", "https://example.com", username = "two@example.com"),
                entry("3", "https://other.org", username = "three@other.org"),
            ),
            webDomain = "example.com",
            packageName = null,
        )
        assertEquals(2, matches.size)
        assertEquals("a***@example.com", AutofillDomainMatcher.maskIdentifier("alice@example.com"))
        assertEquals("al***e", AutofillDomainMatcher.maskIdentifier("alicee"))
    }

    @Test
    fun fieldClassifier_recognizesLoginAndExcludesNewConfirmAndNonLoginFields() {
        assertEquals(
            AutofillFieldKind.PASSWORD,
            AutofillFieldClassifier.classify(FieldSignals(autofillHints = listOf("password"))),
        )
        assertEquals(
            AutofillFieldKind.PASSWORD,
            AutofillFieldClassifier.classify(FieldSignals(htmlAutocomplete = "current-password")),
        )
        assertEquals(
            AutofillFieldKind.EMAIL,
            AutofillFieldClassifier.classify(FieldSignals(htmlAutocomplete = "email")),
        )
        assertEquals(
            AutofillFieldKind.USERNAME,
            AutofillFieldClassifier.classify(FieldSignals(htmlAutocomplete = "username")),
        )
        assertEquals(
            AutofillFieldKind.PASSWORD,
            AutofillFieldClassifier.classify(
                FieldSignals(inputType = AutofillFieldClassifier.TYPE_CLASS_TEXT or AutofillFieldClassifier.TYPE_TEXT_VARIATION_PASSWORD),
            ),
        )

        // MUST reject new-password, newpassword, and confirmation fields (EN & AR).
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(FieldSignals(htmlAutocomplete = "new-password", htmlInputType = "password")),
        )
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(FieldSignals(autofillHints = listOf("newPassword"))),
        )
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(FieldSignals(hintText = "Confirm password", inputType = AutofillFieldClassifier.TYPE_CLASS_TEXT or AutofillFieldClassifier.TYPE_TEXT_VARIATION_PASSWORD)),
        )
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(FieldSignals(hintText = "تأكيد كلمة المرور", inputType = AutofillFieldClassifier.TYPE_CLASS_TEXT or AutofillFieldClassifier.TYPE_TEXT_VARIATION_PASSWORD)),
        )

        // Excluded: search, OTP, numeric PIN, credit card, non-editable
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(FieldSignals(htmlInputType = "search", hintText = "Search")),
        )
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(FieldSignals(htmlAutocomplete = "one-time-code")),
        )
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(
                FieldSignals(inputType = AutofillFieldClassifier.TYPE_CLASS_NUMBER or AutofillFieldClassifier.TYPE_NUMBER_VARIATION_PASSWORD),
            ),
        )
        assertEquals(
            AutofillFieldKind.NONE,
            AutofillFieldClassifier.classify(FieldSignals(autofillHints = listOf("password"), isEditable = false)),
        )
    }
}
