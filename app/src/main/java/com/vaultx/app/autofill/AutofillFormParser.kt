package com.vaultx.app.autofill

import android.app.assist.AssistStructure
import android.os.Build
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi

data class ParsedLoginForm(
    val usernameIds: List<AutofillId>,
    val passwordIds: List<AutofillId>,
    val webDomain: String?,
    val packageName: String?,
) {
    val allTargetIds: List<AutofillId> get() = (usernameIds + passwordIds).distinct()
    val hasTargets: Boolean get() = usernameIds.isNotEmpty() || passwordIds.isNotEmpty()
}

/**
 * Safely traverses an [AssistStructure] to identify login username/email and password fields.
 * Holds no static references to structures, nodes, or contexts.
 */
@RequiresApi(Build.VERSION_CODES.O)
object AutofillFormParser {

    fun parse(structure: AssistStructure): ParsedLoginForm {
        val usernameIds = ArrayList<AutofillId>()
        val passwordIds = ArrayList<AutofillId>()
        var webDomain: String? = null
        val packageName = structure.activityComponent?.packageName

        for (i in 0 until structure.windowNodeCount) {
            val windowNode = structure.getWindowNodeAt(i)
            val root = windowNode.rootViewNode ?: continue
            val result = traverse(root, usernameIds, passwordIds, webDomain)
            if (webDomain == null && result != null) {
                webDomain = result
            }
        }

        return ParsedLoginForm(
            usernameIds = usernameIds,
            passwordIds = passwordIds,
            webDomain = webDomain,
            packageName = packageName,
        )
    }

    /**
     * Extracts submitted login values from every chronological save context. This supports
     * sites that collect the identifier and password on separate screens.
     */
    fun extractCredential(structures: List<AssistStructure>): ExtractedCredential {
        if (structures.isEmpty()) return ExtractedCredential("", "", "", null, null)
        return AutofillSaveHelper.mergeContexts(structures.map(::extractCredential))
    }

    /** Extracts submitted login field values from one [AssistStructure]. */
    fun extractCredential(structure: AssistStructure): ExtractedCredential {
        var username = ""
        var email = ""
        var password = ""
        var webDomain: String? = null
        val packageName = structure.activityComponent?.packageName

        fun walk(node: AssistStructure.ViewNode) {
            if (webDomain == null && !node.webDomain.isNullOrBlank()) {
                webDomain = node.webDomain
            }
            val afValue = node.autofillValue
            if (afValue != null && afValue.isText) {
                val text = afValue.textValue?.toString().orEmpty()
                if (text.isNotEmpty()) {
                    val htmlAttrs = extractHtmlAttributes(node)
                    val signals = FieldSignals(
                        autofillHints = node.autofillHints?.toList().orEmpty(),
                        htmlAutocomplete = htmlAttrs.autocomplete,
                        htmlInputType = htmlAttrs.type,
                        inputType = node.inputType,
                        isEditable = node.visibility == View.VISIBLE && node.isEnabled,
                        isPasswordClassHint = false,
                        resourceIdEntry = node.idEntry,
                        hintText = node.hint,
                    )
                    when (AutofillFieldClassifier.classify(signals)) {
                        AutofillFieldKind.PASSWORD -> if (password.isEmpty()) password = text
                        AutofillFieldKind.EMAIL -> if (email.isEmpty()) email = text
                        AutofillFieldKind.USERNAME -> if (username.isEmpty()) username = text
                        AutofillFieldKind.NONE -> Unit
                    }
                }
            }
            for (i in 0 until node.childCount) {
                node.getChildAt(i)?.let(::walk)
            }
        }

        for (i in 0 until structure.windowNodeCount) {
            structure.getWindowNodeAt(i).rootViewNode?.let(::walk)
        }
        return ExtractedCredential(
            username = username,
            email = email,
            password = password,
            webDomain = webDomain,
            packageName = packageName,
        )
    }

    private fun traverse(
        node: AssistStructure.ViewNode,
        usernameIds: MutableList<AutofillId>,
        passwordIds: MutableList<AutofillId>,
        currentDomain: String?,
    ): String? {
        var foundDomain = currentDomain
        val nodeDomain = node.webDomain
        if (foundDomain == null && !nodeDomain.isNullOrBlank()) {
            foundDomain = nodeDomain
        }

        val autofillId = node.autofillId
        if (autofillId != null && node.autofillType == View.AUTOFILL_TYPE_TEXT) {
            val htmlAttrs = extractHtmlAttributes(node)
            val isEditable = node.visibility == View.VISIBLE && node.isEnabled
            val signals = FieldSignals(
                autofillHints = node.autofillHints?.toList().orEmpty(),
                htmlAutocomplete = htmlAttrs.autocomplete,
                htmlInputType = htmlAttrs.type,
                inputType = node.inputType,
                isEditable = isEditable,
                isPasswordClassHint = false,
                resourceIdEntry = node.idEntry,
                hintText = node.hint,
            )
            when (AutofillFieldClassifier.classify(signals)) {
                AutofillFieldKind.PASSWORD -> passwordIds += autofillId
                AutofillFieldKind.USERNAME,
                AutofillFieldKind.EMAIL -> usernameIds += autofillId
                AutofillFieldKind.NONE -> Unit
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChildAt(i) ?: continue
            foundDomain = traverse(child, usernameIds, passwordIds, foundDomain)
        }
        return foundDomain
    }

    private data class HtmlAttrs(val autocomplete: String?, val type: String?)

    private fun extractHtmlAttributes(node: AssistStructure.ViewNode): HtmlAttrs {
        val info = node.htmlInfo ?: return HtmlAttrs(null, null)
        val attrs = info.attributes ?: return HtmlAttrs(null, null)
        var autocomplete: String? = null
        var type: String? = null
        for (pair in attrs) {
            val key = pair.first?.lowercase() ?: continue
            val value = pair.second
            when (key) {
                "autocomplete" -> autocomplete = value
                "type" -> type = value
            }
        }
        return HtmlAttrs(autocomplete, type)
    }
}
