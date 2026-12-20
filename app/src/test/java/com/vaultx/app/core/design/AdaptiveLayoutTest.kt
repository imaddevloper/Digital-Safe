package com.vaultx.app.core.design

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun resolveAdaptiveLayoutSpec_mapsCompactMediumExpandedBreakpoints() {
        val compact = resolveAdaptiveLayoutSpec(360)
        assertEquals(WindowWidthTier.Compact, compact.widthTier)
        assertFalse(compact.useNavigationRail)
        assertEquals(Dimens.MaxContentWidth, compact.contentMaxWidth)

        val medium = resolveAdaptiveLayoutSpec(600)
        assertEquals(WindowWidthTier.Medium, medium.widthTier)
        assertTrue(medium.useNavigationRail)
        assertEquals(640.dp, medium.contentMaxWidth)

        val expanded = resolveAdaptiveLayoutSpec(840)
        assertEquals(WindowWidthTier.Expanded, expanded.widthTier)
        assertTrue(expanded.useNavigationRail)
        assertEquals(720.dp, expanded.contentMaxWidth)
    }
}
