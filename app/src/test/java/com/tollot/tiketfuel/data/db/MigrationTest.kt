package com.tollot.tiketfuel.data.db

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Invented vouchers only. Uses the schemas exported in app/schemas (test assets). */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TiketfuelDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    // Full path: with the bare name Room 2.8 looks for the file name after the last '/', which on
    // Windows (backslashes) never matches and makes the helper reject the database.
    private val dbName: String by lazy {
        ApplicationProvider.getApplicationContext<Context>().getDatabasePath("migration-test").absolutePath
    }

    private fun createV1WithVouchers() {
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO vouchers (id, code, initialValueCents, remainingCents, expiresOn, serialNumber, purchasedOn, createdAtMillis) " +
                    "VALUES (1, '111122223333', 5000, 3240, 21170, 'SN-0001', 20440, 1000)"
            )
            execSQL(
                "INSERT INTO vouchers (id, code, initialValueCents, remainingCents, expiresOn, serialNumber, purchasedOn, createdAtMillis) " +
                    "VALUES (2, '444455556666', 2500, 2500, 21200, NULL, NULL, 2000)"
            )
            close()
        }
    }

    @Test
    fun `migration 1 to 2 keeps the vouchers and creates an empty history`() {
        createV1WithVouchers()

        val db = helper.runMigrationsAndValidate(dbName, 2, true, MIGRATION_1_2)

        db.query("SELECT id, code, initialValueCents, remainingCents, expiresOn, serialNumber, purchasedOn, createdAtMillis FROM vouchers ORDER BY id").use { c ->
            assertEquals(2, c.count)
            c.moveToFirst()
            assertEquals(1L, c.getLong(0))
            assertEquals("111122223333", c.getString(1))
            assertEquals(5000L, c.getLong(2))
            assertEquals(3240L, c.getLong(3))
            assertEquals(21170L, c.getLong(4))
            assertEquals("SN-0001", c.getString(5))
            assertEquals(20440L, c.getLong(6))
            assertEquals(1000L, c.getLong(7))
            c.moveToNext()
            assertEquals(2L, c.getLong(0))
            assertEquals("444455556666", c.getString(1))
            assertEquals(true, c.isNull(5))
            assertEquals(true, c.isNull(6))
        }
        db.query("SELECT COUNT(*) FROM voucher_movements").use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
    }

    @Test
    fun `after migrating, a movement can be written and deleting the voucher cascades`() = runBlocking {
        createV1WithVouchers()
        helper.runMigrationsAndValidate(dbName, 2, true, MIGRATION_1_2).close()

        val context = ApplicationProvider.getApplicationContext<Context>()
        val room = Room.databaseBuilder(context, TiketfuelDatabase::class.java, dbName)
            .addMigrations(MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            room.movementDao().insert(
                VoucherMovement(
                    voucherId = 1,
                    kind = MovementKind.MANUAL,
                    occurredOn = java.time.LocalDate.of(2026, 12, 21),
                    createdAtMillis = 5,
                    amountCents = -500,
                )
            )
            assertEquals(1, room.movementDao().observeForVoucher(1).first().size)

            room.voucherDao().deleteById(1)

            assertEquals(0, room.movementDao().observeForVoucher(1).first().size)
            assertEquals(1, room.voucherDao().observeAll().first().size)
        } finally {
            room.close()
        }
    }
}
