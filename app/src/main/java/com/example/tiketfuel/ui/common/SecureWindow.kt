package com.example.tiketfuel.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * While the calling screen is shown: FLAG_SECURE blocks screenshots, screen recording and the
 * preview in recent apps; with [keepScreenOn] the screen also stays on. Both are removed
 * when the screen leaves. Use it on every screen that shows a PIN in clear.
 */
@Composable
fun SecureWindow(keepScreenOn: Boolean = false) {
    val activity = LocalContext.current.findActivity()
    val view = LocalView.current
    DisposableEffect(activity, view, keepScreenOn) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (keepScreenOn) view.keepScreenOn = true
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (keepScreenOn) view.keepScreenOn = false
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
