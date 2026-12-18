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

    private fun assertAa(fg: Int, bg: Int, label: String) =
        assertTrue("$label contrast=${contrast(fg, bg)}", contrast(fg, bg) >= 4.5)

    @Test fun lightAndDarkThemesMeetWcagAaContrast() {
        // Light (CAVR palette, VaultPalette)
        val l = listOf(
            Triple(0x172238, 0xF4F6FC, "onBackground/background"),
            Triple(0x1C2940, 0xFFFFFF, "onSurface/surface"),
            Triple(0x1C2940, 0xEAF0FA, "onSurface/surfaceContainer"),
            Triple(0x1C2940, 0xDFE7F4, "onSurface/surfaceHighest"),
            Triple(0x53627A, 0xF4F6FC, "onSurfaceVariant/background"),
            Triple(0x53627A, 0xFFFFFF, "onSurfaceVariant/surface"),
            Triple(0x53627A, 0xEAF0FA, "onSurfaceVariant/surfaceContainer"),
            Triple(0x53627A, 0xDFE7F4, "onSurfaceVariant/surfaceHighest"),
            Triple(0xFFFFFF, 0x365FC4, "onPrimary/primary"),
            Triple(0x365FC4, 0xF4F6FC, "primary/background"),
            Triple(0x365FC4, 0xEAF0FA, "primary/surfaceContainer"),
            Triple(0x142D65, 0xDCE5FF, "onPrimaryContainer/primaryContainer"),
            Triple(0x365FC4, 0xDCE5FF, "primary/primaryContainer"),
            Triple(0xFFFFFF, 0x216D88, "onSecondary/secondary"),
            Triple(0x216D88, 0xFFFFFF, "secondary/surface"),
            Triple(0x103B4C, 0xD4EFF8, "onSecondaryContainer/secondaryContainer"),
            Triple(0x216D88, 0xD4EFF8, "secondary/secondaryContainer"),
            Triple(0xFFFFFF, 0x7051B5, "onTertiary/tertiary"),
            Triple(0x2B174F, 0xEBDDFF, "onTertiaryContainer/tertiaryContainer"),
            Triple(0xFFFFFF, 0xB32635, "onError/error"),
            Triple(0xB32635, 0xFFFFFF, "error/surface"),
            Triple(0x237A52, 0xFFFFFF, "success/surface"),
            Triple(0x237A52, 0xDDF3E7, "success/successContainer"),
            Triple(0x8A5A0A, 0xFFFFFF, "warning/surface"),
            Triple(0x8A5A0A, 0xFAEDD6, "warning/warningContainer"),
        )
        // Dark
        val d = listOf(
            Triple(0xE9EEF9, 0x0B1020, "onBackground/background"),
            Triple(0xE4EAF6, 0x111A2B, "onSurface/surface"),
            Triple(0xE4EAF6, 0x172338, "onSurface/surfaceContainer"),
            Triple(0xE4EAF6, 0x1D2B43, "onSurface/surfaceElevated"),
            Triple(0xE4EAF6, 0x263752, "onSurface/surfaceHighest"),
            Triple(0xB2BED2, 0x0B1020, "onSurfaceVariant/background"),
            Triple(0xB2BED2, 0x111A2B, "onSurfaceVariant/surface"),
            Triple(0xB2BED2, 0x172338, "onSurfaceVariant/surfaceContainer"),
            Triple(0xB2BED2, 0x1D2B43, "onSurfaceVariant/surfaceElevated"),
            Triple(0xB2BED2, 0x263752, "onSurfaceVariant/surfaceHighest"),
            Triple(0x101A35, 0x8AA8FF, "onPrimary/primary"),
            Triple(0x8AA8FF, 0x0B1020, "primary/background"),
            Triple(0x8AA8FF, 0x111A2B, "primary/surface"),
            Triple(0xDCE5FF, 0x263B69, "onPrimaryContainer/primaryContainer"),
            Triple(0x8AA8FF, 0x263B69, "primary/primaryContainer"),
            Triple(0x08202D, 0x70C7E8, "onSecondary/secondary"),
            Triple(0x70C7E8, 0x111A2B, "secondary/surface"),
            Triple(0xD2F1FF, 0x173D52, "onSecondaryContainer/secondaryContainer"),
            Triple(0x70C7E8, 0x173D52, "secondary/secondaryContainer"),
            Triple(0x24163F, 0xC0A7F5, "onTertiary/tertiary"),
            Triple(0xEBDDFF, 0x3A2B59, "onTertiaryContainer/tertiaryContainer"),
            Triple(0x3B0A10, 0xFF8A93, "onError/error"),
            Triple(0xFF8A93, 0x111A2B, "error/surface"),
            Triple(0x65C99A, 0x111A2B, "success/surface"),
            Triple(0xF2C477, 0x111A2B, "warning/surface"),
        )
        (l.map { "light " + it.third to it } + d.map { "dark " + it.third to it }).forEach { (name, t) ->
            assertAa(t.first, t.second, name)
        }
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
