package com.tollot.tiketfuel.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tollot.tiketfuel.data.db.TiketfuelDatabase
import com.tollot.tiketfuel.testing.TestVouchers
import com.tollot.tiketfuel.testing.TestVouchers.voucher
import com.tollot.tiketfuel.data.db.MovementField
import com.tollot.tiketfuel.data.db.MovementKind
import java.time.LocalDate
import kotlinx.coroutines.flow.first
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
    private var today: LocalDate = LocalDate.of(2026, 12, 22)
    private var clock = 1L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TiketfuelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomVoucherRepository(db, { today }, { clock++ })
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
        assertFalse(repository.updateRemaining(999, 100, RemainingSource.MANUAL))
    }

    private suspend fun movements(id: Long) = repository.observeMovements(id).first()

    @Test
    fun `insert records Added with the purchase date`() = runTest {
        val id = (repository.insert(voucher(purchasedOn = LocalDate.of(2026, 12, 19))) as SaveResult.Saved).id
        val m = movements(id).single()
        assertEquals(MovementKind.ADDED, m.kind)
        assertEquals(LocalDate.of(2026, 12, 19), m.occurredOn)
        assertEquals(5000L, m.amountCents)
    }

    @Test
    fun `insert without purchase date records Added today`() = runTest {
        val id = (repository.insert(voucher()) as SaveResult.Saved).id
        assertEquals(LocalDate.of(2026, 12, 22), movements(id).single().occurredOn)
    }

    @Test
    fun `duplicate insert records no movement`() = runTest {
        val id = (repository.insert(voucher(code = TestVouchers.PIN_A)) as SaveResult.Saved).id
        repository.insert(voucher(code = TestVouchers.PIN_A))
        assertEquals(1, db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM voucher_movements").use { it.moveToFirst(); it.getInt(0) })
        assertEquals(1, movements(id).size)
    }

    @Test
    fun `remaining from receipt records a negative difference`() = runTest {
        val id = (repository.insert(voucher(purchasedOn = LocalDate.of(2026, 12, 19))) as SaveResult.Saved).id
        today = LocalDate.of(2026, 12, 21)
        assertTrue(repository.updateRemaining(id, 1499, RemainingSource.RECEIPT))
        val m = movements(id).first()
        assertEquals(MovementKind.RECEIPT, m.kind)
        assertEquals(-3501L, m.amountCents)
        assertEquals(LocalDate.of(2026, 12, 21), m.occurredOn)
        assertEquals(1499L, repository.get(id)!!.remainingCents)
    }

    @Test
    fun `remaining by hand records a positive difference`() = runTest {
        val id = (repository.insert(voucher(remainingCents = 3240)) as SaveResult.Saved).id
        repository.updateRemaining(id, 4000, RemainingSource.MANUAL)
        val m = movements(id).first()
        assertEquals(MovementKind.MANUAL, m.kind)
        assertEquals(760L, m.amountCents)
    }

    @Test
    fun `exhausting records Exhausted with the previous remaining`() = runTest {
        val id = (repository.insert(voucher(remainingCents = 1240)) as SaveResult.Saved).id
        assertTrue(repository.updateRemaining(id, 0, RemainingSource.EXHAUSTED))
        val m = movements(id).first()
        assertEquals(MovementKind.EXHAUSTED, m.kind)
        assertEquals(-1240L, m.amountCents)
        assertEquals(0L, repository.get(id)!!.remainingCents)
    }

    @Test
    fun `exhausting an already empty voucher records nothing`() = runTest {
        val id = (repository.insert(voucher(remainingCents = 0)) as SaveResult.Saved).id
        repository.updateRemaining(id, 0, RemainingSource.EXHAUSTED)
        assertEquals(1, movements(id).size)
    }

    @Test
    fun `observeDecreases returns only decreases in the range, all vouchers`() = runTest {
        val a = (repository.insert(voucher(code = TestVouchers.PIN_A, valueCents = 5000)) as SaveResult.Saved).id
        val b = (repository.insert(voucher(code = TestVouchers.PIN_B, valueCents = 3000)) as SaveResult.Saved).id
        today = LocalDate.of(2026, 11, 30)
        repository.updateRemaining(a, 4000, RemainingSource.MANUAL)      // -1000, November
        today = LocalDate.of(2026, 12, 1)
        repository.updateRemaining(a, 4500, RemainingSource.MANUAL)      // +500: not a decrease
        repository.updateRemaining(b, 0, RemainingSource.EXHAUSTED)      // -3000
        today = LocalDate.of(2026, 10, 31)
        repository.updateRemaining(a, 4400, RemainingSource.RECEIPT)     // -100, October: out of range

        val found = repository.observeDecreases(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31)).first()

        assertEquals(listOf(-3000L, -1000L), found.map { it.amountCents })
    }

    @Test
    fun `unchanged remaining records nothing`() = runTest {
        val id = (repository.insert(voucher()) as SaveResult.Saved).id
        repository.updateRemaining(id, 5000, RemainingSource.MANUAL)
        assertEquals(1, movements(id).size)
    }

    @Test
    fun `movements are ordered most recent first, last recorded first on the same day`() = runTest {
        val id = (repository.insert(voucher(purchasedOn = LocalDate.of(2026, 12, 19))) as SaveResult.Saved).id
        repository.updateRemaining(id, 4000, RemainingSource.MANUAL)
        repository.updateRemaining(id, 3000, RemainingSource.MANUAL)
        val amounts = movements(id).map { it.amountCents }
        assertEquals(listOf(-1000L, -1000L, 5000L), amounts)
        assertEquals(MovementKind.ADDED, movements(id).last().kind)
    }

    @Test
    fun `editing expiry and value records Edited with old and new`() = runTest {
        val id = (repository.insert(voucher()) as SaveResult.Saved).id
        val old = repository.get(id)!!
        repository.update(old.copy(expiresOn = LocalDate.of(2028, 12, 19), initialValueCents = 10000, remainingCents = 5000))
        val edited = movements(id).filter { it.kind == MovementKind.EDITED }
        val expiry = edited.single { it.field == MovementField.EXPIRY }
        assertEquals(LocalDate.of(2028, 12, 18).toEpochDay(), expiry.oldValue)
        assertEquals(LocalDate.of(2028, 12, 19).toEpochDay(), expiry.newValue)
        val value = edited.single { it.field == MovementField.VALUE }
        assertEquals(5000L, value.oldValue)
        assertEquals(10000L, value.newValue)
        // remaining unchanged: no MANUAL movement
        assertEquals(0, movements(id).count { it.kind == MovementKind.MANUAL })
    }

    @Test
    fun `editing the remaining records Manual`() = runTest {
        val id = (repository.insert(voucher()) as SaveResult.Saved).id
        repository.update(repository.get(id)!!.copy(remainingCents = 2000))
        val m = movements(id).first()
        assertEquals(MovementKind.MANUAL, m.kind)
        assertEquals(-3000L, m.amountCents)
    }

    @Test
    fun `editing only PIN, serial number or purchase date records nothing`() = runTest {
        val id = (repository.insert(voucher()) as SaveResult.Saved).id
        repository.update(
            repository.get(id)!!.copy(code = TestVouchers.PIN_B, serialNumber = "SN-1", purchasedOn = LocalDate.of(2026, 1, 1))
        )
        assertEquals(1, movements(id).size)
    }

    @Test
    fun `failed update records nothing`() = runTest {
        repository.insert(voucher(code = TestVouchers.PIN_A))
        val b = (repository.insert(voucher(code = TestVouchers.PIN_B)) as SaveResult.Saved).id
        val result = repository.update(repository.get(b)!!.copy(code = TestVouchers.PIN_A, initialValueCents = 9000))
        assertEquals(SaveResult.Duplicate, result)
        assertEquals(1, movements(b).size)
        assertEquals(SaveResult.NotFound, repository.update(voucher(id = 999, code = TestVouchers.PIN_C, valueCents = 1)))
        assertEquals(2, db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM voucher_movements").use { it.moveToFirst(); it.getInt(0) })
    }

    @Test
    fun `deleting a voucher deletes its movements`() = runTest {
        val id = (repository.insert(voucher()) as SaveResult.Saved).id
        repository.updateRemaining(id, 100, RemainingSource.MANUAL)
        repository.updateRemaining(id, 50, RemainingSource.RECEIPT)
        repository.delete(id)
        assertEquals(0, db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM voucher_movements").use { it.moveToFirst(); it.getInt(0) })
    }

    @Test
    fun `movements never contain the PIN`() = runTest {
        val id = (repository.insert(voucher(code = TestVouchers.PIN_A)) as SaveResult.Saved).id
        repository.update(repository.get(id)!!.copy(code = TestVouchers.PIN_B, expiresOn = LocalDate.of(2029, 1, 1)))
        repository.updateRemaining(id, 100, RemainingSource.RECEIPT)
        movements(id).forEach { m ->
            for (pin in listOf(TestVouchers.PIN_A, TestVouchers.PIN_B)) {
                assertFalse(m.toString().contains(pin))
                assertFalse(m.toString().contains(pin.takeLast(4)))
            }
        }
    }

    /** 50,00 voucher: by hand to 30,00 (-20,00) on 10/12, then receipt to 20,00 (-10,00) on 20/12. */
    private suspend fun voucherWithTwoChanges(): Long {
        val id = (repository.insert(voucher(purchasedOn = LocalDate.of(2026, 12, 1))) as SaveResult.Saved).id
        today = LocalDate.of(2026, 12, 10)
        repository.updateRemaining(id, 3000, RemainingSource.MANUAL)
        today = LocalDate.of(2026, 12, 20)
        repository.updateRemaining(id, 2000, RemainingSource.RECEIPT)
        return id
    }

    private suspend fun movementOf(id: Long, kind: MovementKind) = movements(id).single { it.kind == kind }

    @Test
    fun `editing an earlier change keeps the later amounts`() = runTest {
        val id = voucherWithTwoChanges()
        val manual = movementOf(id, MovementKind.MANUAL)

        assertEquals(CorrectionResult.Saved(2500), repository.editRemainingMovement(manual.id, 3500))

        assertEquals(2500L, repository.get(id)!!.remainingCents)
        assertEquals(-1500L, movementOf(id, MovementKind.MANUAL).amountCents)
        assertEquals(-1000L, movementOf(id, MovementKind.RECEIPT).amountCents)
        assertEquals(LocalDate.of(2026, 12, 10), movementOf(id, MovementKind.MANUAL).occurredOn)
    }

    @Test
    fun `deleting a change moves the remaining credit back`() = runTest {
        val id = voucherWithTwoChanges()
        val receipt = movementOf(id, MovementKind.RECEIPT)

        assertEquals(CorrectionResult.Saved(3000), repository.deleteRemainingMovement(receipt.id))

        assertEquals(3000L, repository.get(id)!!.remainingCents)
        assertTrue(movements(id).none { it.kind == MovementKind.RECEIPT })
    }

    @Test
    fun `an edit to a zero change deletes the movement`() = runTest {
        val id = voucherWithTwoChanges()
        val manual = movementOf(id, MovementKind.MANUAL)

        assertEquals(CorrectionResult.Saved(4000), repository.editRemainingMovement(manual.id, 5000))

        assertTrue(movements(id).none { it.kind == MovementKind.MANUAL })
    }

    @Test
    fun `a correction out of range changes nothing`() = runTest {
        val id = voucherWithTwoChanges()
        val manual = movementOf(id, MovementKind.MANUAL)
        val receipt = movementOf(id, MovementKind.RECEIPT)

        // 30,00 -> 5,00 after the first change would take the -10,00 below zero.
        assertEquals(CorrectionResult.BelowZero, repository.editRemainingMovement(manual.id, 500))

        assertEquals(2000L, repository.get(id)!!.remainingCents)
        assertEquals(-2000L, movementOf(id, MovementKind.MANUAL).amountCents)
        assertEquals(-1000L, movementOf(id, MovementKind.RECEIPT).amountCents)
        assertEquals(CorrectionResult.AboveValue, repository.editRemainingMovement(receipt.id, 6000))
    }

    @Test
    fun `added, edited and exhausted cannot be edited`() = runTest {
        val id = voucherWithTwoChanges()
        repository.updateRemaining(id, 0, RemainingSource.EXHAUSTED)
        repository.update(repository.get(id)!!.copy(expiresOn = LocalDate.of(2029, 1, 1)))
        val added = movementOf(id, MovementKind.ADDED)
        val edited = movementOf(id, MovementKind.EDITED)
        val exhausted = movementOf(id, MovementKind.EXHAUSTED)

        assertEquals(CorrectionResult.NotFound, repository.editRemainingMovement(added.id, 100))
        assertEquals(CorrectionResult.NotFound, repository.deleteRemainingMovement(edited.id))
        assertEquals(CorrectionResult.NotFound, repository.editRemainingMovement(exhausted.id, 100))
        assertEquals(CorrectionResult.Saved(2000), repository.deleteRemainingMovement(exhausted.id))
    }

    @Test
    fun `consumption follows the corrected amount`() = runTest {
        val id = voucherWithTwoChanges()
        val from = LocalDate.of(2026, 12, 1)
        val to = LocalDate.of(2026, 12, 31)
        assertEquals(3000L, -repository.observeDecreases(from, to).first().sumOf { it.amountCents!! })

        repository.editRemainingMovement(movementOf(id, MovementKind.MANUAL).id, 3500)

        assertEquals(2500L, -repository.observeDecreases(from, to).first().sumOf { it.amountCents!! })
    }
}
