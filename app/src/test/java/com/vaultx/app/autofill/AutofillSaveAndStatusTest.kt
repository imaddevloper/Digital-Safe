package com.vaultx.app.autofill

import com.vaultx.app.domain.model.LoginEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutofillSaveAndStatusTest {

    private val ownPackage = "com.vaultx.app"
    private val serviceClass = AutofillStatusHelper.SERVICE_CLASS_NAME

    // --- Autofill Service Selection Detection ---

    @Test
    fun isSelectedComponent_acceptsFullAndRelativeOfficialServiceOnly() {
        assertTrue(AutofillStatusHelper.isSelectedComponent("$ownPackage/$serviceClass", ownPackage, serviceClass))
        assertTrue(AutofillStatusHelper.isSelectedComponent("$ownPackage/.autofill.DigitalSafeAutofillService", ownPackage, serviceClass))
        assertTrue(AutofillStatusHelper.isSelectedComponent("  $ownPackage/$serviceClass  ", ownPackage, serviceClass))
    }

    @Test
    fun isSelectedComponent_rejectsOtherServicesLookalikesAndMalformedValues() {
        assertFalse(AutofillStatusHelper.isSelectedComponent(null, ownPackage, serviceClass))
        assertFalse(AutofillStatusHelper.isSelectedComponent("", ownPackage, serviceClass))
        assertFalse(AutofillStatusHelper.isSelectedComponent("com.google.android.gms/com.google.android.gms.autofill.service.AutofillService", ownPackage, serviceClass))
        assertFalse(AutofillStatusHelper.isSelectedComponent("$ownPackage.evil/$serviceClass", ownPackage, serviceClass))
        assertFalse(AutofillStatusHelper.isSelectedComponent("$ownPackage/com.vaultx.app.autofill.OtherService", ownPackage, serviceClass))
        assertFalse(AutofillStatusHelper.isSelectedComponent("$ownPackage/", ownPackage, serviceClass))
        assertFalse(AutofillStatusHelper.isSelectedComponent("/$serviceClass", ownPackage, serviceClass))
        assertFalse(AutofillStatusHelper.isSelectedComponent("$ownPackage/a/b", ownPackage, serviceClass))
    }

    // --- Autofill Credential Save Validation ---

    @Test
    fun isValidForSave_requiresPasswordNonOwnPackageAndValidTarget() {
        assertTrue(
            AutofillSaveHelper.isValidForSave(
                ExtractedCredential("alice", "", "s3cr3t", "example.com", "com.android.chrome"),
                ownPackage,
            ),
        )
        assertTrue(
            AutofillSaveHelper.isValidForSave(
                ExtractedCredential("alice", "", "s3cr3t", null, "com.example.bank"),
                ownPackage,
            ),
        )

        // Empty password rejected
        assertFalse(
            AutofillSaveHelper.isValidForSave(
                ExtractedCredential("alice", "", "", "example.com", "com.android.chrome"),
                ownPackage,
            ),
        )
        // Own package rejected
        assertFalse(
            AutofillSaveHelper.isValidForSave(
                ExtractedCredential("alice", "", "s3cr3t", null, ownPackage),
                ownPackage,
            ),
        )
        // Missing both valid domain and valid package rejected
        assertFalse(
            AutofillSaveHelper.isValidForSave(
                ExtractedCredential("alice", "", "s3cr3t", null, null),
                ownPackage,
            ),
        )
        // Malformed package name with no domain rejected
        assertFalse(
            AutofillSaveHelper.isValidForSave(
                ExtractedCredential("alice", "", "s3cr3t", "not a domain", "invalid"),
                ownPackage,
            ),
        )
        // A malformed web origin must not be reinterpreted as a browser-app association.
        assertFalse(
            AutofillSaveHelper.isValidForSave(
                ExtractedCredential("alice", "", "s3cr3t", "not a domain", "com.android.chrome"),
                ownPackage,
            ),
        )
    }

    @Test
    fun buildWebsiteAssociation_prefersNormalizedDomainThenAndroidAppScheme() {
        assertEquals(
            "https://example.com",
            AutofillSaveHelper.buildWebsiteAssociation("EXAMPLE.COM", "com.android.chrome"),
        )
        assertEquals(
            "androidapp://com.example.bank",
            AutofillSaveHelper.buildWebsiteAssociation(null, "com.example.bank"),
        )
        assertEquals(
            "",
            AutofillSaveHelper.buildWebsiteAssociation(null, "badpkg"),
        )
        assertEquals(
            "",
            AutofillSaveHelper.buildWebsiteAssociation("not a domain", "com.android.chrome"),
        )
    }

    @Test
    fun buildLoginEntry_routesEmailAndUsernameWithoutSchemaChanges() {
        val emailEntry = AutofillSaveHelper.buildLoginEntry(
            credential = ExtractedCredential("", "user@example.com", "pw1", "example.com", "com.android.chrome"),
            id = "id-1",
            nowMs = 100L,
        )
        assertEquals("user@example.com", emailEntry.email)
        assertEquals("", emailEntry.username)
        assertEquals("pw1", emailEntry.password)
        assertEquals("https://example.com", emailEntry.websiteUrl)
        assertEquals("example.com", emailEntry.title)

        val userEntry = AutofillSaveHelper.buildLoginEntry(
            credential = ExtractedCredential("alice", "", "pw2", null, "com.example.app"),
            id = "id-2",
            nowMs = 200L,
            fallbackAppLabel = "Example App",
        )
        assertEquals("alice", userEntry.username)
        assertEquals("", userEntry.email)
        assertEquals("androidapp://com.example.app", userEntry.websiteUrl)
        assertEquals("Example App", userEntry.title)
    }

    @Test
    fun buildEntryTitle_prefersWebsiteDomainOverBrowserApplicationLabel() {
        assertEquals(
            "www.example.com",
            AutofillSaveHelper.buildEntryTitle(
                webDomain = "https://www.Example.com/login",
                packageName = "com.android.chrome",
                fallbackAppLabel = "Chrome",
            ),
        )
        assertEquals(
            "Example Bank",
            AutofillSaveHelper.buildEntryTitle(
                webDomain = null,
                packageName = "com.example.bank",
                fallbackAppLabel = "Example Bank",
            ),
        )
    }

    @Test
    fun mergeContexts_combinesIdentifierAndPasswordFromSeparateLoginSteps() {
        val merged = AutofillSaveHelper.mergeContexts(
            listOf(
                ExtractedCredential(
                    username = "alice",
                    email = "",
                    password = "",
                    webDomain = "login.example.com",
                    packageName = "com.android.chrome",
                ),
                ExtractedCredential(
                    username = "",
                    email = "",
                    password = "secret",
                    webDomain = null,
                    packageName = "com.android.chrome",
                ),
            ),
        )

        assertEquals("alice", merged.username)
        assertEquals("secret", merged.password)
        assertEquals("login.example.com", merged.webDomain)
        assertEquals("com.android.chrome", merged.packageName)
    }

    @Test
    fun mergeContexts_prefersMostRecentIdentifierAndPassword() {
        val merged = AutofillSaveHelper.mergeContexts(
            listOf(
                ExtractedCredential("old-user", "", "old-password", "example.com", "com.example.app"),
                ExtractedCredential("new-user", "", "new-password", null, null),
            ),
        )

        assertEquals("new-user", merged.username)
        assertEquals("new-password", merged.password)
        assertEquals("example.com", merged.webDomain)
        assertEquals("com.example.app", merged.packageName)
    }

    @Test
    fun findExactDuplicate_skipsDeletedAndMatchesActiveExactCredentialOnly() {
        val active = LoginEntry(
            id = "1",
            title = "Example",
            username = "alice",
            password = "secret",
            websiteUrl = "https://example.com",
            createdAt = 1L,
            updatedAt = 1L,
        )
        val deleted = LoginEntry(
            id = "2",
            title = "Deleted",
            username = "bob",
            password = "secret",
            websiteUrl = "https://example.com",
            createdAt = 1L,
            updatedAt = 1L,
            deletedAt = 999L,
        )
        val entries = listOf(active, deleted)

        assertNotNull(
            AutofillSaveHelper.findExactDuplicate(
                entries,
                ExtractedCredential("ALICE", "", "secret", "www.example.com", null),
            ),
        )
        assertNull(
            AutofillSaveHelper.findExactDuplicate(
                entries,
                ExtractedCredential("bob", "", "secret", "example.com", null),
            ),
        )
        assertNull(
            AutofillSaveHelper.findExactDuplicate(
                entries,
                ExtractedCredential("alice", "", "different", "example.com", null),
            ),
        )
    }
}
