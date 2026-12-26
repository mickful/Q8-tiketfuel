package com.tollot.tiketfuel.ui.common

import android.app.Activity
import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SecureWindowTest {

    private val window = Robolectric.buildActivity(Activity::class.java).setup().get().window

    private fun isSecure() = window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

    @Test
    fun `the window stays secure until the last screen leaves`() {
        // Cross-fade between two protected screens: the second enters before the first leaves.
        secureWindow(window)
        secureWindow(window)
        releaseWindow(window)
        assertEquals(true, isSecure())

        releaseWindow(window)
        assertEquals(false, isSecure())
    }
}
