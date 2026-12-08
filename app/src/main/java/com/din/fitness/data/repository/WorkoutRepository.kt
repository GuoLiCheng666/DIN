package com.din.fitness.data.repository

import com.din.fitness.data.catalog.WorkoutCatalog
import com.din.fitness.data.catalog.WorkoutCourse
import com.din.fitness.data.local.dao.WorkoutRecordDao
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

interface WorkoutRepository {
    fun getCourses(): List<WorkoutCourse>
    fun getCourseById(id: String): WorkoutCourse
    fun observeAllRecords(): Flow<List<WorkoutRecordEntity>>
    suspend fun logWorkout(
        courseId: String,
        courseName: String,
        category: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        date: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
        note: String = ""
    ): Long
    suspend fun deleteRecord(id: Long)
}

class LocalWorkoutRepository(
    private val workoutRecordDao: WorkoutRecordDao
) : WorkoutRepository {

    override fun getCourses(): List<WorkoutCourse> = WorkoutCatalog.courses

    override fun getCourseById(id: String): WorkoutCourse = WorkoutCatalog.findById(id)

    override fun observeAllRecords(): Flow<List<WorkoutRecordEntity>> =
        workoutRecordDao.observeAll()

    override suspend fun logWorkout(
        courseId: String,
        courseName: String,
        category: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        date: String,
        note: String
    ): Long {
        val entity = WorkoutRecordEntity(
            courseId = courseId,
            courseName = courseName,
            category = category,
            durationMinutes = durationMinutes.coerceAtLeast(1),
            caloriesBurned = caloriesBurned.coerceAtLeast(5),
            date = date,
            note = note.trim()
        )
        return workoutRecordDao.insert(entity)
    }

    override suspend fun deleteRecord(id: Long) {
        workoutRecordDao.deleteById(id)
    }
}
