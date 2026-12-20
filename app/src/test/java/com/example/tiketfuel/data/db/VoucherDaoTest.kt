package com.example.tiketfuel.data.db

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.tiketfuel.testing.TestVouchers
import com.example.tiketfuel.testing.TestVouchers.voucher
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VoucherDaoTest {

    private lateinit var db: TiketfuelDatabase
    private lateinit var dao: VoucherDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TiketfuelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.voucherDao()
    }

    @After
    fun tearDown() = db.close()

    @Test(expected = SQLiteConstraintException::class)
    fun `the PIN is unique`() = runTest {
        dao.insert(voucher(code = TestVouchers.PIN_A))
        dao.insert(voucher(code = TestVouchers.PIN_A, valueCents = 2500))
    }

    @Test
    fun `dates survive the round trip`() = runTest {
        val expires = LocalDate.of(2028, 12, 18)
        val purchased = LocalDate.of(2026, 12, 19)
        val id = dao.insert(voucher(expiresOn = expires, purchasedOn = purchased, serialNumber = "S0001"))

        val stored = dao.getById(id)!!
        assertEquals(expires, stored.expiresOn)
        assertEquals(purchased, stored.purchasedOn)
        assertEquals("S0001", stored.serialNumber)
    }

    @Test
    fun `optional fields stay empty`() = runTest {
        val id = dao.insert(voucher())
        val stored = dao.getById(id)!!
        assertNull(stored.serialNumber)
        assertNull(stored.purchasedOn)
    }

    @Test
    fun `observeAll orders by expiry and reflects updates and deletes`() = runTest {
        val late = dao.insert(voucher(code = TestVouchers.PIN_A, expiresOn = LocalDate.of(2029, 1, 1)))
        val early = dao.insert(voucher(code = TestVouchers.PIN_B, expiresOn = LocalDate.of(2027, 1, 1)))
        assertEquals(listOf(early, late), dao.observeAll().first().map { it.id })

        assertEquals(1, dao.updateRemaining(early, 1234))
        assertEquals(1234L, dao.observeById(early).first()!!.remainingCents)

        assertEquals(1, dao.deleteById(early))
        assertEquals(listOf(late), dao.observeAll().first().map { it.id })
        assertNull(dao.observeById(early).first())
    }
}
