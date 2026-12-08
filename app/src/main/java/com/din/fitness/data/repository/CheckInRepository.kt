package com.din.fitness.data.repository

import com.din.fitness.data.local.dao.CheckInDao
import com.din.fitness.data.local.dao.DailyLogDao
import com.din.fitness.data.local.dao.WorkoutRecordDao
import com.din.fitness.data.local.entity.CheckInRecordEntity
import com.din.fitness.data.local.entity.HabitCompletionEntity
import com.din.fitness.data.local.entity.HabitItemEntity
import com.din.fitness.data.preferences.AppPreferences
import com.din.fitness.data.remote.DinApiClient
import kotlinx.coroutines.flow.Flow

interface CheckInRepository {
    fun observeAllCheckIns(): Flow<List<CheckInRecordEntity>>
    fun observeHabits(): Flow<List<HabitItemEntity>>
    fun observeCompletedHabitIds(date: String): Flow<List<Long>>
    suspend fun performCheckIn(date: String, mood: String, note: String, habitsSummary: String): Boolean
    suspend fun toggleHabit(habitId: Long, date: String)
    suspend fun addHabit(title: String, emoji: String)
    suspend fun deleteHabit(habitId: Long)
}

class LocalAndCloudCheckInRepository(
    private val checkInDao: CheckInDao,
    private val dailyLogDao: DailyLogDao,
    private val workoutRecordDao: WorkoutRecordDao,
    private val preferences: AppPreferences,
    private val apiClient: DinApiClient
) : CheckInRepository {

    override fun observeAllCheckIns(): Flow<List<CheckInRecordEntity>> =
        checkInDao.observeAllCheckIns()

    override fun observeHabits(): Flow<List<HabitItemEntity>> =
        checkInDao.observeHabits()

    override fun observeCompletedHabitIds(date: String): Flow<List<Long>> =
        checkInDao.observeCompletedHabitIds(date)

    /**
     * 先写本地 Room 保证 100% 离线成功，若已登录云端则自动同步到多人后端；返回是否已同步云端
     */
    override suspend fun performCheckIn(
        date: String,
        mood: String,
        note: String,
        habitsSummary: String
    ): Boolean {
        val localRecord = CheckInRecordEntity(
            date = date,
            mood = mood,
            note = note.trim(),
            habitsSummary = habitsSummary,
            completedAt = System.currentTimeMillis(),
            syncedToCloud = false
        )
        checkInDao.upsertCheckIn(localRecord)

        val session = preferences.getCloudSessionOnce()
        val token = session.token ?: return false

        val dayLog = dailyLogDao.getByDate(date)
        val dayWorkoutMinutes = workoutRecordDao.getAllOnce()
            .filter { it.date == date }
            .sumOf { it.durationMinutes }

        val syncResult = apiClient.submitCheckIn(
            baseUrl = session.serverUrl,
            token = token,
            date = date,
            mood = mood,
            note = note.trim(),
            habitsSummary = habitsSummary,
            waterCups = dayLog?.waterCups ?: 0,
            workoutMinutes = dayWorkoutMinutes
        )

        return if (syncResult.isSuccess) {
            checkInDao.markSynced(date)
            true
        } else {
            false
        }
    }

    override suspend fun toggleHabit(habitId: Long, date: String) {
        if (checkInDao.isHabitCompleted(habitId, date)) {
            checkInDao.deleteCompletion(habitId, date)
        } else {
            checkInDao.insertCompletion(HabitCompletionEntity(habitId = habitId, date = date))
        }
    }

    override suspend fun addHabit(title: String, emoji: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val order = checkInDao.habitCount() + 1
        checkInDao.insertHabit(
            HabitItemEntity(
                title = clean.take(24),
                emoji = emoji.ifBlank { "✨" },
                sortOrder = order
            )
        )
    }

    override suspend fun deleteHabit(habitId: Long) {
        checkInDao.deleteHabit(habitId)
    }
}
