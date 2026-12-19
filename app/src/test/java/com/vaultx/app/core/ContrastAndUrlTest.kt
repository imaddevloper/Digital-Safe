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
        // Light (quiet navy palette, VaultPalette)
        val l = listOf(
            Triple(0x182638, 0xF5F7FA, "onBackground/background"),
            Triple(0x1E2D40, 0xFFFFFF, "onSurface/surface"),
            Triple(0x1E2D40, 0xEDF1F6, "onSurface/surfaceContainer"),
            Triple(0x1E2D40, 0xE3EAF2, "onSurface/surfaceHighest"),
            Triple(0x526176, 0xF5F7FA, "onSurfaceVariant/background"),
            Triple(0x526176, 0xFFFFFF, "onSurfaceVariant/surface"),
            Triple(0x526176, 0xEDF1F6, "onSurfaceVariant/surfaceContainer"),
            Triple(0x526176, 0xE3EAF2, "onSurfaceVariant/surfaceHighest"),
            Triple(0xFFFFFF, 0x23446C, "onPrimary/primary"),
            Triple(0x23446C, 0xF5F7FA, "primary/background"),
            Triple(0x23446C, 0xEDF1F6, "primary/surfaceContainer"),
            Triple(0x183452, 0xE4EDF8, "onPrimaryContainer/primaryContainer"),
            Triple(0x23446C, 0xE4EDF8, "primary/primaryContainer"),
            Triple(0xFFFFFF, 0x376578, "onSecondary/secondary"),
            Triple(0x376578, 0xFFFFFF, "secondary/surface"),
            Triple(0x244551, 0xE5EFF3, "onSecondaryContainer/secondaryContainer"),
            Triple(0x376578, 0xE5EFF3, "secondary/secondaryContainer"),
            Triple(0xFFFFFF, 0x526681, "onTertiary/tertiary"),
            Triple(0x2C3E56, 0xE9EDF4, "onTertiaryContainer/tertiaryContainer"),
            Triple(0xFFFFFF, 0xB32635, "onError/error"),
            Triple(0xB32635, 0xFFFFFF, "error/surface"),
            Triple(0x237A52, 0xFFFFFF, "success/surface"),
            Triple(0x237A52, 0xDDF3E7, "success/successContainer"),
            Triple(0x8A5A0A, 0xFFFFFF, "warning/surface"),
            Triple(0x8A5A0A, 0xFAEDD6, "warning/warningContainer"),
        )
        // Dark
        val d = listOf(
            Triple(0xEDF2F8, 0x0F1724, "onBackground/background"),
            Triple(0xE6EDF6, 0x162132, "onSurface/surface"),
            Triple(0xE6EDF6, 0x1C293C, "onSurface/surfaceContainer"),
            Triple(0xE6EDF6, 0x233248, "onSurface/surfaceElevated"),
            Triple(0xE6EDF6, 0x2B3D54, "onSurface/surfaceHighest"),
            Triple(0xB8C5D6, 0x0F1724, "onSurfaceVariant/background"),
            Triple(0xB8C5D6, 0x162132, "onSurfaceVariant/surface"),
            Triple(0xB8C5D6, 0x1C293C, "onSurfaceVariant/surfaceContainer"),
            Triple(0xB8C5D6, 0x233248, "onSurfaceVariant/surfaceElevated"),
            Triple(0xB8C5D6, 0x2B3D54, "onSurfaceVariant/surfaceHighest"),
            Triple(0x15283D, 0xA9C7EA, "onPrimary/primary"),
            Triple(0xA9C7EA, 0x0F1724, "primary/background"),
            Triple(0xA9C7EA, 0x162132, "primary/surface"),
            Triple(0xE4EDF8, 0x263E5C, "onPrimaryContainer/primaryContainer"),
            Triple(0xA9C7EA, 0x263E5C, "primary/primaryContainer"),
            Triple(0x172D36, 0x9FC8D5, "onSecondary/secondary"),
            Triple(0x9FC8D5, 0x162132, "secondary/surface"),
            Triple(0xDFEFF4, 0x253E4B, "onSecondaryContainer/secondaryContainer"),
            Triple(0x9FC8D5, 0x253E4B, "secondary/secondaryContainer"),
            Triple(0x22334B, 0xB9C9DF, "onTertiary/tertiary"),
            Triple(0xE9EDF4, 0x303F55, "onTertiaryContainer/tertiaryContainer"),
            Triple(0x3B0A10, 0xFF8A93, "onError/error"),
            Triple(0xFF8A93, 0x162132, "error/surface"),
            Triple(0x65C99A, 0x162132, "success/surface"),
            Triple(0xF2C477, 0x162132, "warning/surface"),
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
