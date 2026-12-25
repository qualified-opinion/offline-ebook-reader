package com.jan.offlinereader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge

/** Long enough for a slow page, short enough that falling asleep doesn't drain the battery. */
internal const val AWAKE_MILLIS = 10 * 60 * 1000L

internal fun touchSignals() = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

/** Notices touches without taking them, so taps, scrolling and pinching work as before. */
internal fun Modifier.noticeTouches(touches: MutableSharedFlow<Unit>): Modifier = pointerInput(touches) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Press || event.type == PointerEventType.Release) touches.tryEmit(Unit)
        }
    }
}

/** Asks for the screen to stay on at every sign of reading, until [idleMillis] pass without another. */
internal suspend fun stayAwake(signs: Flow<Any?>, idleMillis: Long = AWAKE_MILLIS, keepOn: (Boolean) -> Unit) {
    try { signs.collectLatest { keepOn(true); delay(idleMillis); keepOn(false) } }
    finally { keepOn(false) }
}

/** Keeps the screen on while the reader is in front. [place] changes as the reader moves through the book. */
@Composable
internal fun KeepScreenOnWhileReading(touches: Flow<Unit>, place: () -> Any?) {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(view, lifecycleOwner, touches) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            stayAwake(merge(touches, snapshotFlow(place))) { view.keepScreenOn = it }
        }
    }
}
