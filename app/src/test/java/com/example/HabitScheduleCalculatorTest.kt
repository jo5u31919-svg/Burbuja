package com.example

import com.example.data.habits.HabitEntity
import com.example.habits.HabitScheduleCalculator
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HabitScheduleCalculatorTest {

  private val utc: TimeZone = TimeZone.getTimeZone("UTC")

  @Test
  fun `schedules reminder exactly 5 minutes before habit time`() {
    // 2026-12-15 10:00:00 UTC (Tuesday)
    val nowMillis =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 15, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    val habit =
      HabitEntity(
        id = 1L,
        title = "Estirar",
        hour = 10,
        minute = 30,
        daysMask = HabitEntity.ALL_DAYS_MASK,
      )

    val trigger = HabitScheduleCalculator.computeNextTriggerMillis(habit, nowMillis, utc)
    val expected =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 15, 10, 25, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    assertEquals(expected, trigger)
  }

  @Test
  fun `skips today when completed today and schedules next active day`() {
    // 2026-12-15 09:00:00 UTC (Tuesday)
    val nowMillis =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 15, 9, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    val habit =
      HabitEntity(
        id = 2L,
        title = "Leer",
        hour = 18,
        minute = 0,
        daysMask = HabitEntity.ALL_DAYS_MASK,
        lastCompletedDateKey = "2026-12-15",
      )

    val trigger = HabitScheduleCalculator.computeNextTriggerMillis(habit, nowMillis, utc)
    val expected =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 16, 17, 55, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    assertEquals(expected, trigger)
  }

  @Test
  fun `prioritizes active snooze timestamp when in the future`() {
    val nowMillis = 1_700_000_000_000L
    val snoozeTarget = nowMillis + 5 * 60_000L

    val habit =
      HabitEntity(
        id = 3L,
        title = "Agua",
        hour = 23,
        minute = 0,
        snoozedUntilMillis = snoozeTarget,
      )

    val trigger = HabitScheduleCalculator.computeNextTriggerMillis(habit, nowMillis, utc)
    assertNotNull(trigger)
    assertEquals(snoozeTarget, trigger)
  }

  @Test
  fun `disabled habit returns null trigger`() {
    val habit = HabitEntity(id = 4L, title = "Off", hour = 12, minute = 0, isEnabled = false)
    assertNull(HabitScheduleCalculator.computeNextTriggerMillis(habit, 1_700_000_000_000L, utc))
  }

  @Test
  fun `converts 12h plus AM PM accurately across all 24 hours`() {
    assertEquals(0, HabitScheduleCalculator.toHour24(12, isPm = false))
    assertEquals(1, HabitScheduleCalculator.toHour24(1, isPm = false))
    assertEquals(11, HabitScheduleCalculator.toHour24(11, isPm = false))
    assertEquals(12, HabitScheduleCalculator.toHour24(12, isPm = true))
    assertEquals(13, HabitScheduleCalculator.toHour24(1, isPm = true))
    assertEquals(23, HabitScheduleCalculator.toHour24(11, isPm = true))

    for (hour24 in 0..23) {
      val parts = HabitScheduleCalculator.to12HourParts(hour24, 45)
      assertEquals(hour24, HabitScheduleCalculator.toHour24(parts.hour12, parts.isPm))
      assertEquals(45, parts.minute)
    }
  }

  @Test
  fun `formats habit and 5-min reminder times clearly with AM and PM across boundaries`() {
    val midnight = HabitEntity(title = "Dormir", hour = 0, minute = 0)
    assertEquals("12:00 AM", midnight.formattedHabitTime)
    assertEquals("11:55 PM", midnight.formattedReminderTime)

    val noonCross = HabitEntity(title = "Almuerzo", hour = 12, minute = 3)
    assertEquals("12:03 PM", noonCross.formattedHabitTime)
    assertEquals("11:58 AM", noonCross.formattedReminderTime)

    val evening = HabitEntity(title = "Lectura", hour = 20, minute = 30)
    assertEquals("08:30 PM", evening.formattedHabitTime)
    assertEquals("08:25 PM", evening.formattedReminderTime)
  }

  @Test
  fun `converted PM hour schedules evening alarm instead of morning`() {
    // 2026-12-15 10:00:00 UTC
    val nowMillis =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 15, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    val eveningHour24 = HabitScheduleCalculator.toHour24(hour12 = 8, isPm = true)
    assertEquals(20, eveningHour24)

    val habit =
      HabitEntity(
        id = 5L,
        title = "Cierre del día",
        hour = eveningHour24,
        minute = 15,
        daysMask = HabitEntity.ALL_DAYS_MASK,
      )

    val trigger = HabitScheduleCalculator.computeNextTriggerMillis(habit, nowMillis, utc)
    val expected =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.DECEMBER, 15, 20, 10, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    assertEquals(expected, trigger)
  }
}
