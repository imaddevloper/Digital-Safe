package com.vaultx.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.vaultx.app.app.MainActivity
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
        rule.onNodeWithText(context.getString(R.string.create_my_vault)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.backup_restore)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.language_arabic)).performClick()
    }
}
