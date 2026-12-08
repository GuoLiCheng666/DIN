package com.din.fitness.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.din.fitness.data.local.entity.CheckInRecordEntity
import com.din.fitness.data.local.entity.HabitCompletionEntity
import com.din.fitness.data.local.entity.HabitItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckInDao {

    @Query("SELECT * FROM checkin_records ORDER BY date DESC")
    fun observeAllCheckIns(): Flow<List<CheckInRecordEntity>>

    @Query("SELECT * FROM checkin_records WHERE date = :date LIMIT 1")
    suspend fun getCheckInByDate(date: String): CheckInRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(record: CheckInRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCheckIns(records: List<CheckInRecordEntity>)

    @Query("UPDATE checkin_records SET syncedToCloud = 1 WHERE date = :date")
    suspend fun markSynced(date: String)

    @Query("DELETE FROM checkin_records")
    suspend fun clearCheckIns()

    // 微习惯清单
    @Query("SELECT * FROM habit_items ORDER BY sortOrder ASC, id ASC")
    fun observeHabits(): Flow<List<HabitItemEntity>>

    @Query("SELECT COUNT(*) FROM habit_items")
    suspend fun habitCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHabits(habits: List<HabitItemEntity>)

    @Query("DELETE FROM habit_items WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Query("DELETE FROM habit_items")
    suspend fun clearHabits()

    // 每日微习惯完成状态
    @Query("SELECT habitId FROM habit_completions WHERE date = :date")
    fun observeCompletedHabitIds(date: String): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM habit_completions WHERE habitId = :habitId AND date = :date)")
    suspend fun isHabitCompleted(habitId: Long, date: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: HabitCompletionEntity)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND date = :date")
    suspend fun deleteCompletion(habitId: Long, date: String)
}
