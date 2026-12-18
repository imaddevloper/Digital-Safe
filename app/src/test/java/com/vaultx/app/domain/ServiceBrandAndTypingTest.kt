package com.vaultx.app.domain

import com.vaultx.app.domain.usecase.ServiceBrand
import com.vaultx.app.domain.usecase.ServiceBrandMatcher
import com.vaultx.app.domain.usecase.TypingShortcuts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceBrandAndTypingTest {

    @Test fun matchesBrandByTitleOrUrl() {
        assertEquals(ServiceBrand.INSTAGRAM, ServiceBrandMatcher.match("My Instagram", "", ""))
        assertEquals(ServiceBrand.FACEBOOK, ServiceBrandMatcher.match("Personal", "", "https://facebook.com/login"))
        assertEquals(ServiceBrand.GOOGLE, ServiceBrandMatcher.match("Gmail"))
        assertEquals(ServiceBrand.TELEGRAM, ServiceBrandMatcher.match("Chat", "", "https://web.telegram.org"))
    }

    @Test fun shortNamesMatchWholeWordsOnly() {
        assertEquals(ServiceBrand.X, ServiceBrandMatcher.match("X"))
        assertEquals(ServiceBrand.X, ServiceBrandMatcher.match("Work", "", "https://x.com/home"))
        assertNull(ServiceBrandMatcher.match("Dropbox"))
        assertEquals(ServiceBrand.NETFLIX, ServiceBrandMatcher.match("Netflix", "", "https://netflix.com"))
        assertEquals(ServiceBrand.APPLE, ServiceBrandMatcher.match("Apple ID"))
        assertNull(ServiceBrandMatcher.match("Pineapple Shop"))
    }

    @Test fun unknownOrBlankHasNoBrand() {
        assertNull(ServiceBrandMatcher.match("", "", ""))
        assertNull(ServiceBrandMatcher.match("My Bank"))
    }

    @Test fun emailSuggestionsFollowTyping() {
        assertTrue(TypingShortcuts.emailSuggestions("").isEmpty())
        assertEquals(TypingShortcuts.emailDomains, TypingShortcuts.emailSuggestions("sara"))
        assertEquals(listOf("gmail.com"), TypingShortcuts.emailSuggestions("sara@g"))
        assertTrue(TypingShortcuts.emailSuggestions("sara@gmail.com").isEmpty())
        assertTrue(TypingShortcuts.emailSuggestions("a b").isEmpty())
        assertEquals("sara@outlook.com", TypingShortcuts.applyEmailDomain("sara@o", "outlook.com"))
    }

    @Test fun urlShortcutsAreIdempotent() {
        assertEquals("https://", TypingShortcuts.withHttps(""))
        assertEquals("https://example", TypingShortcuts.withHttps("example"))
        assertEquals("http://example.com", TypingShortcuts.withHttps("http://example.com"))
        assertEquals("https://www.example.com", TypingShortcuts.withWww("example.com"))
        assertEquals("https://www.example.com", TypingShortcuts.withWww("https://www.example.com"))
        assertEquals("example.com", TypingShortcuts.withSuffix("example.com", ".com"))
        assertEquals("example.com", TypingShortcuts.withSuffix("example", ".com"))
    }
}
