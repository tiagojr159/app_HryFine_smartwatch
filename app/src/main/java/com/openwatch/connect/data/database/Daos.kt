package com.openwatch.connect.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BleLogDao {
    @Insert
    suspend fun insert(log: BleLogEntity)

    @Query("SELECT * FROM ble_logs ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<BleLogEntity>>

    @Query("SELECT * FROM ble_logs ORDER BY timestampMillis ASC")
    suspend fun getAllAscending(): List<BleLogEntity>
}

@Dao
interface DeviceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceEntity)

    @Query("SELECT * FROM devices ORDER BY lastSeenMillis DESC")
    fun observeAll(): Flow<List<DeviceEntity>>
}

@Dao
interface WatchMetricDao {
    @Insert
    suspend fun insert(metric: WatchMetricEntity)

    @Query("SELECT * FROM watch_metrics ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<WatchMetricEntity>>
}
