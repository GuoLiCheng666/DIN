package com.din.fitness.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.din.fitness.data.local.dao.CommunityDao
import com.din.fitness.data.local.dao.DailyLogDao
import com.din.fitness.data.local.dao.UserProfileDao
import com.din.fitness.data.local.dao.WorkoutRecordDao
import com.din.fitness.data.local.entity.CommentEntity
import com.din.fitness.data.local.entity.CommunityPostEntity
import com.din.fitness.data.local.entity.DailyLogEntity
import com.din.fitness.data.local.entity.UserProfileEntity
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import com.din.fitness.data.seed.SeedData

@Database(
    entities = [
        DailyLogEntity::class,
        WorkoutRecordEntity::class,
        CommunityPostEntity::class,
        CommentEntity::class,
        UserProfileEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class DinDatabase : RoomDatabase() {
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun workoutRecordDao(): WorkoutRecordDao
    abstract fun communityDao(): CommunityDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        @Volatile
        private var INSTANCE: DinDatabase? = null

        fun getInstance(context: Context): DinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DinDatabase::class.java,
                    "din_fitness.db"
                ).build().also { INSTANCE = it }
            }
        }

        suspend fun ensureSeeded(database: DinDatabase) {
            val profileDao = database.userProfileDao()
            if (profileDao.getProfileOnce() == null) {
                profileDao.upsert(SeedData.defaultProfile())
                database.dailyLogDao().insertAll(SeedData.initialDailyLogs())
                database.workoutRecordDao().insertAll(SeedData.initialWorkouts())
                database.communityDao().insertPosts(SeedData.initialPosts())
                database.communityDao().insertComments(SeedData.initialComments())
            }
        }

        suspend fun resetToDemoData(database: DinDatabase) {
            database.dailyLogDao().clearAll()
            database.workoutRecordDao().clearAll()
            database.communityDao().clearAllPosts()
            database.userProfileDao().upsert(SeedData.defaultProfile())
            database.dailyLogDao().insertAll(SeedData.initialDailyLogs())
            database.workoutRecordDao().insertAll(SeedData.initialWorkouts())
            database.communityDao().insertPosts(SeedData.initialPosts())
            database.communityDao().insertComments(SeedData.initialComments())
        }
    }
}
