package com.din.fitness.ui.checkin

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.din.fitness.data.local.CheckInPosterGenerator
import com.din.fitness.data.local.entity.CheckInRecordEntity
import com.din.fitness.data.local.entity.HabitItemEntity
import com.din.fitness.data.local.entity.UserProfileEntity
import com.din.fitness.data.preferences.AppPreferences
import com.din.fitness.data.preferences.CloudSession
import com.din.fitness.data.repository.CheckInRepository
import com.din.fitness.data.repository.HealthRepository
import com.din.fitness.data.repository.ProfileRepository
import com.din.fitness.data.seed.SeedData
import com.din.fitness.domain.FitnessAnalytics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

data class CheckInUiState(
    val today: LocalDate = LocalDate.now(),
    val displayMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: LocalDate = LocalDate.now(),
    val profile: UserProfileEntity = SeedData.defaultProfile(),
    val cloudSession: CloudSession = CloudSession(),
    val allCheckIns: List<CheckInRecordEntity> = emptyList(),
    val checkInMap: Map<String, CheckInRecordEntity> = emptyMap(),
    val restDates: Set<String> = emptySet(),
    val habits: List<HabitItemEntity> = emptyList(),
    val completedHabitIdsToday: Set<Long> = emptySet(),
    val streakDays: Int = 0,
    val totalCheckInDays: Int = 0,
    val isCheckedInToday: Boolean = false,
    val todayWaterCups: Int = 0
)

class CheckInViewModel(
    private val checkInRepository: CheckInRepository,
    private val healthRepository: HealthRepository,
    private val profileRepository: ProfileRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val displayMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val todayStr = FitnessAnalytics.formatDate(LocalDate.now())

    private val coreFlow = combine(
        checkInRepository.observeAllCheckIns(),
        checkInRepository.observeHabits(),
        checkInRepository.observeCompletedHabitIds(todayStr),
        healthRepository.observeRecentLogs(60)
    ) { checkIns, habits, completedIds, logs ->
        Quad(checkIns, habits, completedIds.toSet(), logs)
    }

    val uiState: StateFlow<CheckInUiState> = combine(
        displayMonthFlow,
        selectedDateFlow,
        profileRepository.observeProfile(),
        preferences.cloudSession,
        coreFlow
    ) { month, selectedDate, profile, session, (checkIns, habits, completedIds, logs) ->
        val map = checkIns.associateBy { it.date }
        val restDates = logs.filter { it.isRestDay }.map { it.date }.toSet()
        val streak = FitnessAnalytics.computeCheckInStreak(
            checkedInDates = map.keys,
            restDates = restDates,
            today = LocalDate.now()
        )
        val todayLog = logs.firstOrNull { it.date == todayStr }

        CheckInUiState(
            today = LocalDate.now(),
            displayMonth = month,
            selectedCalendarDate = selectedDate,
            profile = profile,
            cloudSession = session,
            allCheckIns = checkIns,
            checkInMap = map,
            restDates = restDates,
            habits = habits,
            completedHabitIdsToday = completedIds,
            streakDays = streak,
            totalCheckInDays = checkIns.size,
            isCheckedInToday = map.containsKey(todayStr),
            todayWaterCups = todayLog?.waterCups ?: 0
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CheckInUiState()
    )

    fun shiftMonth(deltaMonths: Long) {
        displayMonthFlow.value = displayMonthFlow.value.plusMonths(deltaMonths)
    }

    fun selectCalendarDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun toggleHabitToday(habitId: Long) {
        viewModelScope.launch {
            checkInRepository.toggleHabit(habitId, todayStr)
        }
    }

    fun addHabit(title: String, emoji: String) {
        viewModelScope.launch {
            checkInRepository.addHabit(title, emoji)
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            checkInRepository.deleteHabit(habitId)
        }
    }

    fun submitTodayCheckIn(
        mood: String,
        note: String,
        onComplete: (syncedToCloud: Boolean) -> Unit
    ) {
        val state = uiState.value
        val doneCount = state.completedHabitIdsToday.size
        val totalCount = state.habits.size
        val habitsSummary = if (totalCount > 0) {
            "完成 $doneCount/$totalCount 项日常微习惯 · 饮水 ${state.todayWaterCups} 杯"
        } else {
            "今日饮水 ${state.todayWaterCups} 杯"
        }

        viewModelScope.launch {
            val synced = checkInRepository.performCheckIn(
                date = todayStr,
                mood = mood,
                note = note,
                habitsSummary = habitsSummary
            )
            onComplete(synced)
        }
    }

    fun generatePoster(context: Context, onReady: (File) -> Unit) {
        val state = uiState.value
        val todayRec = state.checkInMap[todayStr]
        val dateText = "${state.today.year}年${state.today.monthValue}月${state.today.dayOfMonth}日"
        val summary = todayRec?.habitsSummary?.ifBlank { null }
            ?: "完成 ${state.completedHabitIdsToday.size}/${state.habits.size} 项微习惯 · 饮水 ${state.todayWaterCups} 杯"

        viewModelScope.launch {
            val file = CheckInPosterGenerator.generatePoster(
                context = context,
                nickname = state.profile.nickname,
                dateText = dateText,
                streakDays = state.streakDays.coerceAtLeast(1),
                totalDays = state.totalCheckInDays.coerceAtLeast(1),
                mood = todayRec?.mood ?: "元气满满",
                note = todayRec?.note.orEmpty(),
                summaryLine = summary
            )
            onReady(file)
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    companion object {
        fun factory(
            checkInRepository: CheckInRepository,
            healthRepository: HealthRepository,
            profileRepository: ProfileRepository,
            preferences: AppPreferences
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CheckInViewModel(
                    checkInRepository,
                    healthRepository,
                    profileRepository,
                    preferences
                ) as T
            }
        }
    }
}
