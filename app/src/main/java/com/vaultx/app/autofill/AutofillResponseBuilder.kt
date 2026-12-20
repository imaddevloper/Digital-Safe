package com.vaultx.app.autofill

import android.content.Context
import android.os.Build
import android.service.autofill.Dataset
import android.service.autofill.FillResponse
import android.service.autofill.SaveInfo
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.vaultx.app.R
import com.vaultx.app.domain.model.LoginEntry

/**
 * Shared helper for constructing safe Autofill [RemoteViews] presentations and [FillResponse]s.
 * Never places passwords in presentations, labels, or subtitles.
 */
@RequiresApi(Build.VERSION_CODES.O)
object AutofillResponseBuilder {

    fun buildPresentation(context: Context, title: String, subtitle: String): RemoteViews {
        return RemoteViews(context.packageName, R.layout.item_autofill_suggestion).apply {
            setTextViewText(R.id.autofill_title, title)
            setTextViewText(R.id.autofill_subtitle, subtitle)
        }
    }

    fun buildCredentialDataset(
        context: Context,
        entry: LoginEntry,
        form: ParsedLoginForm,
    ): Dataset? {
        val identifier = entry.username.ifBlank { entry.email }
        val maskedSubtitle = if (identifier.isNotEmpty()) {
            AutofillDomainMatcher.maskIdentifier(identifier)
        } else {
            context.getString(R.string.app_name)
        }
        val presentation = buildPresentation(context, entry.title, maskedSubtitle)

        @Suppress("DEPRECATION")
        val builder = Dataset.Builder()
        var attachedAny = false

        if (identifier.isNotEmpty()) {
            val value = AutofillValue.forText(identifier)
            for (id in form.usernameIds) {
                builder.setValue(id, value, presentation)
                attachedAny = true
            }
        }
        if (entry.password.isNotEmpty()) {
            val pwValue = AutofillValue.forText(entry.password)
            for (id in form.passwordIds) {
                builder.setValue(id, pwValue, presentation)
                attachedAny = true
            }
        }
        return if (attachedAny) builder.build() else null
    }

    fun buildUnlockedFillResponse(
        context: Context,
        entries: List<LoginEntry>,
        form: ParsedLoginForm,
    ): FillResponse? {
        val matches = AutofillDomainMatcher.findMatches(entries, form.webDomain, form.packageName)
        val responseBuilder = FillResponse.Builder()
        var added = 0
        for (entry in matches) {
            val dataset = buildCredentialDataset(context, entry, form) ?: continue
            responseBuilder.addDataset(dataset)
            added++
        }
        var hasSaveInfo = false
        if (form.passwordIds.isNotEmpty() && form.packageName != context.packageName) {
            val saveBuilder = SaveInfo.Builder(
                SaveInfo.SAVE_DATA_TYPE_PASSWORD,
                form.passwordIds.toTypedArray(),
            )
            if (form.usernameIds.isNotEmpty()) {
                saveBuilder.setOptionalIds(form.usernameIds.toTypedArray())
            }
            responseBuilder.setSaveInfo(saveBuilder.build())
            hasSaveInfo = true
        }
        return if (added > 0 || hasSaveInfo) responseBuilder.build() else null
    }
}
