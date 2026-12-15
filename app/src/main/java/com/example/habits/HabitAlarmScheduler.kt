package com.example.habits

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.habits.HabitEntity

class HabitAlarmScheduler(private val context: Context) {

  private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

  fun canScheduleExactAlarms(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }
  }

  fun schedule(habit: HabitEntity, nowMillis: Long = System.currentTimeMillis()): Long? {
    cancel(habit.id)
    val triggerAtMillis = HabitScheduleCalculator.computeNextTriggerMillis(habit, nowMillis) ?: return null
    val pendingIntent = buildPendingIntent(habit.id)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      if (alarmManager.canScheduleExactAlarms()) {
        alarmManager.setExactAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
      } else {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
      }
    } else {
      alarmManager.setExactAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        pendingIntent,
      )
    }

    return triggerAtMillis
  }

  fun cancel(habitId: Long) {
    val pendingIntent = buildPendingIntent(habitId)
    alarmManager.cancel(pendingIntent)
    pendingIntent.cancel()
  }

  fun rescheduleAll(habits: List<HabitEntity>) {
    habits.forEach { schedule(it) }
  }

  private fun buildPendingIntent(habitId: Long): PendingIntent {
    val intent =
      Intent(context, HabitAlarmReceiver::class.java).apply {
        action = HabitAlarmReceiver.ACTION_HABIT_REMINDER
        putExtra(HabitAlarmReceiver.EXTRA_HABIT_ID, habitId)
      }
    val requestCode = (REQUEST_CODE_BASE + (habitId % 100_000L).toInt())
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  companion object {
    private const val REQUEST_CODE_BASE = 40_000
  }
}
