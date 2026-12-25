package app.kanap.util

import android.view.KeyEvent
import androidx.annotation.CheckResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisallowComposableCalls
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.Flow

@Composable
fun <T> ObserveAsEvents(flow: Flow<T>, onEvent: (T) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(flow, lifecycleOwner.lifecycle) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { flow.collect(onEvent) }
    }
}

private val DPadEventsKeyCodes =
    listOf(
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT,
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_SYSTEM_NAVIGATION_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_SYSTEM_NAVIGATION_DOWN,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER,
    )

/**
 * Handles horizontal (Left & Right) D-Pad Keys and consumes the event(s) so that the focus doesn't
 * accidentally move to another element.
 */
fun Modifier.handleDPadKeyEvents(
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
    onEnter: (() -> Unit)? = null,
) = onPreviewKeyEvent {
    fun onActionUp(block: () -> Unit) {
        if (it.nativeKeyEvent.action == KeyEvent.ACTION_UP) block()
    }

    if (DPadEventsKeyCodes.contains(it.nativeKeyEvent.keyCode)) {
        when (it.nativeKeyEvent.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT -> {
                onLeft?.apply {
                    onActionUp(::invoke)
                    return@onPreviewKeyEvent true
                }
            }
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT -> {
                onRight?.apply {
                    onActionUp(::invoke)
                    return@onPreviewKeyEvent true
                }
            }
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                onEnter?.apply {
                    onActionUp(::invoke)
                    return@onPreviewKeyEvent true
                }
            }
        }
    }
    false
}

/** Handles all D-Pad Keys */
fun Modifier.handleDPadKeyEvents(
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
    onUp: (() -> Unit)? = null,
    onDown: (() -> Unit)? = null,
    onEnter: (() -> Unit)? = null,
) = onKeyEvent {
    if (
        DPadEventsKeyCodes.contains(it.nativeKeyEvent.keyCode) &&
            it.nativeKeyEvent.action == KeyEvent.ACTION_UP
    ) {
        when (it.nativeKeyEvent.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT -> {
                onLeft?.invoke().also {
                    return@onKeyEvent true
                }
            }
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT -> {
                onRight?.invoke().also {
                    return@onKeyEvent true
                }
            }
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_UP -> {
                onUp?.invoke().also {
                    return@onKeyEvent true
                }
            }
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_DOWN -> {
                onDown?.invoke().also {
                    return@onKeyEvent true
                }
            }
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                onEnter?.invoke().also {
                    return@onKeyEvent true
                }
            }
        }
    }
    false
}

/**
 * Navigates to [route]: if an equal key is already present on the back stack, the back stack is
 * truncated to it (everything above it is popped); otherwise, [route] is pushed.
 */
fun <T : NavKey> NavBackStack<T>.navigateOrReuse(route: T) {
    val index = indexOf(route)
    if (index >= 0) {
        truncateTo(index + 1)
    } else {
        add(route)
    }
}

/**
 * Removes keys from the top of the back stack until only [size] keys remain. Does nothing if the
 * back stack already contains [size] keys or fewer.
 */
fun <T : NavKey> NavBackStack<T>.truncateTo(size: Int) {
    while (this.size > size) {
        removeAt(lastIndex)
    }
}

/**
 * Returns an action that only runs [calculation] while the nearest entry's lifecycle is in the
 * `RESUMED` state. This mirrors the former Navigation 2 `safeNavigate` guard, preventing navigation
 * while a transition is still in progress.
 *
 * This is the argument-taking companion to [androidx.lifecycle.compose.dropUnlessResumed], which
 * only accepts a `() -> Unit`. Call it from within a navigation entry so it observes that entry's
 * [Lifecycle] rather than the host/`NavDisplay` lifecycle.
 */
@CheckResult
@Composable
fun <T> resumedAction(calculation: @DisallowComposableCalls (T) -> Unit): (T) -> Unit {
    val lifecycleOwner = LocalLifecycleOwner.current
    return { argument ->
        if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.RESUMED) {
            calculation(argument)
        }
    }
}

@CheckResult
@Composable
fun <T, U> resumedAction(calculation: @DisallowComposableCalls (T, U) -> Unit): (T, U) -> Unit {
    val lifecycleOwner = LocalLifecycleOwner.current
    return { t, u ->
        if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.RESUMED) {
            calculation(t, u)
        }
    }
}

@CheckResult
@Composable
fun <T, U, V> resumedAction(
    calculation: @DisallowComposableCalls (T, U, V) -> Unit,
): (T, U, V) -> Unit {
    val lifecycleOwner = LocalLifecycleOwner.current
    return { t, u, v ->
        if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.RESUMED) {
            calculation(t, u, v)
        }
    }
}
