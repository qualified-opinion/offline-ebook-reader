package com.jan.offlinereader

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KeepAwakeTest {
    @Test fun screenStaysOnUntilReadingStops() = runTest {
        val touches = touchSignals()
        var on = false
        val job = launch { stayAwake(touches, idleMillis = 1000) { on = it } }
        runCurrent()
        touches.tryEmit(Unit); runCurrent()
        assertTrue(on)
        // Another sign of reading starts the wait again.
        advanceTimeBy(900); touches.tryEmit(Unit); runCurrent()
        advanceTimeBy(900); runCurrent()
        assertTrue(on)
        advanceTimeBy(101); runCurrent()
        assertFalse(on)
        // Picking the book up again keeps the screen on again.
        touches.tryEmit(Unit); runCurrent()
        assertTrue(on)
        job.cancelAndJoin()
    }

    @Test fun leavingTheBookLetsTheScreenSleep() = runTest {
        val touches = touchSignals()
        var on = false
        val job = launch { stayAwake(touches) { on = it } }
        runCurrent()
        touches.tryEmit(Unit); runCurrent()
        assertTrue(on)
        job.cancelAndJoin()
        assertFalse(on)
    }
}
