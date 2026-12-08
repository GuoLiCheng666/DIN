package com.din.fitness.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.din.fitness.data.local.entity.DailyLogEntity
import com.din.fitness.data.local.entity.UserProfileEntity
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import com.din.fitness.data.repository.CommunityRepository
import com.din.fitness.data.repository.HealthRepository
import com.din.fitness.data.repository.ProfileRepository
import com.din.fitness.data.repository.WorkoutRepository
import com.din.fitness.data.seed.SeedData
import com.din.fitness.domain.FitnessAnalytics
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class ProfileUiState(
    val profile: UserProfileEntity = SeedData.defaultProfile(),
    val recentLogs: List<DailyLogEntity> = emptyList(),
    val workouts: List<WorkoutRecordEntity> = emptyList(),
    val latestWeightKg: Float? = null,
    val bmi: Float? = null,
    val totalWorkoutCount: Int = 0,
    val totalWorkoutMinutes: Int = 0,
    val consecutiveGoalWeeks: Int = 0,
    val savedPostCount: Int = 0,
    val ownPostCount: Int = 0
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val healthRepository: HealthRepository,
    private val workoutRepository: WorkoutRepository,
    private val communityRepository: CommunityRepository
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        profileRepository.observeProfile(),
        healthRepository.observeRecentLogs(30),
        workoutRepository.observeAllRecords(),
        communityRepository.observeAllPosts()
    ) { profile, logs, workouts, posts ->
        val latestWeight = logs.firstOrNull { it.weightKg != null }?.weightKg
        val summary = FitnessAnalytics.computeWeeklyProgress(workouts, profile.weeklyWorkoutGoal)

        ProfileUiState(
            profile = profile,
            recentLogs = logs,
            workouts = workouts,
            latestWeightKg = latestWeight,
            bmi = FitnessAnalytics.calculateBmi(latestWeight, profile.heightCm),
            totalWorkoutCount = workouts.size,
            totalWorkoutMinutes = workouts.sumOf { it.durationMinutes },
            consecutiveGoalWeeks = summary.consecutiveGoalWeeks,
            savedPostCount = posts.count { it.isSaved },
            ownPostCount = posts.count { it.isOwnPost }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun updateProfile(updated: UserProfileEntity) {
        viewModelScope.launch {
            profileRepository.updateProfile(updated)
        }
    }

    fun updateAvatar(avatarUri: String) {
        viewModelScope.launch {
            profileRepository.updateProfile(uiState.value.profile.copy(avatarUri = avatarUri))
        }
    }

    fun exportBackup(context: Context, onReady: (File) -> Unit) {
        viewModelScope.launch {
            val file = profileRepository.exportBackupJson(context)
            onReady(file)
        }
    }

    fun resetDemoData(onDone: () -> Unit) {
        viewModelScope.launch {
            profileRepository.resetDemoData()
            onDone()
        }
    }

    companion object {
        fun factory(
            profileRepository: ProfileRepository,
            healthRepository: HealthRepository,
            workoutRepository: WorkoutRepository,
            communityRepository: CommunityRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProfileViewModel(
                    profileRepository,
                    healthRepository,
                    workoutRepository,
                    communityRepository
                ) as T
            }
        }
    }
}
