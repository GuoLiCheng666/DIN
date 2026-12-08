package com.din.fitness.data.repository

import android.content.Context
import com.din.fitness.data.local.DinDatabase
import com.din.fitness.data.local.entity.UserProfileEntity
import com.din.fitness.data.seed.SeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

interface ProfileRepository {
    fun observeProfile(): Flow<UserProfileEntity>
    suspend fun updateProfile(profile: UserProfileEntity)
    suspend fun exportBackupJson(context: Context): File
    suspend fun resetDemoData()
}

class LocalProfileRepository(
    private val database: DinDatabase
) : ProfileRepository {

    private val userProfileDao = database.userProfileDao()
    private val communityDao = database.communityDao()

    override fun observeProfile(): Flow<UserProfileEntity> =
        userProfileDao.observeProfile().map { it ?: SeedData.defaultProfile() }

    override suspend fun updateProfile(profile: UserProfileEntity) {
        val safeProfile = profile.copy(
            id = 1,
            nickname = profile.nickname.trim().ifBlank { "动印新朋友" },
            bio = profile.bio.trim().ifBlank { "慢慢来，保持节奏就是胜利" },
            weeklyWorkoutGoal = profile.weeklyWorkoutGoal.coerceIn(1, 7),
            dailyWaterGoal = profile.dailyWaterGoal.coerceIn(4, 16),
            targetWeightKg = profile.targetWeightKg.coerceIn(30f, 200f),
            heightCm = profile.heightCm.coerceIn(120f, 230f)
        )
        userProfileDao.upsert(safeProfile)
        communityDao.syncOwnAuthorProfile(safeProfile.nickname, safeProfile.avatarUri)
    }

    override suspend fun exportBackupJson(context: Context): File = withContext(Dispatchers.IO) {
        val profile = userProfileDao.getProfileOnce() ?: SeedData.defaultProfile()
        val logs = database.dailyLogDao().getAllOnce()
        val workouts = database.workoutRecordDao().getAllOnce()
        val posts = database.communityDao().getAllPostsOnce().filter { it.isOwnPost }

        val root = JSONObject().apply {
            put("app", "DIN 动印")
            put("version", "2.0.0")
            put("exportedAt", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
            put("profile", JSONObject().apply {
                put("nickname", profile.nickname)
                put("bio", profile.bio)
                put("weeklyWorkoutGoal", profile.weeklyWorkoutGoal)
                put("dailyWaterGoal", profile.dailyWaterGoal)
                put("targetWeightKg", profile.targetWeightKg)
                put("heightCm", profile.heightCm)
            })
            put("dailyLogs", JSONArray().apply {
                logs.forEach { log ->
                    put(JSONObject().apply {
                        put("date", log.date)
                        put("waterCups", log.waterCups)
                        put("weightKg", log.weightKg ?: JSONObject.NULL)
                        put("waistCm", log.waistCm ?: JSONObject.NULL)
                        put("sleepHours", log.sleepHours ?: JSONObject.NULL)
                        put("isRestDay", log.isRestDay)
                    })
                }
            })
            put("workouts", JSONArray().apply {
                workouts.forEach { w ->
                    put(JSONObject().apply {
                        put("date", w.date)
                        put("courseName", w.courseName)
                        put("category", w.category)
                        put("durationMinutes", w.durationMinutes)
                        put("caloriesBurned", w.caloriesBurned)
                        put("note", w.note)
                    })
                }
            })
            put("myCommunityPosts", JSONArray().apply {
                posts.forEach { p ->
                    put(JSONObject().apply {
                        put("content", p.content)
                        put("workoutTag", p.workoutTag ?: JSONObject.NULL)
                        put("likeCount", p.likeCount)
                    })
                }
            })
        }

        val backupsDir = File(context.filesDir, "backups").apply {
            if (!exists()) mkdirs()
        }
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
        val outFile = File(backupsDir, "din_backup_$stamp.json")
        outFile.writeText(root.toString(2))
        outFile
    }

    override suspend fun resetDemoData() {
        DinDatabase.resetToDemoData(database)
    }
}
