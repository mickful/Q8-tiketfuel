package com.tollot.tiketfuel.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

/**
 * While the calling screen is shown: FLAG_SECURE blocks screenshots, screen recording and the
 * preview in recent apps; with [keepScreenOn] the screen also stays on. Both are removed
 * when the last screen asking for them leaves: during a navigation cross-fade the next screen
 * enters before the previous one is disposed. Use it on every screen that shows a PIN in clear.
 */
@Composable
fun SecureWindow(keepScreenOn: Boolean = false) {
    val activity = LocalContext.current.findActivity()
    val view = LocalView.current
    DisposableEffect(activity, view, keepScreenOn) {
        val window = activity?.window
        window?.let(::secureWindow)
        if (keepScreenOn) keepOn(view)
        onDispose {
            window?.let(::releaseWindow)
            if (keepScreenOn) releaseKeepOn(view)
        }
    }
}

/** How many users hold each key. Main thread only. */
private class Holds<K : Any> {
    private val counts = WeakHashMap<K, Int>()

    fun acquire(key: K) {
        counts[key] = (counts[key] ?: 0) + 1
    }

    /** True when nobody holds [key] any more. */
    fun release(key: K): Boolean {
        val left = (counts[key] ?: 0) - 1
        if (left > 0) counts[key] = left else counts.remove(key)
        return left <= 0
    }
}

private val secureHolds = Holds<Window>()
private val keepOnHolds = Holds<View>()

internal fun secureWindow(window: Window) {
    secureHolds.acquire(window)
    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
}

internal fun releaseWindow(window: Window) {
    if (secureHolds.release(window)) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
}

private fun keepOn(view: View) {
    keepOnHolds.acquire(view)
    view.keepScreenOn = true
}

private fun releaseKeepOn(view: View) {
    if (keepOnHolds.release(view)) view.keepScreenOn = false
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
