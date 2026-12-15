package com.example.data.habits

import android.content.Context
import com.example.habits.HabitAlarmScheduler
import com.example.habits.HabitStreakCalculator
import kotlinx.coroutines.flow.Flow

class HabitRepository(
  private val habitDao: HabitDao,
  private val alarmScheduler: HabitAlarmScheduler,
) {
  val habits: Flow<List<HabitEntity>> = habitDao.observeAll()

  suspend fun getById(id: Long): HabitEntity? = habitDao.getById(id)

  suspend fun saveHabit(habit: HabitEntity): Long {
    val cleanHabit = habit.copy(snoozedUntilMillis = null)
    val insertedId = habitDao.upsert(cleanHabit)
    val finalId = if (cleanHabit.id != 0L) cleanHabit.id else insertedId
    val saved = habitDao.getById(finalId) ?: cleanHabit.copy(id = finalId)
    alarmScheduler.schedule(saved)
    return finalId
  }

  suspend fun deleteHabit(id: Long) {
    alarmScheduler.cancel(id)
    habitDao.deleteById(id)
  }

  suspend fun setHabitEnabled(id: Long, enabled: Boolean) {
    habitDao.updateEnabled(id, enabled)
    val updated = habitDao.getById(id)
    if (enabled && updated != null) {
      alarmScheduler.schedule(updated)
    } else {
      alarmScheduler.cancel(id)
    }
  }

  suspend fun completeHabitToday(id: Long) {
    val current = habitDao.getById(id) ?: return
    val update = HabitStreakCalculator.computeOnComplete(current)
    habitDao.markCompletedWithStreak(
      id = id,
      dateKey = update.lastCompletedDateKey,
      currentStreak = update.currentStreak,
      bestStreak = update.bestStreak,
      totalCompletedDays = update.totalCompletedDays,
    )
    val updated = habitDao.getById(id)
    if (updated != null && updated.isEnabled) {
      alarmScheduler.schedule(updated)
    }
  }

  suspend fun snoozeHabit(id: Long, minutes: Int) {
    val snoozedUntil = System.currentTimeMillis() + minutes * 60_000L
    habitDao.updateSnooze(id, snoozedUntil)
    val updated = habitDao.getById(id)
    if (updated != null && updated.isEnabled) {
      alarmScheduler.schedule(updated)
    }
  }

  suspend fun rescheduleAll() {
    val all = habitDao.getAll()
    alarmScheduler.rescheduleAll(all)
  }

  fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExactAlarms()

  companion object {
    fun create(context: Context): HabitRepository {
      val appContext = context.applicationContext
      val db = LuminaDatabase.getInstance(appContext)
      return HabitRepository(
        habitDao = db.habitDao(),
        alarmScheduler = HabitAlarmScheduler(appContext),
      )
    }
  }
}
