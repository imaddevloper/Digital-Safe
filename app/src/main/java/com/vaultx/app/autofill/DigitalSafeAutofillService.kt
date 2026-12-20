package com.vaultx.app.autofill

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import androidx.annotation.RequiresApi
import com.vaultx.app.R
import com.vaultx.app.app.VaultXApplication
import com.vaultx.app.domain.model.VaultState
import kotlinx.coroutines.runBlocking
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Native Android Autofill Framework provider (API 26+).
 *
 * Security invariants:
 * - Never stores master password, DEK, or decrypted credentials in service fields or caches.
 * - Never uses AccessibilityService or clipboard fallbacks.
 * - When locked, returns ONLY an authentication prompt without exposing account names, counts, or secrets.
 * - Completes framework callbacks at most once and keeps queued work alive during orderly teardown.
 * - Credential saving is offered only through Android's explicit SaveInfo confirmation flow;
 *   values are persisted only while the vault is unlocked.
 */
@RequiresApi(Build.VERSION_CODES.O)
class DigitalSafeAutofillService : AutofillService() {

    private val workerLock = Any()
    @Volatile private var worker: ExecutorService? = null

    override fun onConnected() {
        super.onConnected()
        synchronized(workerLock) {
            if (worker == null || worker?.isShutdown == true) {
                worker = Executors.newSingleThreadExecutor()
            }
        }
    }

    override fun onDisconnected() {
        shutdownWorker()
        super.onDisconnected()
    }

    override fun onDestroy() {
        shutdownWorker()
        super.onDestroy()
    }

