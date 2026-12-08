package com.din.fitness.data.repository

import com.din.fitness.data.local.dao.DailyLogDao
import com.din.fitness.data.local.entity.DailyLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * 健康日志仓库接口（当前为 Room 本地优先实现，未来接入国内云端同步时只需替换/扩展此实现）
 */
interface HealthRepository {
    fun observeLogByDate(date: String): Flow<DailyLogEntity?>
    fun observeRecentLogs(limit: Int = 30): Flow<List<DailyLogEntity>>
    fun observeLatestWeight(): Flow<DailyLogEntity?>
    fun observeLatestWaist(): Flow<DailyLogEntity?>
    suspend fun adjustWater(date: String, delta: Int, maxCups: Int = 20)
    suspend fun saveWeight(date: String, weightKg: Float)
    suspend fun saveWaist(date: String, waistCm: Float)
    suspend fun saveSleep(date: String, startTime: String, endTime: String, hours: Float)
    suspend fun toggleRestDay(date: String)
}

class LocalHealthRepository(
    private val dailyLogDao: DailyLogDao
) : HealthRepository {

    override fun observeLogByDate(date: String): Flow<DailyLogEntity?> =
        dailyLogDao.observeByDate(date)

    override fun observeRecentLogs(limit: Int): Flow<List<DailyLogEntity>> =
        dailyLogDao.observeRecent(limit)

    override fun observeLatestWeight(): Flow<DailyLogEntity?> =
        dailyLogDao.observeLatestWeight()

    override fun observeLatestWaist(): Flow<DailyLogEntity?> =
        dailyLogDao.observeLatestWaist()

    override suspend fun adjustWater(date: String, delta: Int, maxCups: Int) {
        val current = dailyLogDao.getByDate(date) ?: DailyLogEntity(date = date)
        val next = (current.waterCups + delta).coerceIn(0, maxCups)
        dailyLogDao.upsert(current.copy(waterCups = next))
    }

    override suspend fun saveWeight(date: String, weightKg: Float) {
        val current = dailyLogDao.getByDate(date) ?: DailyLogEntity(date = date)
        dailyLogDao.upsert(current.copy(weightKg = weightKg))
    }

    override suspend fun saveWaist(date: String, waistCm: Float) {
        val current = dailyLogDao.getByDate(date) ?: DailyLogEntity(date = date)
        dailyLogDao.upsert(current.copy(waistCm = waistCm))
    }

    override suspend fun saveSleep(date: String, startTime: String, endTime: String, hours: Float) {
        val current = dailyLogDao.getByDate(date) ?: DailyLogEntity(date = date)
        dailyLogDao.upsert(
            current.copy(
                sleepStart = startTime,
                sleepEnd = endTime,
                sleepHours = hours
            )
        )
    }

    override suspend fun toggleRestDay(date: String) {
        val current = dailyLogDao.getByDate(date) ?: DailyLogEntity(date = date)
        dailyLogDao.upsert(current.copy(isRestDay = !current.isRestDay))
    }
}
