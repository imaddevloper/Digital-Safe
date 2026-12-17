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
        // Every pair is (foreground, background); keep in sync with Color.kt (redesign spec section 3).
        val light = listOf(
            0xFFFFFF to 0x087F6B, // onPrimary on primary
            0x17252C to 0xF4F7F8, // onBackground on background
            0x1B2A31 to 0xFFFFFF, // onSurface on surface / surfaceElevated
            0x586A73 to 0xFFFFFF, // secondary text on surface
            0x586A73 to 0xF4F7F8, // secondary text on background
            0x586A73 to 0xE9F0F2, // secondary text on surfaceVariant (inputs)
            0x17252C to 0xD9F2EB, // onPrimaryContainer on primaryContainer
            0xFFFFFF to 0xB42332, // onError on error
            0x087F6B to 0xFFFFFF, // primary text/icon on surface
            0x087F6B to 0xF4F7F8, // primary text/icon on background
            0x18794E to 0xFFFFFF, 0x18794E to 0xF4F7F8, // success
            0x98600D to 0xFFFFFF, 0x98600D to 0xF4F7F8, // warning
            0xB42332 to 0xFFFFFF, 0xB42332 to 0xF4F7F8, // error text
            0xB54768 to 0xFFFFFF, 0xB54768 to 0xF4F7F8, // favorite
        )
        val dark = listOf(
            0x06231F to 0x20B99A, // onPrimary on primary
            0xEAF1F3 to 0x0B1218, // onBackground on background
            0xE4ECEF to 0x121F29, // onSurface on surface
            0xE4ECEF to 0x1B2B36, // onSurface on surfaceElevated
            0xA8B7BF to 0x121F29, // secondary text on surface
            0xA8B7BF to 0x1B2B36, // secondary text on surfaceElevated
            0xA8B7BF to 0x172630, // secondary text on surfaceVariant (inputs)
            0xEAF1F3 to 0x123D37, // onPrimaryContainer on primaryContainer
            0x0B1218 to 0xE36D76, // onError on error
            0x20B99A to 0x121F29, 0x20B99A to 0x0B1218, // primary text/icon
            0x45B987 to 0x121F29, 0x45B987 to 0x0B1218, // success
            0xE5A84B to 0x121F29, 0xE5A84B to 0x0B1218, // warning
            0xE36D76 to 0x121F29, 0xE36D76 to 0x0B1218, // error text
            0xE58AA4 to 0x121F29, 0xE58AA4 to 0x0B1218, // favorite
        )
        (light + dark).forEach { (fg, bg) ->
            val c = contrast(fg, bg)
            assertTrue("contrast ${fg.toString(16)} on ${bg.toString(16)} = $c", c >= 4.5)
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
