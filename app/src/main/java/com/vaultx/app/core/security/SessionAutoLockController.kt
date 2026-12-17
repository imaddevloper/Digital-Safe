package com.vaultx.app.core.security

import com.vaultx.app.core.storage.AutoLockTimeout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Coordinates auto-lock timeouts, backgrounding, and screen-off locking (spec 12.3, 12.4).
 * Uses elapsed wall-independent monotonic clock [elapsedClock] (e.g. SystemClock.elapsedRealtime).
 */
class SessionAutoLockController(
    private val scope: CoroutineScope,
    private val onLock: () -> Unit,
    private val elapsedClock: () -> Long,
) {
    private var backgroundedAt: Long? = null
    private var timerJob: Job? = null

    fun onAppBackgrounded(timeout: AutoLockTimeout) {
        cancelTimer()
        when (timeout) {
            AutoLockTimeout.MANUAL -> backgroundedAt = null
            AutoLockTimeout.IMMEDIATE -> {
                backgroundedAt = null
                onLock()
            }
            else -> {
                backgroundedAt = elapsedClock()
                timerJob = scope.launch {
                    delay(timeout.millis)
                    backgroundedAt = null
                    onLock()
                }
            }
        }
    }

    fun onAppForegrounded(timeout: AutoLockTimeout) {
        cancelTimer()
        val bgAt = backgroundedAt
        backgroundedAt = null
        if (bgAt != null && timeout.millis >= 0L && (elapsedClock() - bgAt) >= timeout.millis) {
            onLock()
        }
    }

    fun onScreenOff(lockOnScreenOff: Boolean) {
        if (lockOnScreenOff) {
            cancelTimer()
            backgroundedAt = null
            onLock()
        }
    }

    private fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
    }
}
