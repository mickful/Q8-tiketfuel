package com.example.tiketfuel.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Proves that Room runs inside JVM unit tests through Robolectric (design risk 1). */
@RunWith(RobolectricTestRunner::class)
class RoomRobolectricSmokeTest {

    private lateinit var db: TiketfuelDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TiketfuelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun insertAndReadBack() = runTest {
        // Invented PIN: never use real voucher codes in tests.
        val id = db.voucherDao().insert(
            Voucher(
                code = "000011112222",
                initialValueCents = 5000,
                remainingCents = 5000,
                expiresAtMillis = 0,
                createdAtMillis = 0,
            )
        )
        val all = db.voucherDao().expiringBetween(Long.MIN_VALUE, Long.MAX_VALUE)
        assertEquals(1, all.size)
        assertEquals(id, all.single().id)
        assertEquals("000011112222", all.single().code)
    }
}
