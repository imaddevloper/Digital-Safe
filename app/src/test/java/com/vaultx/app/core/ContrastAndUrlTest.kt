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
        // Light palette — normal text and important controls meet WCAG AA.
        assertTrue(contrast(0xFFFFFF, 0x365FC4) >= 4.5) // onPrimary / primary
        assertTrue(contrast(0x172238, 0xF4F6FC) >= 4.5) // onBackground / background
        assertTrue(contrast(0x1C2940, 0xFFFFFF) >= 4.5) // onSurface / surface
        assertTrue(contrast(0x53627A, 0xEAF0FA) >= 4.5) // onSurfaceVariant / surfaceContainer
        assertTrue(contrast(0x142D65, 0xDCE5FF) >= 4.5) // onPrimaryContainer / primaryContainer
        assertTrue(contrast(0xFFFFFF, 0x24738F) >= 4.5) // onSecondary / secondary
        assertTrue(contrast(0x103B4C, 0xD4EFF8) >= 4.5) // onSecondaryContainer / secondaryContainer
        assertTrue(contrast(0xFFFFFF, 0x7051B5) >= 4.5) // onTertiary / tertiary
        assertTrue(contrast(0x2B174F, 0xEBDDFF) >= 4.5) // onTertiaryContainer / tertiaryContainer
        assertTrue(contrast(0xFFFFFF, 0xB32635) >= 4.5) // onError / error
        assertTrue(contrast(0x237A52, 0xFFFFFF) >= 4.5) // success / surface
        assertTrue(contrast(0x8A5A0A, 0xFFFFFF) >= 4.5) // warning / surface
        assertTrue(contrast(0x7B8BA5, 0xFFFFFF) >= 3.0) // outline / surface

        // Dark palette — verify the same semantic roles independently.
        assertTrue(contrast(0x101A35, 0x8AA8FF) >= 4.5) // onPrimary / primary
        assertTrue(contrast(0xE9EEF9, 0x0B1020) >= 4.5) // onBackground / background
        assertTrue(contrast(0xE4EAF6, 0x111A2B) >= 4.5) // onSurface / surface
        assertTrue(contrast(0xB2BED2, 0x172338) >= 4.5) // onSurfaceVariant / surfaceContainer
        assertTrue(contrast(0xDCE5FF, 0x263B69) >= 4.5) // onPrimaryContainer / primaryContainer
        assertTrue(contrast(0x08202D, 0x70C7E8) >= 4.5) // onSecondary / secondary
        assertTrue(contrast(0xD2F1FF, 0x173D52) >= 4.5) // onSecondaryContainer / secondaryContainer
        assertTrue(contrast(0x24163F, 0xC0A7F5) >= 4.5) // onTertiary / tertiary
        assertTrue(contrast(0xEBDDFF, 0x3A2B59) >= 4.5) // onTertiaryContainer / tertiaryContainer
        assertTrue(contrast(0x241016, 0xFF8A93) >= 4.5) // onError / error
        assertTrue(contrast(0x65C99A, 0x111A2B) >= 4.5) // success / surface
        assertTrue(contrast(0xF2C477, 0x111A2B) >= 4.5) // warning / surface
        assertTrue(contrast(0x71839E, 0x111A2B) >= 3.0) // outline / surface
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
