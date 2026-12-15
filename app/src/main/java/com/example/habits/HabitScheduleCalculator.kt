package com.example.habits

import com.example.data.habits.HabitEntity
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class Time12HourParts(val hour12: Int, val minute: Int, val isPm: Boolean)

object HabitScheduleCalculator {

  const val LEAD_TIME_MILLIS = 5 * 60 * 1000L

  fun toHour24(hour12: Int, isPm: Boolean): Int {
    val normalized12 = ((hour12 - 1) % 12 + 12) % 12 + 1
    return if (!isPm) {
      if (normalized12 == 12) 0 else normalized12
    } else {
      if (normalized12 == 12) 12 else normalized12 + 12
    }
  }

  fun to12HourParts(hour24: Int, minute: Int = 0): Time12HourParts {
    val normalized24 = ((hour24 % 24) + 24) % 24
    val isPm = normalized24 >= 12
    val hour12 =
      when (normalized24 % 12) {
        0 -> 12
        else -> normalized24 % 12
      }
    return Time12HourParts(hour12 = hour12, minute = minute.coerceIn(0, 59), isPm = isPm)
  }

  fun computeReminderTime24(hour24: Int, minute: Int): Pair<Int, Int> {
    val safeHour = ((hour24 % 24) + 24) % 24
    val safeMinute = minute.coerceIn(0, 59)
    val totalMin = (safeHour * 60 + safeMinute - 5 + 1440) % 1440
    return (totalMin / 60) to (totalMin % 60)
  }

  fun formatTime12h(hour24: Int, minute: Int): String {
    val parts = to12HourParts(hour24, minute)
    val period = if (parts.isPm) "PM" else "AM"
    return String.format(Locale.US, "%02d:%02d %s", parts.hour12, parts.minute, period)
  }

  fun currentDateKey(
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): String {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
    return String.format(
      Locale.US,
      "%04d-%02d-%02d",
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  /**
   * Computes the next AlarmManager trigger timestamp in UTC millis (5 minutes before the habit
   * time, or snooze target if snoozed), returning null when disabled or no day is active.
   */
  fun computeNextTriggerMillis(
    habit: HabitEntity,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long? {
    if (!habit.isEnabled || habit.daysMask == 0) return null

    val snoozedUntil = habit.snoozedUntilMillis
    if (snoozedUntil != null && snoozedUntil > nowMillis) {
      return snoozedUntil
    }

    val todayKey = currentDateKey(nowMillis, timeZone)

    for (offsetDays in 0..7) {
      val candidateCal =
        Calendar.getInstance(timeZone).apply {
          timeInMillis = nowMillis
          add(Calendar.DAY_OF_YEAR, offsetDays)
          set(Calendar.HOUR_OF_DAY, habit.hour)
          set(Calendar.MINUTE, habit.minute)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }

      val dayOfWeek = candidateCal.get(Calendar.DAY_OF_WEEK)
      if (!habit.isDaySelected(dayOfWeek)) continue

      val candidateDateKey = currentDateKey(candidateCal.timeInMillis, timeZone)
      if (candidateDateKey == habit.lastCompletedDateKey && offsetDays == 0 && candidateDateKey == todayKey) {
        continue
      }

      val habitTimeMillis = candidateCal.timeInMillis
      val reminderTriggerMillis = habitTimeMillis - LEAD_TIME_MILLIS

      if (reminderTriggerMillis > nowMillis) {
        return reminderTriggerMillis
      }
    }

    return null
  }
}
