package com.example

import com.example.domain.DayProgressCalculator
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class DayProgressCalculatorTest {

  private val utc: TimeZone = TimeZone.getTimeZone("UTC")

  @Test
  fun `start of day returns nearly full day remaining`() {
    val startMillis =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 15, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    val progress = DayProgressCalculator.calculate(nowMillis = startMillis, timeZone = utc)

    assertEquals(86_399_999L, progress.remainingMillis)
    assertEquals(1.0f, progress.remainingFraction, 0.0001f)
    assertEquals("23:59:59", progress.formattedHms)
  }

  @Test
  fun `midday returns approximately fifty percent remaining`() {
    val noonMillis =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 15, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    val progress = DayProgressCalculator.calculate(nowMillis = noonMillis, timeZone = utc)

    assertEquals(11, progress.hours)
    assertEquals(59, progress.minutes)
    assertEquals(59, progress.seconds)
    assertEquals(0.5f, progress.remainingFraction, 0.001f)
  }

  @Test
  fun `end of day millisecond returns zero remaining`() {
    val endMillis =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 15, 23, 59, 59)
        set(Calendar.MILLISECOND, 999)
      }.timeInMillis

    val progress = DayProgressCalculator.calculate(nowMillis = endMillis, timeZone = utc)

    assertEquals(0L, progress.remainingMillis)
    assertEquals(0.0f, progress.remainingFraction, 0.0001f)
    assertEquals("00:00:00", progress.formattedHms)
  }
}
