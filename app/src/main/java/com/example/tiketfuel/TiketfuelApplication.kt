package com.example.tiketfuel

import android.app.Application
import androidx.room.Room
import com.example.tiketfuel.data.db.TiketfuelDatabase

class TiketfuelApplication : Application() {

    val database: TiketfuelDatabase by lazy {
        Room.databaseBuilder(this, TiketfuelDatabase::class.java, "tiketfuel.db")
            .build()
    }
}
