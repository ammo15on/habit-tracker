package com.example.data.repository

import com.example.data.db.HabitDao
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
import com.example.data.model.RatingType
import com.example.data.model.TaskPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.withLock

class HabitRepository(private val dao: HabitDao) {

  val allTasks: Flow<List<HabitTask>> = dao.getAllTasks()
  val deletedTasks: Flow<List<HabitTask>> = dao.getDeletedTasks()
  val defaultTasks: Flow<List<HabitTask>> = dao.getDefaultTasks()
  val allTaskPresets: Flow<List<TaskPreset>> = dao.getAllTaskPresets()
  val allRatings: Flow<List<DayRating>> = dao.getAllRatings()
  val allLogs: Flow<List<HabitTaskLog>> = dao.getAllLogs()
  val allNeetScores: Flow<List<NeetTestScore>> = dao.getAllNeetScores()
  val allPlannedTasks: Flow<List<PlannedTask>> = dao.getAllPlannedTasks()
  val allNeetChapters: Flow<List<NeetChapter>> = dao.getAllNeetChapters()
  val allMcqQuestions: Flow<List<McqQuestion>> = dao.getAllMcqQuestions()
  val allMcqTestAttempts: Flow<List<McqTestAttempt>> = dao.getAllMcqTestAttempts()
  val allPlanEvents: Flow<List<PlanEvent>> = dao.getAllPlanEvents()
  val allNotes: Flow<List<NoteEntity>> = dao.getAllNotes()

  fun getLogsForDate(date: String): Flow<List<HabitTaskLog>> = dao.getLogsForDate(date)

  fun getDayRating(date: String): Flow<DayRating?> = dao.getDayRating(date)

  suspend fun insertTask(
    name: String,
    targetDate: String? = null,
    repeatDaysMask: Int = 0,
    targetTimeMinutes: Int = 0,
    isDefault: Boolean = false,
    isStarred: Boolean = false,
    noteText: String = "",
    noteImageUri: String? = null,
    reminderTime: String? = null,
    isFromCalendar: Boolean = false,
    scheduledStartMinutes: Int? = null,
    isFromGoogleTasks: Boolean = false,
    googleTaskId: String? = null
  ): Long {
    val task = HabitTask(
      name = name,
      targetDate = targetDate,
      repeatDaysMask = repeatDaysMask,
      targetTimeMinutes = targetTimeMinutes,
      isDefault = isDefault,
      isStarred = isStarred,
      noteText = noteText,
      noteImageUri = noteImageUri,
      reminderTime = reminderTime,
      isFromCalendar = isFromCalendar,
      scheduledStartMinutes = scheduledStartMinutes,
      isFromGoogleTasks = isFromGoogleTasks,
      googleTaskId = googleTaskId
    )
    return dao.insertTask(task)
  }

  suspend fun insertTaskEntity(task: HabitTask): Long = dao.insertTask(task)

  suspend fun getCalendarImportedTasksDirect(): List<HabitTask> =
    dao.getCalendarImportedTasksDirect()

  suspend fun deleteAllCalendarImportedTasks(): Int =
    dao.deleteAllCalendarImportedTasks()

  suspend fun getGoogleTasksImportedDirect(): List<HabitTask> =
    dao.getGoogleTasksImportedDirect()

  suspend fun deleteAllGoogleTasksImported(): Int =
    dao.deleteAllGoogleTasksImported()

  suspend fun deleteTask(task: HabitTask) {
    dao.deleteTask(task)
  }

  suspend fun deleteTaskById(taskId: Long) {
    dao.deleteTaskById(taskId)
  }

  suspend fun softDeleteTaskById(taskId: Long, deletedAt: Long = System.currentTimeMillis()) {
    dao.softDeleteTaskById(taskId, deletedAt)
  }

  suspend fun recoverTaskById(taskId: Long) {
    dao.recoverTaskById(taskId)
  }

  suspend fun updateTask(task: HabitTask) {
    dao.updateTask(task)
  }

  private val logMutex = kotlinx.coroutines.sync.Mutex()
  private val subtaskMutex = kotlinx.coroutines.sync.Mutex()

