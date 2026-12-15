package com.example.habits

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.habits.HabitEntity
import com.example.data.habits.HabitRepository
import com.example.overlay.DayOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HabitAlarmReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    val action = intent.action

    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repository = HabitRepository.create(appContext)
        when (action) {
          Intent.ACTION_BOOT_COMPLETED -> {
            repository.rescheduleAll()
          }
          ACTION_HABIT_REMINDER -> {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            if (habitId <= 0L) return@launch
            val habit = repository.getById(habitId) ?: return@launch
            if (!habit.isEnabled) return@launch

            val todayKey = HabitScheduleCalculator.currentDateKey()
            val isSnoozeTrigger = habit.snoozedUntilMillis != null
            if (!isSnoozeTrigger && habit.lastCompletedDateKey == todayKey) {
              repository.completeHabitToday(habit.id)
              return@launch
            }

            if (Settings.canDrawOverlays(appContext)) {
              DayOverlayService.showHabitReminder(appContext, habit.id)
            } else {
              postFallbackHabitNotification(appContext, habit)
            }
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun postFallbackHabitNotification(context: Context, habit: HabitEntity) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val notificationManager =
      context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          FALLBACK_CHANNEL_ID,
          context.getString(R.string.habit_notification_channel_name),
          NotificationManager.IMPORTANCE_HIGH,
        )
      notificationManager.createNotificationChannel(channel)
    }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    val openPendingIntent =
      PendingIntent.getActivity(
        context,
        habit.id.toInt(),
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val bodyText =
      if (habit.note.isNotBlank()) "${habit.formattedHabitTime} · ${habit.note}"
      else context.getString(R.string.habit_reminder_time_format, habit.formattedHabitTime)

    val notification =
      NotificationCompat.Builder(context, FALLBACK_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_horizon)
        .setContentTitle(habit.title)
        .setContentText(bodyText)
        .setContentIntent(openPendingIntent)
        .setAutoCancel(true)
        .build()

    notificationManager.notify(FALLBACK_NOTIFICATION_BASE + habit.id.toInt(), notification)
  }

  companion object {
    const val ACTION_HABIT_REMINDER = "com.example.action.HABIT_REMINDER_ALARM"
    const val EXTRA_HABIT_ID = "extra_habit_id"

    private const val FALLBACK_CHANNEL_ID = "lumina_habit_fallback_channel"
    private const val FALLBACK_NOTIFICATION_BASE = 20_000
  }
}
