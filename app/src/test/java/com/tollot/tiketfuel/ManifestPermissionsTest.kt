package com.tollot.tiketfuel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The merged manifest, libraries included: the app must not be able to reach the network. */
@RunWith(RobolectricTestRunner::class)
class ManifestPermissionsTest {

    @Test
    fun `merged manifest requests no network or notification permission`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toList()

        // androidx.core always adds its own permission: proves the list was really read.
        assertTrue(requested.any { it.endsWith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") })
        assertFalse(Manifest.permission.INTERNET in requested)
        assertFalse(Manifest.permission.ACCESS_NETWORK_STATE in requested)
        assertFalse("android.permission.POST_NOTIFICATIONS" in requested)
    }
}
