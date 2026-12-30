package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
  // Tasks
  @Query("SELECT * FROM habit_tasks WHERE isArchived = 0 AND isDeleted = 0 ORDER BY id ASC")
  fun getAllTasks(): Flow<List<HabitTask>>

  @Query("SELECT * FROM habit_tasks WHERE isArchived = 0 AND isDeleted = 0 ORDER BY id ASC")
  fun getAllTasksDirect(): List<HabitTask>

  @Query("SELECT * FROM habit_tasks WHERE isDeleted = 1 ORDER BY deletedAt DESC, id DESC")
  fun getDeletedTasks(): Flow<List<HabitTask>>

  @Query("SELECT * FROM habit_tasks WHERE isDefault = 1 AND isArchived = 0 AND isDeleted = 0 ORDER BY id ASC")
  fun getDefaultTasks(): Flow<List<HabitTask>>

  @Query("SELECT * FROM habit_tasks WHERE id = :id LIMIT 1")
  suspend fun getTaskById(id: Long): HabitTask?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTask(task: HabitTask): Long

  @Update
  suspend fun updateTask(task: HabitTask)

  @Query("UPDATE habit_tasks SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
  suspend fun softDeleteTaskById(id: Long, deletedAt: Long)

  @Query("UPDATE habit_tasks SET isDeleted = 0, deletedAt = 0 WHERE id = :id")
  suspend fun recoverTaskById(id: Long)

  @Delete
  suspend fun deleteTask(task: HabitTask)

  @Query("DELETE FROM habit_tasks WHERE id = :id")
  suspend fun deleteTaskById(id: Long)

  @Query("SELECT * FROM habit_tasks WHERE isFromCalendar = 1 AND isDeleted = 0")
  suspend fun getCalendarImportedTasksDirect(): List<HabitTask>

  @Query("DELETE FROM habit_tasks WHERE isFromCalendar = 1")
  suspend fun deleteAllCalendarImportedTasks(): Int

  @Query("SELECT * FROM habit_tasks WHERE isFromGoogleTasks = 1 AND isDeleted = 0")
  suspend fun getGoogleTasksImportedDirect(): List<HabitTask>

  @Query("DELETE FROM habit_tasks WHERE isFromGoogleTasks = 1")
  suspend fun deleteAllGoogleTasksImported(): Int

  // Logs
  @Query("SELECT * FROM habit_task_logs WHERE date = :date")
  fun getLogsForDate(date: String): Flow<List<HabitTaskLog>>

  @Query("SELECT * FROM habit_task_logs WHERE taskId = :taskId AND date = :date LIMIT 1")
  suspend fun getLog(taskId: Long, date: String): HabitTaskLog?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrUpdateLog(log: HabitTaskLog): Long

  @Query("SELECT * FROM habit_task_logs")
  fun getAllLogs(): Flow<List<HabitTaskLog>>

  @Query("SELECT * FROM habit_task_logs")
  fun getAllLogsDirect(): List<HabitTaskLog>

  @Query("SELECT * FROM habit_task_logs WHERE date BETWEEN :startDate AND :endDate")
  fun getLogsBetweenDates(startDate: String, endDate: String): Flow<List<HabitTaskLog>>

  // Day Ratings
  @Query("SELECT * FROM day_ratings WHERE date = :date LIMIT 1")
  fun getDayRating(date: String): Flow<DayRating?>

  @Query("SELECT * FROM day_ratings WHERE date = :date LIMIT 1")
  suspend fun getDayRatingSync(date: String): DayRating?

  @Query("SELECT * FROM day_ratings")
  fun getAllRatings(): Flow<List<DayRating>>

  @Query("SELECT * FROM day_ratings WHERE date BETWEEN :startDate AND :endDate")
  fun getRatingsBetweenDates(startDate: String, endDate: String): Flow<List<DayRating>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrUpdateRating(dayRating: DayRating)

  @Query("DELETE FROM day_ratings WHERE date = :date")
  suspend fun deleteRating(date: String)

  // NEET Test Scores
  @Query("SELECT * FROM neet_test_scores ORDER BY date DESC, id DESC")
  fun getAllNeetScores(): Flow<List<NeetTestScore>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNeetScore(score: NeetTestScore): Long

  @Delete
  suspend fun deleteNeetScore(score: NeetTestScore)

  // Planned Tasks
  @Query("SELECT * FROM planned_tasks ORDER BY date ASC, id ASC")
  fun getAllPlannedTasks(): Flow<List<PlannedTask>>

  @Query("SELECT * FROM planned_tasks WHERE date >= :fromDate ORDER BY date ASC, id ASC")
  fun getUpcomingPlannedTasks(fromDate: String): Flow<List<PlannedTask>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlannedTask(task: PlannedTask): Long

  @Update
  suspend fun updatePlannedTask(task: PlannedTask)

  @Delete
  suspend fun deletePlannedTask(task: PlannedTask)

  @Query("DELETE FROM planned_tasks WHERE id = :id")
  suspend fun deletePlannedTaskById(id: Long)

  // NEET Chapters
  @Query("SELECT * FROM neet_chapters ORDER BY id ASC")
  fun getAllNeetChapters(): Flow<List<NeetChapter>>

  @Query("SELECT * FROM neet_chapters ORDER BY id ASC")
  fun getAllNeetChaptersDirect(): List<NeetChapter>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNeetChapter(chapter: NeetChapter): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllNeetChapters(chapters: List<NeetChapter>)

  @Update
  suspend fun updateNeetChapter(chapter: NeetChapter)

  @Delete
  suspend fun deleteNeetChapter(chapter: NeetChapter)

  @Query("DELETE FROM neet_chapters WHERE id = :id")
  suspend fun deleteNeetChapterById(id: Long)

  // NEET MCQ Questions
  @Query("SELECT * FROM mcq_questions ORDER BY chapterName ASC, id ASC")
  fun getAllMcqQuestions(): Flow<List<McqQuestion>>

  @Query("SELECT * FROM mcq_questions ORDER BY chapterName ASC, id ASC")
  suspend fun getAllMcqQuestionsDirect(): List<McqQuestion>

  @Query("SELECT * FROM mcq_questions WHERE id = :id LIMIT 1")
  suspend fun getMcqQuestionById(id: Long): McqQuestion?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMcqQuestion(question: McqQuestion): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllMcqQuestions(questions: List<McqQuestion>): List<Long>

  @Update
  suspend fun updateMcqQuestion(question: McqQuestion)

  @Update
  suspend fun updateAllMcqQuestions(questions: List<McqQuestion>)

  @Delete
  suspend fun deleteMcqQuestion(question: McqQuestion)

  @Query("DELETE FROM mcq_questions WHERE id = :id")
  suspend fun deleteMcqQuestionById(id: Long)

  @Query("DELETE FROM mcq_questions WHERE id IN (:ids)")
  suspend fun deleteMcqQuestionsByIds(ids: List<Long>): Int

  @Query("DELETE FROM mcq_questions")
  suspend fun clearAllMcqQuestions()

  @Query("SELECT * FROM mcq_questions WHERE LOWER(chapterName) = LOWER(:chapterName)")
  suspend fun getMcqQuestionsByChapterDirect(chapterName: String): List<McqQuestion>

  @Query("SELECT * FROM mcq_questions WHERE LOWER(chapterName) = LOWER(:chapterName) AND sourceType = :sourceType")
  suspend fun getMcqQuestionsByChapterAndSourceDirect(chapterName: String, sourceType: String): List<McqQuestion>

  @Query("SELECT * FROM mcq_questions WHERE sourceType = :sourceType")
  suspend fun getMcqQuestionsBySourceDirect(sourceType: String): List<McqQuestion>

  @Query("DELETE FROM mcq_questions WHERE LOWER(chapterName) = LOWER(:chapterName)")
  suspend fun deleteMcqQuestionsByChapter(chapterName: String): Int

  @Query("DELETE FROM mcq_questions WHERE LOWER(chapterName) = LOWER(:chapterName) AND sourceType = :sourceType")
  suspend fun deleteMcqQuestionsByChapterAndSource(chapterName: String, sourceType: String): Int

  @Query("DELETE FROM mcq_questions WHERE sourceType = :sourceType")
  suspend fun deleteMcqQuestionsBySource(sourceType: String): Int

  // NEET MCQ Test Attempts
  @Query("SELECT * FROM mcq_test_attempts ORDER BY timestamp DESC")
  fun getAllMcqTestAttempts(): Flow<List<McqTestAttempt>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMcqTestAttempt(attempt: McqTestAttempt): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllMcqTestAttempts(attempts: List<McqTestAttempt>)

  @Query("DELETE FROM mcq_test_attempts WHERE id = :id")
  suspend fun deleteMcqTestAttemptById(id: Long)

  @Query("DELETE FROM mcq_test_attempts")
  suspend fun clearAllMcqTestAttempts()

  // Plan Events
  @Query("SELECT * FROM plan_events ORDER BY startDate ASC, id ASC")
  fun getAllPlanEvents(): Flow<List<com.example.data.model.PlanEvent>>

  @Query("SELECT * FROM plan_events ORDER BY startDate ASC, id ASC")
  suspend fun getAllPlanEventsDirect(): List<com.example.data.model.PlanEvent>

  @Query("SELECT * FROM plan_events WHERE id = :id LIMIT 1")
  suspend fun getPlanEventById(id: Long): com.example.data.model.PlanEvent?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlanEvent(event: com.example.data.model.PlanEvent): Long

  @Update
  suspend fun updatePlanEvent(event: com.example.data.model.PlanEvent)

  @Delete
  suspend fun deletePlanEvent(event: com.example.data.model.PlanEvent)

  @Query("DELETE FROM plan_events WHERE id = :id")
  suspend fun deletePlanEventById(id: Long)

  @Query("SELECT * FROM habit_tasks WHERE eventId = :eventId LIMIT 1")
  suspend fun getTaskByEventId(eventId: Long): HabitTask?

  @Query("DELETE FROM habit_tasks WHERE eventId = :eventId")
  suspend fun deleteTaskByEventId(eventId: Long)

  // Batch insert helpers for Data Import
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllTasks(tasks: List<HabitTask>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllLogs(logs: List<HabitTaskLog>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllRatings(ratings: List<DayRating>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllNeetScores(scores: List<NeetTestScore>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllPlannedTasks(tasks: List<PlannedTask>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllPlanEvents(events: List<com.example.data.model.PlanEvent>)

  // Task Presets (independent storage, not added as active tasks until chosen)
  @Query("SELECT * FROM task_presets ORDER BY id ASC")
  fun getAllTaskPresets(): Flow<List<TaskPreset>>

  @Query("SELECT * FROM task_presets WHERE id = :id LIMIT 1")
  suspend fun getTaskPresetById(id: Long): TaskPreset?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTaskPreset(preset: TaskPreset): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllTaskPresets(presets: List<TaskPreset>)

  @Update
  suspend fun updateTaskPreset(preset: TaskPreset)

  @Delete
  suspend fun deleteTaskPreset(preset: TaskPreset)

  @Query("DELETE FROM task_presets WHERE id = :id")
  suspend fun deleteTaskPresetById(id: Long)

  // AI Chat History
  @Query("SELECT * FROM ai_chat_history ORDER BY isPinned DESC, timestamp DESC, id DESC")
  fun getAllAiChats(): Flow<List<com.example.data.model.AiChatEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAiChat(chat: com.example.data.model.AiChatEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllAiChats(chats: List<com.example.data.model.AiChatEntity>)

  @Query("DELETE FROM ai_chat_history WHERE id = :id")
  suspend fun deleteAiChatById(id: Long)

  @Query("DELETE FROM ai_chat_history WHERE id IN (:ids)")
  suspend fun deleteAiChatsByIds(ids: List<Long>)

  @Query("UPDATE ai_chat_history SET isPinned = :isPinned WHERE id = :id")
  suspend fun setAiChatPinned(id: Long, isPinned: Boolean)

  @Query("DELETE FROM ai_chat_history")
  suspend fun clearAiChatHistory()

  // Notes
  @Query("SELECT * FROM notes ORDER BY updatedAt DESC, id DESC")
  fun getAllNotes(): Flow<List<NoteEntity>>

  @Query("SELECT * FROM notes ORDER BY updatedAt DESC, id DESC")
  suspend fun getAllNotesSync(): List<NoteEntity>

  @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
  suspend fun getNoteById(id: Long): NoteEntity?

  @Query("SELECT * FROM notes WHERE isDeleted = 0 AND (chapterId = :chapterId OR (LOWER(subject) = LOWER(:subject) AND LOWER(chapterName) = LOWER(:chapterName))) ORDER BY updatedAt DESC, id DESC")
  suspend fun getNotesForChapterSync(chapterId: Long, subject: String, chapterName: String): List<NoteEntity>

  @Query("SELECT * FROM neet_chapters WHERE id = :id LIMIT 1")
  suspend fun getNeetChapterByIdSync(id: Long): NeetChapter?

  @Query("SELECT * FROM neet_chapters WHERE LOWER(subject) = LOWER(:subject) AND LOWER(name) = LOWER(:name) LIMIT 1")
  suspend fun getNeetChapterByNameSync(subject: String, name: String): NeetChapter?

  @Query("SELECT * FROM neet_chapters ORDER BY id ASC")
  suspend fun getAllNeetChaptersSync(): List<NeetChapter>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNote(note: NoteEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllNotes(notes: List<NoteEntity>)

  @Update
  suspend fun updateNote(note: NoteEntity)

  @Delete
  suspend fun deleteNote(note: NoteEntity)

  @Query("DELETE FROM notes WHERE id = :id")
  suspend fun deleteNoteById(id: Long)

  @Query("DELETE FROM notes")
  suspend fun clearAllNotes()

  @Query("DELETE FROM habit_tasks")
  suspend fun clearAllTasks()

  @Query("DELETE FROM habit_task_logs")
  suspend fun clearAllLogs()

  @Query("DELETE FROM day_ratings")
  suspend fun clearAllRatings()

  @Query("DELETE FROM neet_test_scores")
  suspend fun clearAllScores()

  @Query("DELETE FROM planned_tasks")
  suspend fun clearAllPlannedTasks()

  @Query("DELETE FROM plan_events")
  suspend fun clearAllPlanEvents()
}
