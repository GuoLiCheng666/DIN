package com.din.fitness.domain

import com.din.fitness.data.local.entity.DailyLogEntity
import com.din.fitness.data.local.entity.WorkoutRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FitnessAnalyticsTest {

    @Test
    fun `calculateSleepHours handles overnight sleep accurately`() {
        assertEquals(7.5f, FitnessAnalytics.calculateSleepHours(23, 30, 7, 0), 0.01f)
        assertEquals(8.0f, FitnessAnalytics.calculateSleepHours(23, 0, 7, 0), 0.01f)
        assertEquals(6.5f, FitnessAnalytics.calculateSleepHours(1, 0, 7, 30), 0.01f)
    }

    @Test
    fun `evaluateSleep classifies sleep quality properly`() {
        assertEquals(SleepQuality.GREAT, FitnessAnalytics.evaluateSleep(7.5f))
        assertEquals(SleepQuality.MODERATE, FitnessAnalytics.evaluateSleep(5.5f))
        assertEquals(SleepQuality.LONG, FitnessAnalytics.evaluateSleep(10.5f))
    }

    @Test
    fun `computeWeeklyProgress counts distinct active days and consecutive goal weeks`() {
        val wednesday = LocalDate.of(2026, 12, 9) // Wednesday of that week
        val records = listOf(
            // Current week: 2 workouts on same day + 1 on another day => 2 active days
            workoutOn("2026-12-07", 20, 150),
            workoutOn("2026-12-07", 15, 100),
            workoutOn("2026-12-09", 30, 240),
            // Previous week: 3 distinct days (meets goal=3)
            workoutOn("2026-11-30", 20, 150),
            workoutOn("2026-12-02", 20, 150),
            workoutOn("2026-12-05", 20, 150),
            // Two weeks ago: 3 distinct days (meets goal=3)
            workoutOn("2026-11-23", 20, 150),
            workoutOn("2026-11-25", 20, 150),
            workoutOn("2026-11-27", 20, 150)
        )

        val summary = FitnessAnalytics.computeWeeklyProgress(
            records = records,
            weeklyGoal = 3,
            today = wednesday,
            isRestDayToday = false
        )

        assertEquals(2, summary.activeDaysThisWeek)
        assertEquals(65, summary.totalMinutesThisWeek)
        assertEquals(490, summary.totalCaloriesThisWeek)
        assertEquals(2, summary.consecutiveGoalWeeks)
        assertTrue(summary.warmEncouragement.contains("只差 1 次"))
    }

    @Test
    fun `computeWeeklyProgress switches to gentle recovery copy on rest day`() {
        val summary = FitnessAnalytics.computeWeeklyProgress(
            records = emptyList(),
            weeklyGoal = 4,
            today = LocalDate.of(2026, 12, 9),
            isRestDayToday = true
        )
        assertTrue(summary.warmEncouragement.contains("安心休息日"))
    }

    @Test
    fun `calculateBmi and latestWeightDelta compute expected values`() {
        assertEquals(22.5f, FitnessAnalytics.calculateBmi(65.0f, 170.0f)!!, 0.05f)
        assertNull(FitnessAnalytics.calculateBmi(null, 170.0f))

        val logs = listOf(
            DailyLogEntity(date = "2026-12-05", weightKg = 66.0f),
            DailyLogEntity(date = "2026-12-07", weightKg = 65.4f)
        )
        assertEquals(-0.6f, FitnessAnalytics.latestWeightDelta(logs)!!, 0.01f)
    }

    @Test
    fun `computeCheckInStreak preserves streak across rest days`() {
        val today = LocalDate.of(2026, 12, 7)
        val checked = setOf("2026-12-07", "2026-12-06", "2026-12-04")
        val rest = setOf("2026-12-05")
        assertEquals(3, FitnessAnalytics.computeCheckInStreak(checked, rest, today))
    }

    private fun workoutOn(date: String, minutes: Int, calories: Int) = WorkoutRecordEntity(
        courseId = "test",
        courseName = "Test Workout",
        category = "有氧",
        durationMinutes = minutes,
        caloriesBurned = calories,
        date = date
    )
}
