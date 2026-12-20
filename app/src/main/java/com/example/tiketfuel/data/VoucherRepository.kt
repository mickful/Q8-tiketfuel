package com.example.tiketfuel.data

import android.database.sqlite.SQLiteConstraintException
import com.example.tiketfuel.data.db.Voucher
import com.example.tiketfuel.data.db.VoucherDao
import kotlinx.coroutines.flow.Flow

sealed interface SaveResult {
    data class Saved(val id: Long) : SaveResult
    /** Another voucher already has the same PIN. */
    data object Duplicate : SaveResult
    /** The voucher to update no longer exists. */
    data object NotFound : SaveResult
}

interface VoucherRepository {
    fun observeAll(): Flow<List<Voucher>>
    fun observe(id: Long): Flow<Voucher?>
    suspend fun get(id: Long): Voucher?
    suspend fun insert(voucher: Voucher): SaveResult
    suspend fun update(voucher: Voucher): SaveResult
    /** Returns false if the voucher no longer exists. */
    suspend fun updateRemaining(id: Long, remainingCents: Long): Boolean
    suspend fun delete(id: Long)
}

class RoomVoucherRepository(private val dao: VoucherDao) : VoucherRepository {

    override fun observeAll(): Flow<List<Voucher>> = dao.observeAll()

    override fun observe(id: Long): Flow<Voucher?> = dao.observeById(id)

    override suspend fun get(id: Long): Voucher? = dao.getById(id)

    override suspend fun insert(voucher: Voucher): SaveResult {
        if (dao.findByCode(voucher.code) != null) return SaveResult.Duplicate
        return try {
            SaveResult.Saved(dao.insert(voucher.copy(id = 0)))
        } catch (e: SQLiteConstraintException) {
            // Inserted concurrently between the check and the insert.
            SaveResult.Duplicate
        }
    }

    override suspend fun update(voucher: Voucher): SaveResult {
        val sameCode = dao.findByCode(voucher.code)
        if (sameCode != null && sameCode.id != voucher.id) return SaveResult.Duplicate
        return try {
            if (dao.update(voucher) == 0) SaveResult.NotFound else SaveResult.Saved(voucher.id)
        } catch (e: SQLiteConstraintException) {
            SaveResult.Duplicate
        }
    }

    override suspend fun updateRemaining(id: Long, remainingCents: Long): Boolean =
        dao.updateRemaining(id, remainingCents) > 0

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }
}
