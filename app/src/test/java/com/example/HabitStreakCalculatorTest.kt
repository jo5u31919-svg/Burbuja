package com.example

import com.example.data.habits.HabitEntity
import com.example.habits.HabitScheduleCalculator
import com.example.habits.HabitStreakCalculator
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class HabitStreakCalculatorTest {

  private val utc: TimeZone = TimeZone.getTimeZone("UTC")

  @Test
  fun `first completion initializes streak and total days to 1`() {
    val habit = HabitEntity(id = 1L, title = "Agua", hour = 10, minute = 0)
    val dayMillis = millisFor(2026, Calendar.MONDAY, 16, 10, 0)

    val update = HabitStreakCalculator.computeOnComplete(habit, dayMillis, utc)

    assertEquals(1, update.currentStreak)
    assertEquals(1, update.bestStreak)
    assertEquals(1, update.totalCompletedDays)
  }

  @Test
  fun `consecutive scheduled days increment streak and idempotent same day keeps count`() {
    val monMillis = millisFor(2026, Calendar.NOVEMBER, 16, 10, 0) // Monday
    val tueMillis = millisFor(2026, Calendar.NOVEMBER, 17, 10, 0) // Tuesday
    val monKey = HabitScheduleCalculator.currentDateKey(monMillis, utc)

    val mondayHabit =
      HabitEntity(
        id = 1L,
        title = "Lectura",
        hour = 10,
        minute = 0,
        daysMask = HabitEntity.WEEKDAYS_MASK,
        currentStreak = 3,
        bestStreak = 5,
        totalCompletedDays = 8,
        lastCompletedDateKey = monKey,
      )

    // Completing again on Monday stays at 3 and 8
    val sameDayUpdate = HabitStreakCalculator.computeOnComplete(mondayHabit, monMillis, utc)
    assertEquals(3, sameDayUpdate.currentStreak)
    assertEquals(5, sameDayUpdate.bestStreak)
    assertEquals(8, sameDayUpdate.totalCompletedDays)

    // Completing on Tuesday increments streak to 4 and total to 9
    val nextDayUpdate = HabitStreakCalculator.computeOnComplete(mondayHabit, tueMillis, utc)
    assertEquals(4, nextDayUpdate.currentStreak)
    assertEquals(5, nextDayUpdate.bestStreak)
    assertEquals(9, nextDayUpdate.totalCompletedDays)
  }

  @Test
  fun `weekdays habit keeps streak over weekend and resets if weekday missed`() {
    val friMillis = millisFor(2026, Calendar.NOVEMBER, 20, 9, 0) // Friday
    val monMillis = millisFor(2026, Calendar.NOVEMBER, 23, 9, 0) // Monday
    val tueMillis = millisFor(2026, Calendar.NOVEMBER, 24, 9, 0) // Tuesday
    val friKey = HabitScheduleCalculator.currentDateKey(friMillis, utc)

    val habit =
      HabitEntity(
        id = 2L,
        title = "Estiramiento",
        hour = 9,
        minute = 0,
        daysMask = HabitEntity.WEEKDAYS_MASK,
        currentStreak = 4,
        bestStreak = 4,
        totalCompletedDays = 10,
        lastCompletedDateKey = friKey,
      )

    // On Monday, previous scheduled weekday was Friday -> streak still active (4)
    assertEquals(4, HabitStreakCalculator.effectiveCurrentStreak(habit, monMillis, utc))

    val monUpdate = HabitStreakCalculator.computeOnComplete(habit, monMillis, utc)
    assertEquals(5, monUpdate.currentStreak)
    assertEquals(5, monUpdate.bestStreak)
    assertEquals(11, monUpdate.totalCompletedDays)

    // On Tuesday without Monday completion, previous scheduled day was Monday -> resets to 0
    assertEquals(0, HabitStreakCalculator.effectiveCurrentStreak(habit, tueMillis, utc))

    val tueAfterMiss = HabitStreakCalculator.computeOnComplete(habit, tueMillis, utc)
    assertEquals(1, tueAfterMiss.currentStreak)
    assertEquals(4, tueAfterMiss.bestStreak)
    assertEquals(11, tueAfterMiss.totalCompletedDays)
  }

  private fun millisFor(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
    return Calendar.getInstance(utc).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
}