  suspend fun addTimeToTask(taskId: Long, date: String, additionalSeconds: Long) {
    if (additionalSeconds <= 0L) return
    if (taskId <= 0L) {
      subtaskMutex.withLock {
        val events = dao.getAllPlanEventsDirect()
        for (ev in events) {
          val subtasks = ev.getSubtasks()
          val matchIdx = subtasks.indexOfFirst { PlanEvent.syntheticTaskIdForSubtask(it.id) == taskId }
          if (matchIdx >= 0) {
            val updated = subtasks.toMutableList()
            val cur = updated[matchIdx]
            updated[matchIdx] = cur.copy(timeSpentSeconds = (cur.timeSpentSeconds + additionalSeconds).coerceAtLeast(0L))
            dao.updatePlanEvent(ev.copy(subtasksJson = PlanEvent.serializeSubtasks(updated)))
            return@withLock
          }
        }
      }
      return
    }
    logMutex.withLock {
      if (dao.getTaskById(taskId) == null) return
      try {
        val existing = dao.getLog(taskId, date)
        if (existing != null) {
          val updated = existing.copy(
            timeSpentSeconds = existing.timeSpentSeconds + additionalSeconds
          )
          dao.insertOrUpdateLog(updated)
        } else {
          val newLog = HabitTaskLog(
            taskId = taskId,
            date = date,
            timeSpentSeconds = additionalSeconds,
            isCompleted = false
          )
          dao.insertOrUpdateLog(newLog)
        }
      } catch (_: android.database.sqlite.SQLiteConstraintException) {
        // Task was removed concurrently; ignore safely instead of crashing
      }
    }
  }

  suspend fun setTimeSpent(taskId: Long, date: String, totalSeconds: Long) {
    val safeSeconds = totalSeconds.coerceAtLeast(0L)
    if (taskId <= 0L) {
      saveEventSubtaskTime(taskId, safeSeconds)
      return
    }
    logMutex.withLock {
      if (dao.getTaskById(taskId) == null) return
      try {
        val existing = dao.getLog(taskId, date)
        if (existing != null) {
          val updated = existing.copy(timeSpentSeconds = safeSeconds)
          dao.insertOrUpdateLog(updated)
        } else {
          val newLog = HabitTaskLog(
            taskId = taskId,
            date = date,
            timeSpentSeconds = safeSeconds,
            isCompleted = false
          )
          dao.insertOrUpdateLog(newLog)
        }
      } catch (_: android.database.sqlite.SQLiteConstraintException) {
        // Task was removed concurrently; ignore safely instead of crashing
      }
    }
  }

  suspend fun toggleTaskComplete(taskId: Long, date: String) {
    if (taskId <= 0L) return
    logMutex.withLock {
      if (dao.getTaskById(taskId) == null) return
      try {
        val existing = dao.getLog(taskId, date)
        if (existing != null) {
          val updated = existing.copy(isCompleted = !existing.isCompleted)
          dao.insertOrUpdateLog(updated)
        } else {
          val newLog = HabitTaskLog(
            taskId = taskId,
            date = date,
            timeSpentSeconds = 0,
            isCompleted = true
          )
          dao.insertOrUpdateLog(newLog)
        }
      } catch (_: android.database.sqlite.SQLiteConstraintException) {
        // Task was removed concurrently; ignore safely instead of crashing
      }
    }
  }

  suspend fun saveEventSubtaskTime(syntheticTaskId: Long, elapsedSeconds: Long) {
    subtaskMutex.withLock {
      val events = dao.getAllPlanEventsDirect()
      for (ev in events) {
        val subtasks = ev.getSubtasks()
        val idx = subtasks.indexOfFirst { PlanEvent.syntheticTaskIdForSubtask(it.id) == syntheticTaskId }
        if (idx >= 0) {
          val updated = subtasks.toMutableList()
          updated[idx] = updated[idx].copy(timeSpentSeconds = elapsedSeconds.coerceAtLeast(0L))
          dao.updatePlanEvent(ev.copy(subtasksJson = PlanEvent.serializeSubtasks(updated)))
          return@withLock
        }
      }
    }
  }

