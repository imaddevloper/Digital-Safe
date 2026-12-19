package com.vaultx.app

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.vaultx.app.app.MainActivity
import com.vaultx.app.core.design.VaultXTheme
import com.vaultx.app.core.design.layoutDirectionFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Smoke UI tests covering onboarding entry points and language switching (spec 51.2, 51.3).
 * Runs on an Android device or emulator (`connectedDebugAndroidTest`).
 */
class VaultXUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun welcomeScreen_showsCreateAndRestoreAndLanguageToggle() {
        val context = rule.activity
        // The branded splash is shown for ~5s on a fresh process before routing to Welcome.
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText(context.getString(R.string.create_my_vault)).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText(context.getString(R.string.create_my_vault)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.backup_restore)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.language_arabic)).performClick()
    }
}

/** Layout direction follows the app language: Arabic mirrors the structure, English does not. */
class LayoutDirectionStabilityTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun layoutDirection_followsLanguage() {
        assertEquals(LayoutDirection.Rtl, layoutDirectionFor("ar"))
        assertEquals(LayoutDirection.Ltr, layoutDirectionFor("en"))
    }

    @Test
    fun explicitDirection_overridesLanguage() {
        var direction: LayoutDirection? = null
        rule.setContent { VaultXTheme(layoutDirection = LayoutDirection.Ltr) { direction = LocalLayoutDirection.current } }
        rule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, direction)
    }
}
