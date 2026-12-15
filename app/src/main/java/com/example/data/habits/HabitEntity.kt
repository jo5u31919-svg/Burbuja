package com.example.data.habits

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.habits.HabitScheduleCalculator
import java.util.Calendar

@Entity(tableName = "habits")
data class HabitEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val note: String = "",
  val hour: Int,
  val minute: Int,
  val daysMask: Int = ALL_DAYS_MASK,
  val colorArgb: Int = DEFAULT_HABIT_COLOR_ARGB,
  val isEnabled: Boolean = true,
  val snoozedUntilMillis: Long? = null,
  val lastCompletedDateKey: String? = null,
  val currentStreak: Int = 0,
  val bestStreak: Int = 0,
  val totalCompletedDays: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val formattedHabitTime: String
    get() = HabitScheduleCalculator.formatTime12h(hour, minute)

  val formattedReminderTime: String
    get() {
      val (remHour, remMinute) = HabitScheduleCalculator.computeReminderTime24(hour, minute)
      return HabitScheduleCalculator.formatTime12h(remHour, remMinute)
    }

  fun isDaySelected(calendarDayOfWeek: Int): Boolean {
    val bit = dayBitForCalendarDay(calendarDayOfWeek)
    return (daysMask and bit) != 0
  }

  companion object {
    const val DEFAULT_HABIT_COLOR_ARGB = 0xFFA855F7.toInt()

    const val DAY_SUN = 1 shl 0
    const val DAY_MON = 1 shl 1
    const val DAY_TUE = 1 shl 2
    const val DAY_WED = 1 shl 3
    const val DAY_THU = 1 shl 4
    const val DAY_FRI = 1 shl 5
    const val DAY_SAT = 1 shl 6

    const val WEEKDAYS_MASK = DAY_MON or DAY_TUE or DAY_WED or DAY_THU or DAY_FRI
    const val ALL_DAYS_MASK =
      DAY_SUN or DAY_MON or DAY_TUE or DAY_WED or DAY_THU or DAY_FRI or DAY_SAT

    fun dayBitForCalendarDay(calendarDayOfWeek: Int): Int =
      when (calendarDayOfWeek) {
        Calendar.SUNDAY -> DAY_SUN
        Calendar.MONDAY -> DAY_MON
        Calendar.TUESDAY -> DAY_TUE
        Calendar.WEDNESDAY -> DAY_WED
        Calendar.THURSDAY -> DAY_THU
        Calendar.FRIDAY -> DAY_FRI
        Calendar.SATURDAY -> DAY_SAT
        else -> 0
      }
  }
}
