package com.din.fitness.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.din.fitness.data.local.entity.DailyLogEntity
import com.din.fitness.data.local.entity.UserProfileEntity
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import com.din.fitness.data.repository.HealthRepository
import com.din.fitness.data.repository.ProfileRepository
import com.din.fitness.data.repository.WorkoutRepository
import com.din.fitness.data.seed.SeedData
import com.din.fitness.domain.FitnessAnalytics
import com.din.fitness.domain.WeeklyProgressSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val dateStrip: List<LocalDate> = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) },
    val profile: UserProfileEntity = SeedData.defaultProfile(),
    val selectedLog: DailyLogEntity = DailyLogEntity(date = FitnessAnalytics.formatDate(LocalDate.now())),
    val recentLogs: List<DailyLogEntity> = emptyList(),
    val latestWeightKg: Float? = null,
    val latestWeightDelta: Float? = null,
    val latestWaistCm: Float? = null,
    val workoutDates: Set<String> = emptySet(),
    val restDates: Set<String> = emptySet(),
    val weeklySummary: WeeklyProgressSummary = FitnessAnalytics.computeWeeklyProgress(emptyList(), 4),
    val todayWorkoutRecords: List<WorkoutRecordEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val healthRepository: HealthRepository,
    private val workoutRepository: WorkoutRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    private val selectedLogFlow = selectedDateFlow.flatMapLatest { date ->
        healthRepository.observeLogByDate(FitnessAnalytics.formatDate(date))
    }

    val uiState: StateFlow<TodayUiState> = combine(
        selectedDateFlow,
        profileRepository.observeProfile(),
        selectedLogFlow,
        healthRepository.observeRecentLogs(30),
        workoutRepository.observeAllRecords()
    ) { selectedDate, profile, selectedLog, recentLogs, workouts ->
        val dateStr = FitnessAnalytics.formatDate(selectedDate)
        val effectiveLog = selectedLog ?: DailyLogEntity(date = dateStr)
        val todayStr = FitnessAnalytics.formatDate(LocalDate.now())
        val todayLog = recentLogs.firstOrNull { it.date == todayStr }

        val latestWeight = recentLogs.firstOrNull { it.weightKg != null }?.weightKg
        val latestWaist = recentLogs.firstOrNull { it.waistCm != null }?.waistCm
        val weightDelta = FitnessAnalytics.latestWeightDelta(recentLogs)

        val summary = FitnessAnalytics.computeWeeklyProgress(
            records = workouts,
            weeklyGoal = profile.weeklyWorkoutGoal,
            today = LocalDate.now(),
            isRestDayToday = todayLog?.isRestDay == true
        )

        TodayUiState(
            selectedDate = selectedDate,
            dateStrip = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) },
            profile = profile,
            selectedLog = effectiveLog,
            recentLogs = recentLogs,
            latestWeightKg = effectiveLog.weightKg ?: latestWeight,
            latestWeightDelta = weightDelta,
            latestWaistCm = effectiveLog.waistCm ?: latestWaist,
            workoutDates = workouts.map { it.date }.toSet(),
            restDates = recentLogs.filter { it.isRestDay }.map { it.date }.toSet(),
            weeklySummary = summary,
            todayWorkoutRecords = workouts.filter { it.date == dateStr }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState()
    )

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun adjustWater(delta: Int) {
        val dateStr = FitnessAnalytics.formatDate(selectedDateFlow.value)
        viewModelScope.launch {
            healthRepository.adjustWater(dateStr, delta)
        }
    }

    fun saveWeight(weightKg: Float) {
        val dateStr = FitnessAnalytics.formatDate(selectedDateFlow.value)
        viewModelScope.launch {
            healthRepository.saveWeight(dateStr, weightKg)
        }
    }

    fun saveWaist(waistCm: Float) {
        val dateStr = FitnessAnalytics.formatDate(selectedDateFlow.value)
        viewModelScope.launch {
            healthRepository.saveWaist(dateStr, waistCm)
        }
    }

    fun saveSleep(startHour: Int, startMin: Int, endHour: Int, endMin: Int) {
        val dateStr = FitnessAnalytics.formatDate(selectedDateFlow.value)
        val hours = FitnessAnalytics.calculateSleepHours(startHour, startMin, endHour, endMin)
        val startStr = "%02d:%02d".format(startHour, startMin)
        val endStr = "%02d:%02d".format(endHour, endMin)
        viewModelScope.launch {
            healthRepository.saveSleep(dateStr, startStr, endStr, hours)
        }
    }

    fun toggleRestDay() {
        val dateStr = FitnessAnalytics.formatDate(selectedDateFlow.value)
        viewModelScope.launch {
            healthRepository.toggleRestDay(dateStr)
        }
    }

    companion object {
        fun factory(
            healthRepository: HealthRepository,
            workoutRepository: WorkoutRepository,
            profileRepository: ProfileRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TodayViewModel(healthRepository, workoutRepository, profileRepository) as T
            }
        }
    }
}
