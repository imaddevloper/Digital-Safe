package com.vaultx.app.core

import com.vaultx.app.core.security.UrlValidator
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.pow

class ContrastAndUrlTest {

    private fun relativeLuminance(rgb: Int): Double {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = ch((rgb ushr 16) and 0xFF)
        val g = ch((rgb ushr 8) and 0xFF)
        val b = ch(rgb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun contrast(fg: Int, bg: Int): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test fun lightAndDarkThemesMeetWcagAaContrast() {
        // Light palette from Color.kt
        assertTrue(contrast(0xFFFFFF, 0x087F73) >= 4.5) // onPrimary on primary
        assertTrue(contrast(0x17232B, 0xF6F8FA) >= 4.5) // onBackground on background
        assertTrue(contrast(0x17232B, 0xFFFFFF) >= 4.5) // onSurface on surface
        assertTrue(contrast(0x52616B, 0xFFFFFF) >= 4.5) // onSurfaceVariant on surface
        assertTrue(contrast(0x17232B, 0xD8F2EC) >= 4.5) // onPrimaryContainer on primaryContainer
        assertTrue(contrast(0xFFFFFF, 0xB42332) >= 4.5) // onError on error

        // Dark palette from Color.kt
        assertTrue(contrast(0x06231F, 0x55C6B2) >= 4.5) // onPrimary on primary
        assertTrue(contrast(0xE7F0F2, 0x0E171B) >= 4.5) // onBackground on background
        assertTrue(contrast(0xE7F0F2, 0x152329) >= 4.5) // onSurface on surface
        assertTrue(contrast(0xB3C3C9, 0x152329) >= 4.5) // onSurfaceVariant on surface
        assertTrue(contrast(0xE7F0F2, 0x16483F) >= 4.5) // onPrimaryContainer on primaryContainer
        assertTrue(contrast(0x06231F, 0xFF7B83) >= 4.5) // onError on error
    }

    @Test fun urlValidator_allowsHttpHttps_blocksUnsafeSchemes() {
        assertEquals("https://instagram.com", UrlValidator.safeBrowserUriString("instagram.com"))
        assertEquals("https://accounts.google.com/login", UrlValidator.safeBrowserUriString(" https://accounts.google.com/login "))
        assertEquals("http://router.local", UrlValidator.safeBrowserUriString("http://router.local"))
        assertNull(UrlValidator.safeBrowserUriString(""))
        assertNull(UrlValidator.safeBrowserUriString("javascript:alert(1)"))
        assertNull(UrlValidator.safeBrowserUriString("file:///etc/passwd"))
        assertNull(UrlValidator.safeBrowserUriString("intent://scan/#Intent;end"))
        assertNull(UrlValidator.safeBrowserUriString("data:text/html,<h1>x</h1>"))
        assertNull(UrlValidator.safeBrowserUriString("https://bad host.com"))
    }
}
