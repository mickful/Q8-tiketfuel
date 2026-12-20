package com.example.tiketfuel.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.tiketfuel.data.db.TiketfuelDatabase
import com.example.tiketfuel.testing.TestVouchers
import com.example.tiketfuel.testing.TestVouchers.voucher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VoucherRepositoryTest {

    private lateinit var db: TiketfuelDatabase
    private lateinit var repository: VoucherRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TiketfuelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomVoucherRepository(db.voucherDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `inserting an existing PIN gives Duplicate`() = runTest {
        assertTrue(repository.insert(voucher(code = TestVouchers.PIN_A)) is SaveResult.Saved)
        assertEquals(SaveResult.Duplicate, repository.insert(voucher(code = TestVouchers.PIN_A, valueCents = 100)))
    }

    @Test
    fun `changing a PIN to one already used gives Duplicate`() = runTest {
        repository.insert(voucher(code = TestVouchers.PIN_A))
        val b = repository.insert(voucher(code = TestVouchers.PIN_B)) as SaveResult.Saved

        val result = repository.update(voucher(id = b.id, code = TestVouchers.PIN_A))

        assertEquals(SaveResult.Duplicate, result)
        assertEquals(TestVouchers.PIN_B, repository.get(b.id)!!.code)
    }

    @Test
    fun `updating a voucher keeping its own PIN is saved`() = runTest {
        val a = repository.insert(voucher(code = TestVouchers.PIN_A)) as SaveResult.Saved
        val result = repository.update(voucher(id = a.id, code = TestVouchers.PIN_A, valueCents = 10000))
        assertEquals(SaveResult.Saved(a.id), result)
        assertEquals(10000L, repository.get(a.id)!!.initialValueCents)
    }

    @Test
    fun `updating a missing voucher gives NotFound`() = runTest {
        assertEquals(SaveResult.NotFound, repository.update(voucher(id = 999, code = TestVouchers.PIN_C)))
        assertFalse(repository.updateRemaining(999, 100))
    }
}
