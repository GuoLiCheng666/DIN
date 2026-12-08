package com.din.fitness.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.din.fitness.data.local.dao.CheckInDao
import com.din.fitness.data.local.dao.CommunityDao
import com.din.fitness.data.local.dao.DailyLogDao
import com.din.fitness.data.local.dao.UserProfileDao
import com.din.fitness.data.local.dao.WorkoutRecordDao
import com.din.fitness.data.local.entity.CheckInRecordEntity
import com.din.fitness.data.local.entity.CommentEntity
import com.din.fitness.data.local.entity.CommunityPostEntity
import com.din.fitness.data.local.entity.DailyLogEntity
import com.din.fitness.data.local.entity.HabitCompletionEntity
import com.din.fitness.data.local.entity.HabitItemEntity
import com.din.fitness.data.local.entity.UserProfileEntity
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import com.din.fitness.data.seed.SeedData

@Database(
    entities = [
        DailyLogEntity::class,
        WorkoutRecordEntity::class,
        CommunityPostEntity::class,
        CommentEntity::class,
        UserProfileEntity::class,
        CheckInRecordEntity::class,
        HabitItemEntity::class,
        HabitCompletionEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class DinDatabase : RoomDatabase() {
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun workoutRecordDao(): WorkoutRecordDao
    abstract fun communityDao(): CommunityDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun checkInDao(): CheckInDao

    companion object {
        @Volatile
        private var INSTANCE: DinDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `checkin_records` (
                        `date` TEXT NOT NULL,
                        `mood` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `habitsSummary` TEXT NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        `syncedToCloud` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `emoji` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_completions` (
                        `habitId` INTEGER NOT NULL,
                        `date` TEXT NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`habitId`, `date`),
                        FOREIGN KEY(`habitId`) REFERENCES `habit_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_completions_date` ON `habit_completions` (`date`)")
            }
        }

        fun getInstance(context: Context): DinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DinDatabase::class.java,
                    "din_fitness.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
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
            val checkInDao = database.checkInDao()
            if (checkInDao.habitCount() == 0) {
                checkInDao.insertAllHabits(SeedData.defaultHabits())
                checkInDao.insertAllCheckIns(SeedData.initialCheckIns())
            }
        }

        suspend fun resetToDemoData(database: DinDatabase) {
            database.dailyLogDao().clearAll()
            database.workoutRecordDao().clearAll()
            database.communityDao().clearAllPosts()
            database.checkInDao().clearCheckIns()
            database.checkInDao().clearHabits()
            database.userProfileDao().upsert(SeedData.defaultProfile())
            database.dailyLogDao().insertAll(SeedData.initialDailyLogs())
            database.workoutRecordDao().insertAll(SeedData.initialWorkouts())
            database.communityDao().insertPosts(SeedData.initialPosts())
            database.communityDao().insertComments(SeedData.initialComments())
            database.checkInDao().insertAllHabits(SeedData.defaultHabits())
            database.checkInDao().insertAllCheckIns(SeedData.initialCheckIns())
        }
    }
}
