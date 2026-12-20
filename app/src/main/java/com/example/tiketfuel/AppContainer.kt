package com.example.tiketfuel

import android.content.Context
import androidx.room.Room
import com.example.tiketfuel.data.RoomVoucherRepository
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.data.db.TiketfuelDatabase
import java.time.LocalDate

/** Manual dependency container: the few long-lived objects the app needs. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: TiketfuelDatabase by lazy {
        Room.databaseBuilder(appContext, TiketfuelDatabase::class.java, "tiketfuel.db").build()
    }

    val voucherRepository: VoucherRepository by lazy {
        RoomVoucherRepository(database.voucherDao())
    }

    /** "Today" for voucher status; a function so it is read fresh every time. */
    val today: () -> LocalDate = { LocalDate.now() }

    val clockMillis: () -> Long = { System.currentTimeMillis() }
}
