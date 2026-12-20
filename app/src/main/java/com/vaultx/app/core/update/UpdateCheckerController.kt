package com.vaultx.app.core.update

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coordinates single-flight update checks, retry cooldown after temporary failures,
 * and session-scoped dismissal.
 *
 * - Only a completed [UpdateCheckResult.UpdateAvailable] or [UpdateCheckResult.UpToDate]
 *   marks the session check as successfully completed.
 * - Temporary failures ([UpdateCheckResult.Ignored] or exceptions) record a cooldown
 *   timestamp so a later attempt is permitted once [retryCooldownMs] expires, without
 *   clearing any previously valid [UpdateUiState.Available] state.
 * - Dismissing a version hides only that version (and lower) during the session;
 *   a genuinely higher version remains discoverable.
 */
class UpdateCheckerController(
    private val checkAction: suspend () -> UpdateCheckResult,
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val retryCooldownMs: Long = DEFAULT_RETRY_COOLDOWN_MS,
) {
    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val completedSuccessfully = AtomicBoolean(false)
    private val inFlight = AtomicBoolean(false)

    @Volatile
    private var lastFailureAtMs: Long? = null

    @Volatile
    private var dismissedVersion: SemanticVersion? = null

    fun checkIfEligible(scope: CoroutineScope) {
        if (completedSuccessfully.get()) return
        if (inFlight.get()) return
        if (!isCooldownExpired()) return
        scope.launch {
            performCheck()
        }
    }

    /** Backwards-compatible entry point delegating to [checkIfEligible]. */
    fun checkOnceIfNeeded(scope: CoroutineScope) = checkIfEligible(scope)

    suspend fun performCheck(): UpdateCheckResult {
        if (!inFlight.compareAndSet(false, true)) {
            return UpdateCheckResult.Ignored("check_in_progress")
        }
        return try {
            val result = checkAction()
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    completedSuccessfully.set(true)
                    lastFailureAtMs = null
                    val suppressed = dismissedVersion
                    if (suppressed == null || result.release.version > suppressed) {
                        _state.value = UpdateUiState.Available(result.release)
                    }
                }
                UpdateCheckResult.UpToDate -> {
                    completedSuccessfully.set(true)
                    lastFailureAtMs = null
                }
                is UpdateCheckResult.Ignored -> {
                    lastFailureAtMs = clockMs()
                }
            }
            result
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            lastFailureAtMs = clockMs()
            UpdateCheckResult.Ignored("check_failed")
        } finally {
            inFlight.set(false)
        }
    }

    fun dismissCurrent() {
        val current = _state.value as? UpdateUiState.Available ?: return
        val existing = dismissedVersion
        if (existing == null || current.release.version > existing) {
            dismissedVersion = current.release.version
        }
        _state.value = UpdateUiState.Idle
    }

    private fun isCooldownExpired(): Boolean {
        val lastFailure = lastFailureAtMs ?: return true
        val elapsed = clockMs() - lastFailure
        return elapsed < 0L || elapsed >= retryCooldownMs
    }

    companion object {
        const val DEFAULT_RETRY_COOLDOWN_MS = 5 * 60 * 1000L
    }
}
