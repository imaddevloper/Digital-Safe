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
        // Light (teal/navy brand palette, VaultPalette)
        val l = listOf(
            Triple(0x0B1F2A, 0xF3F8F9, "onBg/bg"),
            Triple(0x10242F, 0xFFFFFF, "onS/surface"),
            Triple(0x10242F, 0xEAF1F3, "onS/cont"),
            Triple(0x10242F, 0xDDE8EC, "onS/high"),
            Triple(0x4A6068, 0xF3F8F9, "onSV/bg"),
            Triple(0x4A6068, 0xFFFFFF, "onSV/surface"),
            Triple(0x4A6068, 0xEAF1F3, "onSV/cont"),
            Triple(0x4A6068, 0xDDE8EC, "onSV/high"),
            Triple(0xFFFFFF, 0x00756A, "onPri/pri"),
            Triple(0x00756A, 0xF3F8F9, "pri/bg"),
            Triple(0x00756A, 0xEAF1F3, "pri/cont"),
            Triple(0x003D36, 0xD3F4EF, "onPriC/priC"),
            Triple(0x00756A, 0xD3F4EF, "pri/priC"),
            Triple(0x1F4A73, 0xFFFFFF, "sec/surface"),
            Triple(0x1F4A73, 0xDFEAF6, "sec/secC"),
            Triple(0x14304C, 0xDFEAF6, "onSecC/secC"),
            Triple(0x3A5A8C, 0xFFFFFF, "ter/surface"),
            Triple(0x223858, 0xE3EAF6, "onTerC/terC"),
            Triple(0x1E7A4F, 0xFFFFFF, "succ/surface"),
            Triple(0x1E7A4F, 0xDAF3E6, "succ/succC"),
            Triple(0x8A5A0A, 0xFFFFFF, "warn/surface"),
            Triple(0x8A5A0A, 0xFAEDD6, "warn/warnC"),
            Triple(0xB32635, 0xFFFFFF, "err/surface"),
        )
        // Dark
        val d = listOf(
            Triple(0xEAF3F6, 0x08121F, "onBg/bg"),
            Triple(0xE3EEF2, 0x0F1C2E, "onS/surface"),
            Triple(0xE3EEF2, 0x152740, "onS/cont"),
            Triple(0xE3EEF2, 0x1B3250, "onS/elev"),
            Triple(0xE3EEF2, 0x23405F, "onS/high"),
            Triple(0xAFC3CC, 0x08121F, "onSV/bg"),
            Triple(0xAFC3CC, 0x0F1C2E, "onSV/surface"),
            Triple(0xAFC3CC, 0x152740, "onSV/cont"),
            Triple(0xAFC3CC, 0x1B3250, "onSV/elev"),
            Triple(0xAFC3CC, 0x23405F, "onSV/high"),
            Triple(0x00201D, 0x2FD6C6, "onPri/pri"),
            Triple(0x2FD6C6, 0x08121F, "pri/bg"),
            Triple(0x2FD6C6, 0x0F1C2E, "pri/surface"),
            Triple(0x2FD6C6, 0x1B3250, "pri/elev"),
            Triple(0xC5F6F0, 0x0E4B47, "onPriC/priC"),
            Triple(0x2FD6C6, 0x0E4B47, "pri/priC"),
            Triple(0x0D2540, 0x8DB6EA, "onSec/sec"),
            Triple(0x8DB6EA, 0x0F1C2E, "sec/surface"),
            Triple(0xDCE9FA, 0x1E3A5C, "onSecC/secC"),
            Triple(0x8DB6EA, 0x1E3A5C, "sec/secC"),
            Triple(0x1A2E4D, 0x9DB6DF, "onTer/ter"),
            Triple(0x9DB6DF, 0x0F1C2E, "ter/surface"),
            Triple(0xE4ECF8, 0x2A3F60, "onTerC/terC"),
            Triple(0x3B0A10, 0xFF8A93, "onErr/err"),
            Triple(0xFF8A93, 0x0F1C2E, "err/surface"),
            Triple(0x5FD39B, 0x0F1C2E, "succ/surface"),
            Triple(0xF2C477, 0x0F1C2E, "warn/surface"),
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
