package com.example.tiketfuel.data.db

import androidx.room.TypeConverter
import java.time.LocalDate

/** Stores calendar dates as epoch days, so comparisons never depend on time zones. */
class LocalDateConverters {
    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun fromEpochDay(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)
}
