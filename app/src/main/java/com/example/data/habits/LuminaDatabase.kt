package com.example.data.habits

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [HabitEntity::class], version = 2, exportSchema = false)
abstract class LuminaDatabase : RoomDatabase() {
  abstract fun habitDao(): HabitDao

  companion object {
    @Volatile private var instance: LuminaDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE habits ADD COLUMN colorArgb INTEGER NOT NULL DEFAULT -5745161"
          )
          db.execSQL("ALTER TABLE habits ADD COLUMN currentStreak INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE habits ADD COLUMN bestStreak INTEGER NOT NULL DEFAULT 0")
          db.execSQL(
            "ALTER TABLE habits ADD COLUMN totalCompletedDays INTEGER NOT NULL DEFAULT 0"
          )
        }
      }

    fun getInstance(context: Context): LuminaDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                LuminaDatabase::class.java,
                "lumina_dia_habits.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { instance = it }
        }
    }
  }
}