  suspend fun updateEventSubtaskSchedule(
    syntheticTaskId: Long,
    startMinutes: Int?,
    durationMinutes: Int?
  ) {
    subtaskMutex.withLock {
      val events = dao.getAllPlanEventsDirect()
      for (ev in events) {
        val subtasks = ev.getSubtasks()
        val idx = subtasks.indexOfFirst { PlanEvent.syntheticTaskIdForSubtask(it.id) == syntheticTaskId }
        if (idx >= 0) {
          val cur = subtasks[idx]
          val updated = subtasks.toMutableList()
          val cleanTitle = PlanEvent.cleanSubtaskTitle(cur.title, ev.title)
          val resolvedDuration = durationMinutes?.coerceIn(5, 720) ?: cur.durationMinutes.takeIf { it > 0 } ?: 30
          val updatedNote = if (cur.noteText.isBlank()) {
            PlanEvent.buildSubtaskFallbackNote(ev, cur, startMinutes, resolvedDuration)
          } else {
            cur.noteText
          }
          updated[idx] = cur.copy(
            title = cleanTitle,
            startMinutes = startMinutes?.coerceIn(0, 1439),
            durationMinutes = resolvedDuration,
            noteText = updatedNote
          )
          dao.updatePlanEvent(ev.copy(subtasksJson = PlanEvent.serializeSubtasks(updated)))
          return@withLock
        }
      }
    }
  }

  suspend fun updateEventSubtaskDetails(
    syntheticTaskId: Long,
    newTitle: String,
    newDurationMinutes: Int,
    newNoteText: String,
    newStartMinutes: Int?
  ) {
    subtaskMutex.withLock {
      val events = dao.getAllPlanEventsDirect()
      for (ev in events) {
        val subtasks = ev.getSubtasks()
        val idx = subtasks.indexOfFirst { PlanEvent.syntheticTaskIdForSubtask(it.id) == syntheticTaskId }
        if (idx >= 0) {
          val cur = subtasks[idx]
          val updated = subtasks.toMutableList()
          updated[idx] = cur.copy(
            title = newTitle.trim().ifBlank { cur.title },
            durationMinutes = newDurationMinutes.coerceIn(0, 720).let { if (it > 0) it else 30 },
            noteText = newNoteText.trim(),
            startMinutes = newStartMinutes?.coerceIn(0, 1439)
          )
          dao.updatePlanEvent(ev.copy(subtasksJson = PlanEvent.serializeSubtasks(updated)))
          return@withLock
        }
      }
    }
  }

  suspend fun deleteEventSubtask(syntheticTaskId: Long) {
    subtaskMutex.withLock {
      val events = dao.getAllPlanEventsDirect()
      for (ev in events) {
        val subtasks = ev.getSubtasks()
        if (subtasks.any { PlanEvent.syntheticTaskIdForSubtask(it.id) == syntheticTaskId }) {
          val updated = subtasks.filterNot { PlanEvent.syntheticTaskIdForSubtask(it.id) == syntheticTaskId }
          dao.updatePlanEvent(ev.copy(subtasksJson = PlanEvent.serializeSubtasks(updated)))
          return@withLock
        }
      }
    }
  }

  suspend fun setDayRating(date: String, ratingType: RatingType) {
    val existing = dao.getDayRatingSync(date)
    if (existing != null && existing.rating == ratingType.name) {
      dao.deleteRating(date)
    } else {
      val rating = DayRating(date = date, rating = ratingType.name)
      dao.insertOrUpdateRating(rating)
    }
  }

  // NEET test score operations
  suspend fun insertNeetScore(score: NeetTestScore): Long = dao.insertNeetScore(score)

  suspend fun deleteNeetScore(score: NeetTestScore) = dao.deleteNeetScore(score)

  // Planned tasks operations
  suspend fun insertPlannedTask(task: PlannedTask): Long = dao.insertPlannedTask(task)

  suspend fun updatePlannedTask(task: PlannedTask) = dao.updatePlannedTask(task)

  suspend fun deletePlannedTask(task: PlannedTask) = dao.deletePlannedTask(task)

  suspend fun deletePlannedTaskById(id: Long) = dao.deletePlannedTaskById(id)

  // NEET Chapter operations
  suspend fun insertNeetChapter(chapter: NeetChapter): Long {
    val id = dao.insertNeetChapter(chapter)
    if (chapter.notes.isNotBlank()) {
      syncChapterNotesFieldToNoteEntity(chapter.copy(id = id))
    }
    return id
  }

  suspend fun insertAllNeetChapters(chapters: List<NeetChapter>) = dao.insertAllNeetChapters(chapters)

