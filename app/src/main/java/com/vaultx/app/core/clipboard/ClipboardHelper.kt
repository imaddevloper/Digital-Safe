package com.vaultx.app.core.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle

/**
 * Copies only on explicit user action, flags the clip as sensitive (API 33+), and tries to clear it
 * later ONLY if it is still VaultX's clip. Clearing is best effort: it needs the process alive and
 * Android may restrict background clipboard access, so no guarantee is claimed (spec 41.1).
 */
object ClipboardHelper {
    private const val LABEL = "Digital Safe"
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null

    fun copySensitive(context: Context, text: String, clearAfterMillis: Long = 30_000) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(LABEL, text)
        if (Build.VERSION.SDK_INT >= 33) {
            clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        }
        cm.setPrimaryClip(clip)
        pending?.let(handler::removeCallbacks)
        pending = null
        if (clearAfterMillis > 0L) {
            val app = context.applicationContext
            pending = Runnable { clearIfOurs(app) }.also { handler.postDelayed(it, clearAfterMillis) }
        }
    }

    private fun clearIfOurs(context: Context) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            if (cm.primaryClipDescription?.label == LABEL) {
                if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip()
                else cm.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        } catch (_: SecurityException) { /* platform restriction: leave it */ }
    }
}