    private fun shutdownWorker() {
        synchronized(workerLock) {
            // Drain already accepted requests so their framework callbacks are not silently lost.
            worker?.shutdown()
            worker = null
        }
    }

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback,
    ) {
        val completed = AtomicBoolean(false)
        val cancelled = AtomicBoolean(false)

        fun completeSuccess(response: FillResponse?) {
            if (completed.compareAndSet(false, true)) {
                callback.onSuccess(response)
            }
        }

        fun completeFailure(message: String) {
            if (completed.compareAndSet(false, true)) {
                callback.onFailure(message)
            }
        }

        cancellationSignal.setOnCancelListener {
            cancelled.set(true)
            completeSuccess(null)
        }

        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null || cancelled.get()) {
            completeSuccess(null)
            return
        }

        val executor = synchronized(workerLock) {
            worker?.takeIf { !it.isShutdown && !it.isTerminated }
                ?: Executors.newSingleThreadExecutor().also { worker = it }
        }
        val appContext = applicationContext

        try {
            executor.execute {
                try {
                    if (cancelled.get()) {
                        completeSuccess(null)
                        return@execute
                    }
                    val form = AutofillFormParser.parse(structure)
                    if (!form.hasTargets || cancelled.get()) {
                        completeSuccess(null)
                        return@execute
                    }

                    // Never autofill into Digital Safe itself.
                    if (form.packageName == appContext.packageName) {
                        completeSuccess(null)
                        return@execute
                    }

                    val app = appContext as? VaultXApplication
                    if (app == null || cancelled.get()) {
                        completeSuccess(null)
                        return@execute
                    }

                    val response = when (val currentState = app.vaultService.state.value) {
                        is VaultState.Unlocked -> {
                            AutofillResponseBuilder.buildUnlockedFillResponse(
                                context = appContext,
                                entries = currentState.payload.entries,
                                form = form,
                            )
                        }
                        VaultState.Locked -> {
                            buildAuthRequiredResponse(appContext, form)
                        }
                    }

                    if (cancelled.get()) {
                        completeSuccess(null)
                    } else {
                        completeSuccess(response)
                    }
                } catch (_: Exception) {
                    if (cancelled.get()) {
                        completeSuccess(null)
                    } else {
                        completeFailure(getString(R.string.autofill_error_generic))
                    }
                }
            }
        } catch (_: RejectedExecutionException) {
            completeSuccess(null)
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        val completed = AtomicBoolean(false)
        fun finishSuccess() {
            if (completed.compareAndSet(false, true)) callback.onSuccess()
        }
        fun finishFailure(message: String) {
            if (completed.compareAndSet(false, true)) callback.onFailure(message)
        }

        val structures = request.fillContexts.mapNotNull { it.structure }
        if (structures.isEmpty()) {
            finishFailure(getString(R.string.autofill_save_invalid))
            return
        }

        val executor = synchronized(workerLock) {
            worker?.takeIf { !it.isShutdown && !it.isTerminated }
                ?: Executors.newSingleThreadExecutor().also { worker = it }
        }
        val appContext = applicationContext
        try {
            executor.execute {
                try {
                    val app = appContext as? VaultXApplication
                    if (app == null) {
                        finishFailure(getString(R.string.autofill_save_failed))
                        return@execute
                    }
                    val unlocked = app.vaultService.state.value as? VaultState.Unlocked
                    if (unlocked == null) {
                        finishFailure(getString(R.string.autofill_save_requires_unlock))
                        return@execute
                    }
                    // SaveRequest may contain multiple FillContexts for multi-step login forms.
                    val credential = AutofillFormParser.extractCredential(structures)
                    if (!AutofillSaveHelper.isValidForSave(credential, appContext.packageName)) {
                        finishFailure(getString(R.string.autofill_save_invalid))
                        return@execute
                    }
                    val duplicate = AutofillSaveHelper.findExactDuplicate(unlocked.payload.entries, credential)
                    if (duplicate != null) {
                        finishSuccess()
                        return@execute
                    }
                    val appLabel = credential.packageName?.takeIf { it.isNotBlank() }?.let { pkg ->
                        runCatching {
                            val pm = appContext.packageManager
                            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                        }.getOrNull()
                    }
                    val entry = AutofillSaveHelper.buildLoginEntry(
                        credential = credential,
                        id = UUID.randomUUID().toString(),
                        nowMs = System.currentTimeMillis(),
                        fallbackAppLabel = appLabel,
                    )
                    val saved = runBlocking { app.vaultService.saveEntry(entry) }
                    if (saved) {
                        finishSuccess()
                    } else {
                        finishFailure(getString(R.string.autofill_save_failed))
                    }
                } catch (_: Exception) {
                    finishFailure(getString(R.string.autofill_save_failed))
                }
            }
        } catch (_: RejectedExecutionException) {
            finishFailure(getString(R.string.autofill_save_failed))
        }
    }

    private fun buildAuthRequiredResponse(
        context: android.content.Context,
        form: ParsedLoginForm,
    ): FillResponse? {
        val targetIds = form.allTargetIds.toTypedArray()
        if (targetIds.isEmpty()) return null

        val authIntent = Intent(context, AutofillAuthActivity::class.java).apply {
            putExtra(AutofillAuthActivity.EXTRA_WEB_DOMAIN, form.webDomain)
            putExtra(AutofillAuthActivity.EXTRA_PACKAGE_NAME, form.packageName)
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_USERNAME_IDS, ArrayList(form.usernameIds))
            putParcelableArrayListExtra(AutofillAuthActivity.EXTRA_PASSWORD_IDS, ArrayList(form.passwordIds))
        }
        val flags = PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE
        val sender = PendingIntent.getActivity(context, AUTH_REQUEST_CODE, authIntent, flags).intentSender

        val presentation = AutofillResponseBuilder.buildPresentation(
            context = context,
            title = context.getString(R.string.autofill_unlock_title),
            subtitle = context.getString(R.string.autofill_unlock_subtitle),
        )
        return FillResponse.Builder()
            .setAuthentication(targetIds, sender, presentation)
            .build()
    }

    private companion object {
        const val AUTH_REQUEST_CODE = 4201
    }
}
