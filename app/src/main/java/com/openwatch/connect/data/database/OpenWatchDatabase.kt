package com.openwatch.connect.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BleLogEntity::class,
        DeviceEntity::class,
        WatchMetricEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OpenWatchDatabase : RoomDatabase() {
    abstract fun bleLogDao(): BleLogDao
    abstract fun deviceDao(): DeviceDao
    abstract fun metricDao(): WatchMetricDao

    companion object {
        fun create(context: Context): OpenWatchDatabase =
            Room.databaseBuilder(
                context,
                OpenWatchDatabase::class.java,
                "openwatch-connect.db"
            ).build()
    }
}
