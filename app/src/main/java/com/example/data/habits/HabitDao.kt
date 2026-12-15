package com.example.data.habits

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
  @Query("SELECT * FROM habits ORDER BY hour ASC, minute ASC, id ASC")
  fun observeAll(): Flow<List<HabitEntity>>

  @Query("SELECT * FROM habits ORDER BY hour ASC, minute ASC, id ASC")
  suspend fun getAll(): List<HabitEntity>

  @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): HabitEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(habit: HabitEntity): Long

  @Query("DELETE FROM habits WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("UPDATE habits SET isEnabled = :enabled, snoozedUntilMillis = NULL WHERE id = :id")
  suspend fun updateEnabled(id: Long, enabled: Boolean)

  @Query("UPDATE habits SET snoozedUntilMillis = :snoozedUntilMillis WHERE id = :id")
  suspend fun updateSnooze(id: Long, snoozedUntilMillis: Long?)

  @Query(
    """
    UPDATE habits
    SET lastCompletedDateKey = :dateKey,
        snoozedUntilMillis = NULL,
        currentStreak = :currentStreak,
        bestStreak = :bestStreak,
        totalCompletedDays = :totalCompletedDays
    WHERE id = :id
    """
  )
  suspend fun markCompletedWithStreak(
    id: Long,
    dateKey: String,
    currentStreak: Int,
    bestStreak: Int,
    totalCompletedDays: Int,
  )
}
