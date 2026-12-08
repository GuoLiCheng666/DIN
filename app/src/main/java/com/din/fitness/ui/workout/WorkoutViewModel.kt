package com.din.fitness.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.din.fitness.data.catalog.WorkoutCategory
import com.din.fitness.data.catalog.WorkoutCourse
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import com.din.fitness.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkoutUiState(
    val selectedCategory: WorkoutCategory = WorkoutCategory.ALL,
    val courses: List<WorkoutCourse> = emptyList(),
    val records: List<WorkoutRecordEntity> = emptyList(),
    val totalMinutes: Int = 0,
    val totalCalories: Int = 0
)

class WorkoutViewModel(
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow(WorkoutCategory.ALL)
    private val allCourses = workoutRepository.getCourses()

    val uiState: StateFlow<WorkoutUiState> = combine(
        selectedCategory,
        workoutRepository.observeAllRecords()
    ) { category, records ->
        val filtered = if (category == WorkoutCategory.ALL) {
            allCourses
        } else {
            allCourses.filter { it.category == category }
        }
        WorkoutUiState(
            selectedCategory = category,
            courses = filtered,
            records = records,
            totalMinutes = records.sumOf { it.durationMinutes },
            totalCalories = records.sumOf { it.caloriesBurned }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkoutUiState(courses = allCourses)
    )

    fun selectCategory(category: WorkoutCategory) {
        selectedCategory.value = category
    }

    fun getCourseById(courseId: String): WorkoutCourse =
        workoutRepository.getCourseById(courseId)

    fun logCompletedWorkout(
        course: WorkoutCourse,
        actualMinutes: Int,
        note: String = ""
    ) {
        val safeMinutes = actualMinutes.coerceAtLeast(1)
        val calories = course.estimatedCalories(safeMinutes)
        viewModelScope.launch {
            workoutRepository.logWorkout(
                courseId = course.id,
                courseName = course.name,
                category = course.category.label,
                durationMinutes = safeMinutes,
                caloriesBurned = calories,
                note = note
            )
        }
    }

    fun logManualWorkout(
        name: String,
        category: WorkoutCategory,
        durationMinutes: Int,
        note: String
    ) {
        val safeMin = durationMinutes.coerceIn(1, 300)
        val kcalPerMin = when (category) {
            WorkoutCategory.FAT_BURN -> 9.5f
            WorkoutCategory.CARDIO -> 8.0f
            WorkoutCategory.STRENGTH -> 6.5f
            WorkoutCategory.MOBILITY -> 3.0f
            WorkoutCategory.ALL -> 6.5f
        }
        viewModelScope.launch {
            workoutRepository.logWorkout(
                courseId = "custom_${System.currentTimeMillis()}",
                courseName = name.trim().ifBlank { "${category.label}训练" },
                category = category.label,
                durationMinutes = safeMin,
                caloriesBurned = (safeMin * kcalPerMin).toInt(),
                note = note
            )
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            workoutRepository.deleteRecord(id)
        }
    }

    companion object {
        fun factory(workoutRepository: WorkoutRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WorkoutViewModel(workoutRepository) as T
                }
            }
    }
}
