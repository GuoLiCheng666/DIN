package com.din.fitness.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutRecordDao {

    @Query("SELECT * FROM workout_records ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<WorkoutRecordEntity>>

    @Query("SELECT * FROM workout_records ORDER BY timestamp DESC")
    suspend fun getAllOnce(): List<WorkoutRecordEntity>

    @Query("SELECT * FROM workout_records WHERE date >= :startDate ORDER BY timestamp DESC")
    fun observeSince(startDate: String): Flow<List<WorkoutRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: WorkoutRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<WorkoutRecordEntity>)

    @Query("DELETE FROM workout_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM workout_records")
    suspend fun clearAll()
}