  suspend fun updateNeetChapter(chapter: NeetChapter) {
    val previous = dao.getNeetChapterByIdSync(chapter.id)
    dao.updateNeetChapter(chapter)
    if (previous != null && previous.notes != chapter.notes) {
      syncChapterNotesFieldToNoteEntity(chapter)
    }
  }

  suspend fun deleteNeetChapter(chapter: NeetChapter) = dao.deleteNeetChapter(chapter)

  suspend fun deleteNeetChapterById(id: Long) = dao.deleteNeetChapterById(id)

  // Notes + Two-Way Chapter Sync
  suspend fun getAllNotesSync(): List<NoteEntity> = dao.getAllNotesSync()

  suspend fun saveNoteWithChapterSync(note: NoteEntity): Long {
    val now = System.currentTimeMillis()
    val linkedChapter = when {
      note.chapterId != null -> dao.getNeetChapterByIdSync(note.chapterId)
      note.subject.isNotBlank() && note.chapterName.isNotBlank() ->
        dao.getNeetChapterByNameSync(note.subject.trim(), note.chapterName.trim())
      else -> null
    }

    val normalized = note.copy(
      title = note.title.trim(),
      subject = linkedChapter?.subject ?: note.subject.trim(),
      chapterName = linkedChapter?.name ?: note.chapterName.trim(),
      chapterId = linkedChapter?.id ?: note.chapterId,
      createdAt = if (note.id == 0L) now else note.createdAt,
      updatedAt = now
    )

    val savedId = if (normalized.id == 0L) {
      dao.insertNote(normalized)
    } else {
      dao.updateNote(normalized)
      normalized.id
    }

    if (linkedChapter != null) {
      refreshChapterNotesSummary(linkedChapter)
    }
    return savedId
  }

  suspend fun deleteNoteWithChapterSync(note: NoteEntity) {
    val linkedChapter = when {
      note.chapterId != null -> dao.getNeetChapterByIdSync(note.chapterId)
      note.subject.isNotBlank() && note.chapterName.isNotBlank() ->
        dao.getNeetChapterByNameSync(note.subject, note.chapterName)
      else -> null
    }
    dao.deleteNote(note)
    if (linkedChapter != null) {
      refreshChapterNotesSummary(linkedChapter)
    }
  }

  suspend fun syncLegacyChapterNotesToNotesTable() {
    val chapters = dao.getAllNeetChaptersSync()
    for (chapter in chapters) {
      if (chapter.notes.isNotBlank()) {
        val existingNotes = dao.getNotesForChapterSync(chapter.id, chapter.subject, chapter.name)
        if (existingNotes.isEmpty()) {
          dao.insertNote(
            NoteEntity(
              title = "${chapter.name} Notes",
              content = chapter.notes,
              subject = chapter.subject,
              chapterName = chapter.name,
              chapterId = chapter.id,
              createdAt = System.currentTimeMillis(),
              updatedAt = System.currentTimeMillis()
            )
          )
        }
      }
    }
  }

  private suspend fun syncChapterNotesFieldToNoteEntity(chapter: NeetChapter) {
    val existingNotes = dao.getNotesForChapterSync(chapter.id, chapter.subject, chapter.name)
    val now = System.currentTimeMillis()
    if (existingNotes.isEmpty()) {
      if (chapter.notes.isNotBlank()) {
        dao.insertNote(
          NoteEntity(
            title = "${chapter.name} Notes",
            content = chapter.notes,
            subject = chapter.subject,
            chapterName = chapter.name,
            chapterId = chapter.id,
            createdAt = now,
            updatedAt = now
          )
        )
      }
    } else if (existingNotes.size == 1 && chapter.notes.isNotBlank()) {
      dao.updateNote(
        existingNotes.first().copy(
          content = chapter.notes,
          chapterId = chapter.id,
          updatedAt = now
        )
      )
    }
  }

