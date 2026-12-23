package com.example.tiketfuel

import android.content.Context
import androidx.room.Room
import com.example.tiketfuel.data.RoomVoucherRepository
import com.example.tiketfuel.data.VoucherRepository
import com.example.tiketfuel.data.settings.SettingsRepository
import com.example.tiketfuel.data.settings.createSettingsRepository
import com.example.tiketfuel.data.db.MIGRATION_1_2
import com.example.tiketfuel.data.db.TiketfuelDatabase
import com.example.tiketfuel.data.ocr.DocumentTextSource
import com.example.tiketfuel.data.ocr.MlKitTextRecognizer
import com.example.tiketfuel.data.ocr.ScanFiles
import com.example.tiketfuel.data.ocr.TextRecognizer
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.time.LocalDate

/** Manual dependency container: the few long-lived objects the app needs. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: TiketfuelDatabase by lazy {
        Room.databaseBuilder(appContext, TiketfuelDatabase::class.java, "tiketfuel.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }

    val voucherRepository: VoucherRepository by lazy {
        RoomVoucherRepository(database, today, clockMillis)
    }

    /** Accent color and dark mode, persisted with DataStore. */
    val settingsRepository: SettingsRepository by lazy { createSettingsRepository(appContext) }

    /** On-device text recognition (ML Kit, Latin model bundled in the APK). */
    val textRecognizer: TextRecognizer by lazy { MlKitTextRecognizer() }

    /** Temporary files of a scan, in `cacheDir/scan/`. */
    val scanFiles: ScanFiles by lazy { ScanFiles(appContext.cacheDir) }

    val documentTextSource: DocumentTextSource by lazy {
        PDFBoxResourceLoader.init(appContext)
        DocumentTextSource(appContext.contentResolver, textRecognizer)
    }

    /** "Today" for voucher status; a function so it is read fresh every time. */
    val today: () -> LocalDate = { LocalDate.now() }

    val clockMillis: () -> Long = { System.currentTimeMillis() }
}
