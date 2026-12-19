package com.vaultx.app.core

import com.vaultx.app.core.security.SessionAutoLockController
import com.vaultx.app.core.storage.AutoLockTimeout
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.*
import org.junit.Test

class SessionAutoLockControllerTest {

    @Test fun immediateAndScreenOffLockImmediately() {
        var now = 1000L
        var locks = 0
        val scope = TestScope(StandardTestDispatcher())
        val controller = SessionAutoLockController(scope, onLock = { locks++ }, elapsedClock = { now })

        controller.onAppBackgrounded(AutoLockTimeout.IMMEDIATE)
        assertEquals(1, locks)

        controller.onScreenOff(lockOnScreenOff = false)
        assertEquals(1, locks)
        controller.onScreenOff(lockOnScreenOff = true)
        assertEquals(2, locks)
    }

    @Test fun timedTimeoutLocksAfterElapsed_notBefore() {
        var now = 10_000L
        var locks = 0
        val dispatcher = StandardTestDispatcher()
        val scope = TestScope(dispatcher)
        val controller = SessionAutoLockController(scope, onLock = { locks++ }, elapsedClock = { now })

        controller.onAppBackgrounded(AutoLockTimeout.SECONDS_30)
        now += 20_000L
        controller.onAppForegrounded(AutoLockTimeout.SECONDS_30)
        assertEquals(0, locks)

        controller.onAppBackgrounded(AutoLockTimeout.SECONDS_30)
        scope.advanceTimeBy(30_000L)
        scope.runCurrent()
        assertEquals(1, locks)

        // Also locks if process resumes after elapsed >= timeout even if timer hadn't fired
        controller.onAppBackgrounded(AutoLockTimeout.MINUTE_1)
        now += 65_000L
        controller.onAppForegrounded(AutoLockTimeout.MINUTE_1)
        assertEquals(2, locks)
    }

    @Test fun manualTimeoutNeverAutoLocksOnBackground() {
        var now = 0L
        var locks = 0
        val scope = TestScope(StandardTestDispatcher())
        val controller = SessionAutoLockController(scope, onLock = { locks++ }, elapsedClock = { now })
        controller.onAppBackgrounded(AutoLockTimeout.MANUAL)
        now += 999_999L
        controller.onAppForegrounded(AutoLockTimeout.MANUAL)
        assertEquals(0, locks)
    }
}
