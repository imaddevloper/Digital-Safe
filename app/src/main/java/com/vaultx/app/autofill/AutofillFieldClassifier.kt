package com.vaultx.app.autofill

import java.util.Locale

enum class AutofillFieldKind { USERNAME, EMAIL, PASSWORD, NONE }

/**
 * Pure, conservative field classification signals extracted from a `ViewNode`.
 * Unit-testable without the Android framework.
 */
data class FieldSignals(
    val autofillHints: List<String> = emptyList(),
    val htmlAutocomplete: String? = null,
    val htmlInputType: String? = null,
    val inputType: Int = 0,
    val isEditable: Boolean = true,
    val isPasswordClassHint: Boolean = false,
    val resourceIdEntry: String? = null,
    val hintText: String? = null,
)

object AutofillFieldClassifier {
    // Android InputType constants (duplicated as pure ints so this file stays JVM-testable)
    const val TYPE_MASK_CLASS = 0x0000000F
    const val TYPE_MASK_VARIATION = 0x00000FF0
    const val TYPE_CLASS_TEXT = 0x00000001
    const val TYPE_CLASS_NUMBER = 0x00000002

    const val TYPE_TEXT_VARIATION_URI = 0x00000010
    const val TYPE_TEXT_VARIATION_EMAIL_ADDRESS = 0x00000020
    const val TYPE_TEXT_VARIATION_PASSWORD = 0x00000080
    const val TYPE_TEXT_VARIATION_VISIBLE_PASSWORD = 0x00000090
    const val TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS = 0x000000D0
    const val TYPE_TEXT_VARIATION_WEB_PASSWORD = 0x000000E0
    const val TYPE_NUMBER_VARIATION_PASSWORD = 0x00000010

    private val EXCLUDED_KEYWORDS = listOf(
        "otp", "one-time", "onetime", "2fa", "totp", "verification", "verify", "captcha",
        "search", "query", "cvv", "cvc", "cc-", "card", "credit", "iban", "routing",
        "postal", "zip", "address", "phone", "tel", "sms", "pin",
    )

    // Never offer an existing saved password in registration, change-password, or confirmation inputs.
    private val NEW_OR_CONFIRM_PASSWORD_KEYWORDS = listOf(
        "new-password", "newpassword", "new_password", "create password", "create_password",
        "confirm-password", "confirmpassword", "confirm_password", "confirm password",
        "repeat-password", "repeatpassword", "repeat_password", "repeat password",
        "retype-password", "retype_password", "retype password", "re-enter password",
        "كلمة مرور جديدة", "تأكيد كلمة المرور", "إعادة كلمة المرور",
    )

    private val CURRENT_PASSWORD_HINTS = setOf("password", "current-password", "currentpassword")
    private val NEW_PASSWORD_HINTS = setOf("newpassword", "new-password", "confirmpassword", "confirm-password")
    private val EMAIL_HINTS = setOf("emailaddress", "email", "email_address")
    private val USERNAME_HINTS = setOf("username", "login", "user")

    fun classify(signals: FieldSignals): AutofillFieldKind {
        if (!signals.isEditable) return AutofillFieldKind.NONE

        val normalizedHints = signals.autofillHints.map { it.trim().lowercase(Locale.ROOT) }
        val auto = signals.htmlAutocomplete?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val htmlType = signals.htmlInputType?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val resId = signals.resourceIdEntry?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val hint = signals.hintText?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val combinedMeta = "$resId $hint"

        // 0. Always reject new-password, password-creation, and confirmation fields.
        if (normalizedHints.any { it in NEW_PASSWORD_HINTS } ||
            auto == "new-password" ||
            NEW_OR_CONFIRM_PASSWORD_KEYWORDS.any { combinedMeta.contains(it) }
        ) {
            return AutofillFieldKind.NONE
        }

        // 1. Reject OTP/payment/search metadata explicitly.
        if (normalizedHints.any { h -> h.contains("otp") || h.contains("creditcard") || h.contains("postal") } ||
            auto.contains("one-time-code") || auto.startsWith("cc-") || htmlType == "search"
        ) {
            return AutofillFieldKind.NONE
        }

        // 2. Explicit platform autofill hints for login fields.
        if (normalizedHints.any { it in CURRENT_PASSWORD_HINTS }) return AutofillFieldKind.PASSWORD
        if (normalizedHints.any { it in EMAIL_HINTS }) return AutofillFieldKind.EMAIL
        if (normalizedHints.any { it in USERNAME_HINTS }) return AutofillFieldKind.USERNAME

        // 3. HTML autocomplete / input type metadata
        if (auto == "current-password" || htmlType == "password") {
            return AutofillFieldKind.PASSWORD
        }
        if (auto == "email" || htmlType == "email") {
            return AutofillFieldKind.EMAIL
        }
        if (auto == "username") {
            return AutofillFieldKind.USERNAME
        }

        // 4. Reject obvious non-login fields (search, OTP, PIN pads, payment cards, etc.)
        if (EXCLUDED_KEYWORDS.any { combinedMeta.contains(it) }) {
            return AutofillFieldKind.NONE
        }

        // 5. Conservative InputType signals
        val inputClass = signals.inputType and TYPE_MASK_CLASS
        val variation = signals.inputType and TYPE_MASK_VARIATION
        if (inputClass == TYPE_CLASS_NUMBER && variation == TYPE_NUMBER_VARIATION_PASSWORD) {
            // Numeric PIN fields without an explicit password hint are excluded.
            return AutofillFieldKind.NONE
        }
        if (inputClass == TYPE_CLASS_TEXT) {
            when (variation) {
                TYPE_TEXT_VARIATION_PASSWORD,
                TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                TYPE_TEXT_VARIATION_WEB_PASSWORD -> return AutofillFieldKind.PASSWORD
                TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> return AutofillFieldKind.EMAIL
            }
        }
        if (signals.isPasswordClassHint) {
            return AutofillFieldKind.PASSWORD
        }

        // 6. Secondary resource ID / hint signals (conservative exact/token checks)
        if (resId.contains("password") || resId == "pass" || hint.contains("password")) {
            return AutofillFieldKind.PASSWORD
        }
        if (resId.contains("email") || hint.contains("email")) {
            return AutofillFieldKind.EMAIL
        }
        if (resId.contains("username") || resId == "user_name" || resId == "login_id" || hint.contains("username")) {
            return AutofillFieldKind.USERNAME
        }

        return AutofillFieldKind.NONE
    }
}
