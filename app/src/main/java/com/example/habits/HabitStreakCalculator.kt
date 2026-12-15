package com.example.habits

import com.example.data.habits.HabitEntity
import java.util.Calendar
import java.util.TimeZone

data class StreakUpdate(
  val currentStreak: Int,
  val bestStreak: Int,
  val totalCompletedDays: Int,
  val lastCompletedDateKey: String,
)

object HabitStreakCalculator {

  /**
   * Returns the effective active streak on [todayMillis], resetting to 0 if at least one
   * scheduled day passed between [HabitEntity.lastCompletedDateKey] and today without completion.
   */
  fun effectiveCurrentStreak(
    habit: HabitEntity,
    todayMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Int {
    val lastKey = habit.lastCompletedDateKey ?: return 0
    if (habit.currentStreak <= 0) return 0

    val todayKey = HabitScheduleCalculator.currentDateKey(todayMillis, timeZone)
    if (lastKey == todayKey) return habit.currentStreak

    val prevScheduledKey = previousScheduledDateKey(habit, todayMillis, timeZone)
    return if (prevScheduledKey != null && lastKey == prevScheduledKey) {
      habit.currentStreak
    } else {
      0
    }
  }

  fun computeOnComplete(
    habit: HabitEntity,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): StreakUpdate {
    val todayKey = HabitScheduleCalculator.currentDateKey(nowMillis, timeZone)
    if (habit.lastCompletedDateKey == todayKey) {
      return StreakUpdate(
        currentStreak = habit.currentStreak.coerceAtLeast(1),
        bestStreak = maxOf(habit.bestStreak, habit.currentStreak.coerceAtLeast(1)),
        totalCompletedDays = habit.totalCompletedDays.coerceAtLeast(1),
        lastCompletedDateKey = todayKey,
      )
    }

    val effectivePrior = effectiveCurrentStreak(habit, nowMillis, timeZone)
    val nextStreak = effectivePrior + 1
    return StreakUpdate(
      currentStreak = nextStreak,
      bestStreak = maxOf(habit.bestStreak, nextStreak),
      totalCompletedDays = habit.totalCompletedDays + 1,
      lastCompletedDateKey = todayKey,
    )
  }

  /**
   * Finds the most recent scheduled date strictly before [todayMillis] (looking back up to 7 days).
   */
  fun previousScheduledDateKey(
    habit: HabitEntity,
    todayMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): String? {
    if (habit.daysMask == 0) return null
    for (backDays in 1..7) {
      val cal =
        Calendar.getInstance(timeZone).apply {
          timeInMillis = todayMillis
          add(Calendar.DAY_OF_YEAR, -backDays)
        }
      if (habit.isDaySelected(cal.get(Calendar.DAY_OF_WEEK))) {
        return HabitScheduleCalculator.currentDateKey(cal.timeInMillis, timeZone)
      }
    }
    return null
  }
}