  private suspend fun refreshChapterNotesSummary(chapter: NeetChapter) {
    val notes = dao.getNotesForChapterSync(chapter.id, chapter.subject, chapter.name)
    val summary = notes.joinToString("\n") { n ->
      val body = n.content.trim()
      val title = n.title.trim()
      val attachments = n.getAttachments()
      val mediaTag = if (attachments.isNotEmpty()) {
        val imgs = attachments.count { it.type == NoteEntity.TYPE_IMAGE }
        val pdfs = attachments.count { it.type == NoteEntity.TYPE_PDF }
        listOfNotNull(
          if (imgs > 0) "${imgs} img" else null,
          if (pdfs > 0) "${pdfs} PDF" else null
        ).joinToString(", ")
      } else ""
      when {
        body.isNotBlank() -> body
        title.isNotBlank() && mediaTag.isNotBlank() -> "$title ($mediaTag)"
        title.isNotBlank() -> title
        mediaTag.isNotBlank() -> "Attachments: $mediaTag"
        else -> ""
      }
    }.trim()
    if (summary != chapter.notes) {
      dao.updateNeetChapter(chapter.copy(notes = summary))
    }
  }

  // NEET MCQ Question Bank operations
  suspend fun getAllMcqQuestionsDirect(): List<McqQuestion> = dao.getAllMcqQuestionsDirect()

  suspend fun insertMcqQuestion(question: McqQuestion): Long = dao.insertMcqQuestion(question)

  suspend fun insertAllMcqQuestions(questions: List<McqQuestion>): List<Long> = dao.insertAllMcqQuestions(questions)

  suspend fun updateMcqQuestion(question: McqQuestion) = dao.updateMcqQuestion(question)

  suspend fun updateAllMcqQuestions(questions: List<McqQuestion>) = dao.updateAllMcqQuestions(questions)

  suspend fun deleteMcqQuestion(question: McqQuestion) = dao.deleteMcqQuestion(question)

  suspend fun deleteMcqQuestionById(id: Long) = dao.deleteMcqQuestionById(id)

  suspend fun deleteMcqQuestionsByIds(ids: List<Long>): Int =
    if (ids.isEmpty()) 0 else dao.deleteMcqQuestionsByIds(ids)

  suspend fun getMcqQuestionsByChapterDirect(chapterName: String): List<McqQuestion> =
    dao.getMcqQuestionsByChapterDirect(chapterName)

  suspend fun getMcqQuestionsByChapterAndSourceDirect(chapterName: String, sourceType: String): List<McqQuestion> =
    dao.getMcqQuestionsByChapterAndSourceDirect(chapterName, sourceType)

  suspend fun getMcqQuestionsBySourceDirect(sourceType: String): List<McqQuestion> =
    dao.getMcqQuestionsBySourceDirect(sourceType)

  suspend fun deleteMcqQuestionsByChapter(chapterName: String): Int =
    dao.deleteMcqQuestionsByChapter(chapterName)

  suspend fun deleteMcqQuestionsByChapterAndSource(chapterName: String, sourceType: String): Int =
    dao.deleteMcqQuestionsByChapterAndSource(chapterName, sourceType)

  suspend fun deleteMcqQuestionsBySource(sourceType: String): Int =
    dao.deleteMcqQuestionsBySource(sourceType)

  // NEET MCQ Test Attempts operations
  suspend fun insertMcqTestAttempt(attempt: McqTestAttempt): Long = dao.insertMcqTestAttempt(attempt)

  suspend fun deleteMcqTestAttemptById(id: Long) = dao.deleteMcqTestAttemptById(id)

  // Plan Event operations
  suspend fun insertPlanEvent(event: PlanEvent): Long {
    val eventId = dao.insertPlanEvent(event)
    val eventTask = HabitTask(
      name = event.taskTitle.ifBlank { event.title },
      startDate = event.startDate,
      endDate = event.endDate,
      eventId = eventId,
      targetTimeMinutes = event.taskTargetMinutes,
      noteText = if (event.notes.isNotBlank()) "${event.title} - ${event.notes}" else event.title
    )
    dao.insertTask(eventTask)
    return eventId
  }

  suspend fun updatePlanEvent(event: PlanEvent) {
    dao.updatePlanEvent(event)
    val existingTask = dao.getTaskByEventId(event.id)
    if (existingTask != null) {
      val updated = existingTask.copy(
        name = event.taskTitle.ifBlank { event.title },
        startDate = event.startDate,
        endDate = event.endDate,
        targetTimeMinutes = event.taskTargetMinutes,
        noteText = if (event.notes.isNotBlank()) "${event.title} - ${event.notes}" else event.title
      )
      dao.updateTask(updated)
    } else {
      val eventTask = HabitTask(
        name = event.taskTitle.ifBlank { event.title },
        startDate = event.startDate,
        endDate = event.endDate,
        eventId = event.id,
        targetTimeMinutes = event.taskTargetMinutes,
        noteText = if (event.notes.isNotBlank()) "${event.title} - ${event.notes}" else event.title
      )
      dao.insertTask(eventTask)
    }
  }

