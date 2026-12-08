package com.din.fitness.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.din.fitness.data.local.entity.DailyLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyLogDao {

    @Query("SELECT * FROM daily_logs WHERE date = :date LIMIT 1")
    fun observeByDate(date: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): DailyLogEntity?

    @Query("SELECT * FROM daily_logs ORDER BY date DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY date ASC")
    suspend fun getAllOnce(): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE weightKg IS NOT NULL ORDER BY date DESC LIMIT 1")
    fun observeLatestWeight(): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE waistCm IS NOT NULL ORDER BY date DESC LIMIT 1")
    fun observeLatestWaist(): Flow<DailyLogEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<DailyLogEntity>)

    @Query("DELETE FROM daily_logs")
    suspend fun clearAll()
}
