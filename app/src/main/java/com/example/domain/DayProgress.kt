package com.example.domain

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class DayProgress(
  val remainingMillis: Long,
  val totalDayMillis: Long,
  val remainingFraction: Float,
  val remainingPercent: Float,
  val elapsedPercent: Float,
  val hours: Int,
  val minutes: Int,
  val seconds: Int,
  val millisPart: Int,
) {
  val formattedHms: String
    get() = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

  val formattedRemainingPercent: String
    get() = String.format(Locale.US, "%.1f%%", remainingPercent)

  val formattedElapsedPercent: String
    get() = String.format(Locale.US, "%.1f%%", elapsedPercent)
}

object DayProgressCalculator {

  fun calculate(
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): DayProgress {
    val startCal =
      Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val startOfDayMillis = startCal.timeInMillis

    val endCal =
      Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
      }
    val endOfDayMillis = endCal.timeInMillis

    val totalDayMillis = (endOfDayMillis - startOfDayMillis).coerceAtLeast(1L)
    val remainingMillis = (endOfDayMillis - nowMillis).coerceIn(0L, totalDayMillis)
    val remainingFraction =
      (remainingMillis.toDouble() / totalDayMillis.toDouble()).toFloat().coerceIn(0f, 1f)
    val remainingPercent = remainingFraction * 100f
    val elapsedPercent = ((1f - remainingFraction) * 100f).coerceIn(0f, 100f)

    val totalRemainingSeconds = remainingMillis / 1000L
    val hours = (totalRemainingSeconds / 3600L).toInt()
    val minutes = ((totalRemainingSeconds % 3600L) / 60L).toInt()
    val seconds = (totalRemainingSeconds % 60L).toInt()
    val millisPart = (remainingMillis % 1000L).toInt()

    return DayProgress(
      remainingMillis = remainingMillis,
      totalDayMillis = totalDayMillis,
      remainingFraction = remainingFraction,
      remainingPercent = remainingPercent,
      elapsedPercent = elapsedPercent,
      hours = hours,
      minutes = minutes,
      seconds = seconds,
      millisPart = millisPart,
    )
  }

  /**
   * Computes delay until shortly after the next whole-second boundary so timers stay aligned
   * without waking up the CPU unnecessarily between second ticks.
   */
  fun millisUntilNextSecondTick(nowMillis: Long = System.currentTimeMillis()): Long {
    val mod = nowMillis % 1000L
    return (1000L - mod + 20L).coerceIn(50L, 1020L)
  }
}
