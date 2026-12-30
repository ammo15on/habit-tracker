package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AiChatEntity
import com.example.data.model.DayRating
import com.example.data.model.HabitTask
import com.example.data.model.HabitTaskLog
import com.example.data.model.McqQuestion
import com.example.data.model.McqTestAttempt
import com.example.data.model.NeetChapter
import com.example.data.model.NeetTestScore
import com.example.data.model.NoteEntity
import com.example.data.model.PlanEvent
import com.example.data.model.PlannedTask
import com.example.data.model.TaskPreset

@Database(
  entities = [
    HabitTask::class,
    HabitTaskLog::class,
    DayRating::class,
    NeetTestScore::class,
    PlannedTask::class,
    PlanEvent::class,
    NeetChapter::class,
    McqQuestion::class,
    McqTestAttempt::class,
    TaskPreset::class,
    AiChatEntity::class,
    NoteEntity::class
  ],
  version = 21,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun habitDao(): HabitDao

  companion object {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    private fun migrateAll(db: SupportSQLiteDatabase) {
      // 1. Ensure all active tables exist with exact schemas
      db.execSQL("CREATE TABLE IF NOT EXISTS `habit_tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `targetDate` TEXT, `repeatDaysMask` INTEGER NOT NULL, `targetTimeMinutes` INTEGER NOT NULL, `isDefault` INTEGER NOT NULL, `isStarred` INTEGER NOT NULL, `targetDates` TEXT, `startDate` TEXT, `endDate` TEXT, `noteText` TEXT NOT NULL, `noteImageUri` TEXT, `reminderTime` TEXT, `isArchived` INTEGER NOT NULL, `eventId` INTEGER, `isDeleted` INTEGER NOT NULL DEFAULT 0, `deletedAt` INTEGER NOT NULL DEFAULT 0, `isFromCalendar` INTEGER NOT NULL DEFAULT 0, `scheduledStartMinutes` INTEGER, `isFromGoogleTasks` INTEGER NOT NULL DEFAULT 0, `googleTaskId` TEXT)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `habit_task_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `taskId` INTEGER NOT NULL, `date` TEXT NOT NULL, `timeSpentSeconds` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, FOREIGN KEY(`taskId`) REFERENCES `habit_tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_task_logs_taskId_date` ON `habit_task_logs` (`taskId`, `date`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_task_logs_date` ON `habit_task_logs` (`date`)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `day_ratings` (`date` TEXT NOT NULL, `rating` TEXT NOT NULL, PRIMARY KEY(`date`))")
      db.execSQL("CREATE TABLE IF NOT EXISTS `neet_test_scores` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `testName` TEXT NOT NULL, `date` TEXT NOT NULL, `physicsScore` INTEGER NOT NULL, `chemistryScore` INTEGER NOT NULL, `botanyScore` INTEGER NOT NULL, `zoologyScore` INTEGER NOT NULL, `maxPhysics` INTEGER NOT NULL, `maxChemistry` INTEGER NOT NULL, `maxBotany` INTEGER NOT NULL, `maxZoology` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `planned_tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `date` TEXT NOT NULL, `targetTimeMinutes` INTEGER NOT NULL, `notes` TEXT NOT NULL, `isStarred` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `plan_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT NOT NULL, `taskTitle` TEXT NOT NULL, `taskTargetMinutes` INTEGER NOT NULL, `notes` TEXT NOT NULL, `subtasksJson` TEXT NOT NULL)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `neet_chapters` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `subject` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `isPyqDone` INTEGER NOT NULL, `isRevisionDone` INTEGER NOT NULL, `isExerciseDone` INTEGER NOT NULL DEFAULT 0, `isArDone` INTEGER NOT NULL DEFAULT 0, `ncertReadCount` INTEGER NOT NULL DEFAULT 0, `notes` TEXT NOT NULL, `customFlags` TEXT NOT NULL DEFAULT '')")
      db.execSQL("CREATE TABLE IF NOT EXISTS `mcq_questions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `chapterId` INTEGER NOT NULL, `chapterName` TEXT NOT NULL, `subject` TEXT NOT NULL, `questionText` TEXT NOT NULL, `optionA` TEXT NOT NULL, `optionB` TEXT NOT NULL, `optionC` TEXT NOT NULL, `optionD` TEXT NOT NULL, `correctOption` TEXT, `diagramPath` TEXT, `isBookmarked` INTEGER NOT NULL, `status` TEXT NOT NULL, `wrongStreakCorrectCount` INTEGER NOT NULL, `lastWrongCorrectTimestampMs` INTEGER NOT NULL, `lastAttemptTimestampMs` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `sourceType` TEXT NOT NULL DEFAULT 'USER_UPLOAD', `pyqTag` TEXT NOT NULL DEFAULT '', `sourcePagePath` TEXT, `showWholePage` INTEGER NOT NULL DEFAULT 0)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `mcq_test_attempts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `chapterSummary` TEXT NOT NULL, `timerMode` TEXT NOT NULL, `durationSeconds` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `wrongCount` INTEGER NOT NULL, `skippedCount` INTEGER NOT NULL, `bookmarkedCount` INTEGER NOT NULL, `unmappedCount` INTEGER NOT NULL, `score` INTEGER NOT NULL, `maxScore` INTEGER NOT NULL, `itemsJson` TEXT NOT NULL)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `task_presets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `targetTimeMinutes` INTEGER NOT NULL, `noteText` TEXT NOT NULL, `noteImageUri` TEXT)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `ai_chat_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `role` TEXT NOT NULL, `text` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `isError` INTEGER NOT NULL, `isCloud` INTEGER NOT NULL, `isPinned` INTEGER NOT NULL DEFAULT 0)")
      db.execSQL("CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `subject` TEXT NOT NULL, `chapterName` TEXT NOT NULL, `chapterId` INTEGER, `attachmentsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL DEFAULT 0, `deletedAt` INTEGER NOT NULL DEFAULT 0)")

      // Drop removed Tally table cleanly in v19
      try { db.execSQL("DROP TABLE IF EXISTS `neet_tally_counters`") } catch (_: Exception) {}

      // 2. Perform dynamic, safe column additions for older versions of existing tables
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `targetDates` TEXT") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `startDate` TEXT") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `endDate` TEXT") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `noteText` TEXT NOT NULL DEFAULT ''") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `noteImageUri` TEXT") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `reminderTime` TEXT") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `eventId` INTEGER") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `deletedAt` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `isFromCalendar` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `scheduledStartMinutes` INTEGER") } catch (_: Exception) {}

      try { db.execSQL("ALTER TABLE `habit_task_logs` ADD COLUMN `timeSpentSeconds` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_task_logs` ADD COLUMN `isCompleted` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}

      try { db.execSQL("ALTER TABLE `plan_events` ADD COLUMN `taskTitle` TEXT NOT NULL DEFAULT ''") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `plan_events` ADD COLUMN `taskTargetMinutes` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `plan_events` ADD COLUMN `notes` TEXT NOT NULL DEFAULT ''") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `plan_events` ADD COLUMN `subtasksJson` TEXT NOT NULL DEFAULT '[]'") } catch (_: Exception) {}

      try { db.execSQL("ALTER TABLE `neet_chapters` ADD COLUMN `isExerciseDone` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `neet_chapters` ADD COLUMN `isArDone` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `neet_chapters` ADD COLUMN `ncertReadCount` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `neet_chapters` ADD COLUMN `customFlags` TEXT NOT NULL DEFAULT ''") } catch (_: Exception) {}
      try { db.execSQL("UPDATE `neet_chapters` SET `ncertReadCount` = 1 WHERE `isRevisionDone` = 1 AND `ncertReadCount` = 0") } catch (_: Exception) {}

      try { db.execSQL("ALTER TABLE `ai_chat_history` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}

      try { db.execSQL("ALTER TABLE `notes` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `notes` ADD COLUMN `deletedAt` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}

      // v20: source tagging for curated 15-year NEET-pattern PYQ bank vs user-uploaded questions
      try { db.execSQL("ALTER TABLE `mcq_questions` ADD COLUMN `sourceType` TEXT NOT NULL DEFAULT 'USER_UPLOAD'") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `mcq_questions` ADD COLUMN `pyqTag` TEXT NOT NULL DEFAULT ''") } catch (_: Exception) {}

      // v21: whole-page toggle support for MCQ questions + Google Tasks sync tracking on HabitTask
      try { db.execSQL("ALTER TABLE `mcq_questions` ADD COLUMN `sourcePagePath` TEXT") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `mcq_questions` ADD COLUMN `showWholePage` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `isFromGoogleTasks` INTEGER NOT NULL DEFAULT 0") } catch (_: Exception) {}
      try { db.execSQL("ALTER TABLE `habit_tasks` ADD COLUMN `googleTaskId` TEXT") } catch (_: Exception) {}
    }

    private val MIGRATIONS: Array<Migration> = (1..20).map { startVersion ->
      object : Migration(startVersion, 21) {
        override fun migrate(db: SupportSQLiteDatabase) = migrateAll(db)
      }
    }.toTypedArray()

    fun getDatabase(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "habit_tracker.db"
        )
          .addMigrations(*MIGRATIONS)
          .fallbackToDestructiveMigration()
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