  suspend fun deletePlanEvent(event: PlanEvent) {
    dao.deletePlanEvent(event)
    dao.deleteTaskByEventId(event.id)
  }

  suspend fun deletePlanEventById(id: Long) {
    dao.deletePlanEventById(id)
    dao.deleteTaskByEventId(id)
  }

  // Task Presets operations
  suspend fun insertTaskPreset(
    name: String,
    targetTimeMinutes: Int = 0,
    noteText: String = "",
    noteImageUri: String? = null
  ): Long {
    val preset = TaskPreset(
      name = name.trim(),
      targetTimeMinutes = targetTimeMinutes,
      noteText = noteText.trim(),
      noteImageUri = noteImageUri
    )
    return dao.insertTaskPreset(preset)
  }

  suspend fun insertAllTaskPresets(presets: List<TaskPreset>) = dao.insertAllTaskPresets(presets)

  suspend fun updateTaskPreset(preset: TaskPreset) = dao.updateTaskPreset(preset)

  suspend fun deleteTaskPreset(preset: TaskPreset) = dao.deleteTaskPreset(preset)

  suspend fun deleteTaskPresetById(id: Long) = dao.deleteTaskPresetById(id)

  // Batch insert helpers for import
  suspend fun importData(
    tasks: List<HabitTask>,
    logs: List<HabitTaskLog>,
    ratings: List<DayRating>,
    scores: List<NeetTestScore>,
    plannedTasks: List<PlannedTask>,
    events: List<PlanEvent>,
    chapters: List<NeetChapter>,
    presets: List<TaskPreset> = emptyList(),
    notes: List<NoteEntity> = emptyList(),
    aiChats: List<AiChatEntity> = emptyList(),
    mcqQuestions: List<McqQuestion> = emptyList(),
    mcqAttempts: List<McqTestAttempt> = emptyList()
  ) {
    if (tasks.isNotEmpty()) dao.insertAllTasks(tasks)
    if (logs.isNotEmpty()) dao.insertAllLogs(logs)
    if (ratings.isNotEmpty()) dao.insertAllRatings(ratings)
    if (scores.isNotEmpty()) dao.insertAllNeetScores(scores)
    if (plannedTasks.isNotEmpty()) dao.insertAllPlannedTasks(plannedTasks)
    if (events.isNotEmpty()) dao.insertAllPlanEvents(events)
    if (chapters.isNotEmpty()) dao.insertAllNeetChapters(chapters)
    if (presets.isNotEmpty()) dao.insertAllTaskPresets(presets)
    if (notes.isNotEmpty()) dao.insertAllNotes(notes)
    if (aiChats.isNotEmpty()) dao.insertAllAiChats(aiChats)
    if (mcqQuestions.isNotEmpty()) dao.insertAllMcqQuestions(mcqQuestions)
    if (mcqAttempts.isNotEmpty()) dao.insertAllMcqTestAttempts(mcqAttempts)
  }

  // AI Chat History
  val allAiChats: Flow<List<AiChatEntity>> = dao.getAllAiChats()

  suspend fun insertAiChat(chat: AiChatEntity): Long = dao.insertAiChat(chat)

  suspend fun deleteAiChatById(id: Long) = dao.deleteAiChatById(id)

  suspend fun deleteAiChatsByIds(ids: List<Long>) = dao.deleteAiChatsByIds(ids)

  suspend fun setAiChatPinned(id: Long, isPinned: Boolean) = dao.setAiChatPinned(id, isPinned)

  suspend fun clearAiChatHistory() = dao.clearAiChatHistory()

  suspend fun resetAllData() {
    dao.clearAllTasks()
    dao.clearAllLogs()
    dao.clearAllRatings()
    dao.clearAllScores()
    dao.clearAllPlannedTasks()
    dao.clearAllPlanEvents()
    dao.clearAllNotes()
  }
}
