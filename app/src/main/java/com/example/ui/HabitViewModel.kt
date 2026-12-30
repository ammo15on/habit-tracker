package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.DayRating
import com.example.data.model.DayRatingAutoRules
import com.example.data.model.EffectiveDayRating
import com.example.data.model.HabitTask
import com.example.data.model.HabitTaskLog
import com.example.data.model.McqQuestion
import com.example.data.model.McqTestAttempt
import com.example.data.model.NeetChapter
import com.example.data.model.NeetTestScore
import com.example.data.model.PausedMcqSession
import com.example.data.model.PausedMcqSessionStore
import com.example.data.model.NoteEntity
import com.example.data.model.PlannedTask
import com.example.data.model.RatingType
import com.example.data.model.TaskPreset
import com.example.data.repository.HabitRepository
import com.example.ui.theme.AppThemeColor
import com.example.util.AlarmScheduler
import com.example.util.AppGoal
import com.example.util.BackupArchiveManager
import com.example.util.BackupImportResult
import com.example.util.BackupPayload
import com.example.util.CalendarSyncUtil
import com.example.util.ChapterButtonItem
import com.example.util.ChapterButtonPreferences
import com.example.util.DateUtils
import com.example.util.GoalPreferences
import com.example.util.GoogleTasksSyncManager
import com.example.util.McqDiagramStorage
import com.example.util.NoteFolderPreferences
import com.example.util.NoteMediaUtils
import com.example.util.OnDeviceSubjectClassifier
import com.example.util.ThemePreferences
import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class DayCompletedTaskItem(
  val taskName: String,
  val timeSpentSeconds: Long,
  val isCompleted: Boolean,
  val targetMinutes: Int
)

typealias CompletedDayTaskInfo = DayCompletedTaskItem

@OptIn(FlowPreview::class)
class HabitViewModel(
  private val repository: HabitRepository,
  private val themePreferences: ThemePreferences? = null,
  private val goalPreferences: GoalPreferences? = null,
  private val appContext: Context? = null
) : ViewModel() {

  // Current selected date for tracker screen
  val selectedDate = MutableStateFlow(DateUtils.today())

  // Global Bars & Navigation visibility (scrolling down hides both top header and bottom menu)
  val isBarsVisible = MutableStateFlow(true)
  val isBottomBarVisible: StateFlow<Boolean> = isBarsVisible.asStateFlow()
  val isTopBarVisible: StateFlow<Boolean> = isBarsVisible.asStateFlow()

  fun setBarsVisible(visible: Boolean) {
    if (isBarsVisible.value != visible) {
      isBarsVisible.value = visible
    }
  }

  fun setBottomBarVisible(visible: Boolean) = setBarsVisible(visible)
  fun setTopBarVisible(visible: Boolean) = setBarsVisible(visible)

  private var lastBarToggleMs = 0L

  fun onScrollDelta(delta: Float) {
    val now = android.os.SystemClock.elapsedRealtime()
    if (now - lastBarToggleMs < 180L) return
    if (delta < -18f && isBarsVisible.value) {
      isBarsVisible.value = false
      lastBarToggleMs = now
    } else if (delta > 18f && !isBarsVisible.value) {
      isBarsVisible.value = true
      lastBarToggleMs = now
    }
  }

  // Global Hamburger Menu state (can be triggered by left edge swipe or header button)
  val isHamburgerMenuOpen = MutableStateFlow(false)
  val isHamburgerOpen: StateFlow<Boolean> = isHamburgerMenuOpen.asStateFlow()

  fun openHamburgerMenu() {
    isHamburgerMenuOpen.value = true
  }

  fun closeHamburgerMenu() {
    isHamburgerMenuOpen.value = false
  }

  fun openHamburger() = openHamburgerMenu()
  fun closeHamburger() = closeHamburgerMenu()

  // Full-Screen Notes Overlay request (can open root Notes Hub or directly to a NEET Chapter folder)
  data class NotesLaunchRequest(
    val initialSubject: String? = null,
    val initialChapterId: Long? = null,
    val initialChapterName: String? = null
  )

  private val _notesLaunchRequest = MutableStateFlow<NotesLaunchRequest?>(null)
  val notesLaunchRequest: StateFlow<NotesLaunchRequest?> = _notesLaunchRequest.asStateFlow()

  fun openFullScreenNotes(
    subject: String? = null,
    chapterId: Long? = null,
    chapterName: String? = null
  ) {
    isHamburgerMenuOpen.value = false
    _notesLaunchRequest.value = NotesLaunchRequest(
      initialSubject = subject,
      initialChapterId = chapterId,
      initialChapterName = chapterName
    )
  }

  fun closeFullScreenNotes() {
    _notesLaunchRequest.value = null
  }

  fun setSelectedDate(date: String) {
    selectedDate.value = date
  }

  // Custom Hexadecimal Color States
  private val _fallbackUiHex = MutableStateFlow("#3B82F6")
  val selectedColorHex: StateFlow<String> =
    themePreferences?.customColorHex ?: _fallbackUiHex.asStateFlow()
  val selectedUiHex: StateFlow<String> = selectedColorHex

  private val _fallbackBgHex = MutableStateFlow("#121212")
  val selectedBgHex: StateFlow<String> =
    themePreferences?.customColorHex ?: _fallbackBgHex.asStateFlow()

  private val _fallbackTextHex = MutableStateFlow("#FFFFFF")
  val selectedFontHex: StateFlow<String> =
    themePreferences?.customFontColorHex ?: _fallbackTextHex.asStateFlow()
  val selectedTextHex: StateFlow<String> = selectedFontHex

  fun setCustomColorHex(hex: String) {
    if (themePreferences != null) {
      themePreferences.setCustomColorHex(hex)
    } else {
      _fallbackUiHex.value = hex
    }
    com.example.util.TimerManager.refreshNotification()
  }

  fun setCustomUiHex(hex: String) = setCustomColorHex(hex)

  fun setCustomBgHex(hex: String) {
    _fallbackBgHex.value = hex
  }

  fun setCustomFontColorHex(hex: String) {
    if (themePreferences != null) {
      themePreferences.setCustomFontColorHex(hex)
    } else {
      _fallbackTextHex.value = hex
    }
  }

  fun setCustomTextHex(hex: String) = setCustomFontColorHex(hex)

  fun setBackgroundImage(uri: android.net.Uri?) {
    setBackgroundImageUri(uri?.toString())
  }

  // App Goal state
  val appGoal: StateFlow<AppGoal> =
    goalPreferences?.goal ?: MutableStateFlow(AppGoal()).asStateFlow()
  val goal: StateFlow<AppGoal?> = appGoal

  fun updateGoal(newGoal: AppGoal) {
    goalPreferences?.updateGoal(newGoal)
  }

  fun setGoal(title: String, targetDate: String) {
    goalPreferences?.updateGoal(AppGoal(title = title, examDate = targetDate))
  }

  fun clearGoal() {
    goalPreferences?.updateGoal(AppGoal(title = "", examDate = DateUtils.today()))
  }

  // App Theme Selection State (Slate, Indigo, Blue, Cyan, Purple, Rose, Crimson, Amber, Golden, Obsidian, Graphite, Emerald)
  private val _fallbackThemeColor = MutableStateFlow(AppThemeColor.SLATE)
  val selectedThemeColor: StateFlow<AppThemeColor> = _fallbackThemeColor.asStateFlow()

  private val _fallbackFontColor = MutableStateFlow(com.example.ui.theme.AppFontColor.DEFAULT)
  val selectedFontColor: StateFlow<com.example.ui.theme.AppFontColor> = _fallbackFontColor.asStateFlow()

  private val _fallbackBgImageUri = MutableStateFlow<String?>(null)
  val selectedBackgroundImageUri: StateFlow<String?> =
    themePreferences?.backgroundImageUri ?: _fallbackBgImageUri.asStateFlow()

  private val _fallbackUiOpacity = MutableStateFlow(0.25f)
  val selectedUiOpacity: StateFlow<Float> =
    themePreferences?.uiOpacity ?: _fallbackUiOpacity.asStateFlow()

  private val _fallbackTextSizeScale = MutableStateFlow(1.0f)
  val selectedTextSizeScale: StateFlow<Float> =
    themePreferences?.textSizeScale ?: _fallbackTextSizeScale.asStateFlow()

  private val _fallbackAutoCalendarSync = MutableStateFlow(false)
  val autoCalendarSyncEnabled: StateFlow<Boolean> =
    themePreferences?.autoCalendarSync ?: _fallbackAutoCalendarSync.asStateFlow()

  fun setAutoCalendarSyncEnabled(enabled: Boolean) {
    if (themePreferences != null) {
      themePreferences.setAutoCalendarSync(enabled)
    } else {
      _fallbackAutoCalendarSync.value = enabled
    }
  }

  private val _fallbackAutoGoogleTasksSync = MutableStateFlow(false)
  val autoGoogleTasksSyncEnabled: StateFlow<Boolean> =
    themePreferences?.autoGoogleTasksSync ?: _fallbackAutoGoogleTasksSync.asStateFlow()

  private val _fallbackLastGoogleTasksSyncAt = MutableStateFlow(0L)
  val lastGoogleTasksSyncAt: StateFlow<Long> =
    themePreferences?.lastGoogleTasksSyncAt ?: _fallbackLastGoogleTasksSyncAt.asStateFlow()

  @Volatile
  private var isGoogleAutoSyncRunning = false

  fun setAutoGoogleTasksSyncEnabled(enabled: Boolean) {
    if (themePreferences != null) {
      themePreferences.setAutoGoogleTasksSync(enabled)
    } else {
      _fallbackAutoGoogleTasksSync.value = enabled
    }
    if (enabled) {
      syncGoogleTasksIfAutoEnabled(force = true)
    }
  }

  val isWakeWordEnabled: StateFlow<Boolean> = themePreferences?.isWakeWordEnabled ?: MutableStateFlow(false)
  val isAutoListenEnabled: StateFlow<Boolean> = themePreferences?.isAutoListenEnabled ?: MutableStateFlow(false)
  val requireConfirmationForDeletion: StateFlow<Boolean> = themePreferences?.requireConfirmationForDeletion ?: MutableStateFlow(true)
  val speechLanguage: StateFlow<String> = themePreferences?.speechLanguage ?: MutableStateFlow("en-US")

  fun setWakeWordEnabled(enabled: Boolean) { themePreferences?.setWakeWordEnabled(enabled) }
  fun setAutoListenEnabled(enabled: Boolean) { themePreferences?.setAutoListenEnabled(enabled) }
  fun setRequireConfirmationForDeletion(enabled: Boolean) { themePreferences?.setRequireConfirmationForDeletion(enabled) }
  fun setSpeechLanguage(lang: String) { themePreferences?.setSpeechLanguage(lang) }

  fun setUiOpacity(opacity: Float) {
    if (themePreferences != null) {
      themePreferences.setUiOpacity(opacity)
    } else {
      _fallbackUiOpacity.value = opacity.coerceIn(0.05f, 1.0f)
    }
  }

  fun setTextSizeScale(scale: Float) {
    if (themePreferences != null) {
      themePreferences.setTextSizeScale(scale)
    } else {
      _fallbackTextSizeScale.value = scale.coerceIn(0.80f, 1.35f)
    }
  }

  fun setThemeColor(color: AppThemeColor) {
    _fallbackThemeColor.value = color
  }

  fun setFontColor(color: com.example.ui.theme.AppFontColor) {
    _fallbackFontColor.value = color
  }

  fun setBackgroundImageUri(uri: String?) {
    if (themePreferences != null) {
      themePreferences.setBackgroundImageUri(uri)
    } else {
      _fallbackBgImageUri.value = uri
    }
  }

  // Chapter Buttons Customization Preferences
  val chapterButtonPreferences: ChapterButtonPreferences? = appContext?.let { ChapterButtonPreferences(it) }
  val chapterButtons: StateFlow<List<ChapterButtonItem>> =
    chapterButtonPreferences?.buttons ?: MutableStateFlow(ChapterButtonPreferences.DEFAULT_BUTTONS).asStateFlow()

  fun toggleChapterButtonEnabled(buttonId: String) {
    chapterButtonPreferences?.toggleButtonEnabled(buttonId)
  }

  fun addCustomChapterButton(
    name: String,
    colorHex: Long,
    isCounter: Boolean,
    isToggleWithCounter: Boolean = false
  ) {
    chapterButtonPreferences?.addCustomButton(name, colorHex, isCounter, isToggleWithCounter)
  }

  fun removeChapterButton(buttonId: String) {
    chapterButtonPreferences?.removeButton(buttonId)
  }

  fun resetChapterButtonsToDefaults() {
    chapterButtonPreferences?.resetToDefaults()
  }

  fun toggleChapterCustomFlag(chapter: NeetChapter, buttonId: String) {
    viewModelScope.launch {
      val updated = chapter.toggleCustomFlag(buttonId)
      repository.updateNeetChapter(updated)
    }
  }

  fun updateChapterCustomCounter(chapter: NeetChapter, buttonId: String, delta: Int) {
    viewModelScope.launch {
      val updated = chapter.updateCustomCounter(buttonId, delta)
      repository.updateNeetChapter(updated)
    }
  }

  fun toggleChapterCustomToggleOnly(chapter: NeetChapter, buttonId: String) {
    viewModelScope.launch {
      val updated = chapter.toggleCustomToggleOnly(buttonId)
      repository.updateNeetChapter(updated)
    }
  }

  fun updateChapterCustomCountOnly(chapter: NeetChapter, buttonId: String, delta: Int) {
    viewModelScope.launch {
      val updated = chapter.updateCustomCountOnly(buttonId, delta)
      repository.updateNeetChapter(updated)
    }
  }

  // Active running timer state (Background-enabled via TimerManager)
  val activeTimerState: StateFlow<com.example.util.ActiveTimerState> = com.example.util.TimerManager.activeTimerState
  val runningTaskId: StateFlow<Long?> = com.example.util.TimerManager.runningTaskId
  val isTimerRunning: StateFlow<Boolean> = com.example.util.TimerManager.isTimerRunning

  // Disk snapshot cache for instant first-frame hydration (Timeline, Planner, Subject AI)
  private val snapshotCache: com.example.util.AnalyticsSnapshotCache? =
    appContext?.let { com.example.util.AnalyticsSnapshotCache(it) }
  private val cachedPlannedTasks = snapshotCache?.loadPlannedTasks().orEmpty()
  private val cachedPlanEvents = snapshotCache?.loadPlanEvents().orEmpty()
  private val cachedDays = snapshotCache?.loadDays().orEmpty()
  private val cachedYearDays = snapshotCache?.loadYearDays().orEmpty()
  private val cachedWeeks = snapshotCache?.loadWeeks().orEmpty()
  private val cachedMonths = snapshotCache?.loadMonths().orEmpty()
  private val cachedSubjectBreakdown = snapshotCache?.loadSubjectBreakdown().orEmpty()
  private val cachedTaskAttributions = snapshotCache?.loadTaskAttributions().orEmpty()

  private val _hasPlannerLoaded = MutableStateFlow(snapshotCache?.hasPlannerSnapshot() == true)
  val hasPlannerLoaded: StateFlow<Boolean> = _hasPlannerLoaded.asStateFlow()

  private val _hasTimelineLoaded = MutableStateFlow(snapshotCache?.hasTimelineSnapshot() == true)
  val hasTimelineLoaded: StateFlow<Boolean> = _hasTimelineLoaded.asStateFlow()

  // Persistent task-name -> subject-category manual overrides
  private val _fallbackSubjectOverrides = MutableStateFlow<Map<String, String>>(emptyMap())
  val taskSubjectOverrides: StateFlow<Map<String, String>> =
    themePreferences?.taskSubjectOverrides ?: _fallbackSubjectOverrides.asStateFlow()

  fun setTaskSubjectOverride(taskName: String, categoryName: String?) {
    if (themePreferences != null) {
      themePreferences.setTaskSubjectOverride(taskName, categoryName)
    } else {
      val key = taskName.trim().lowercase(Locale.ROOT)
      if (key.isBlank()) return
      val updated = LinkedHashMap(_fallbackSubjectOverrides.value)
      if (categoryName.isNullOrBlank()) updated.remove(key) else updated[key] = categoryName
      _fallbackSubjectOverrides.value = updated
    }
  }

  private fun resolveSubjectCategory(
    taskName: String,
    noteText: String,
    overrides: Map<String, String>
  ): OnDeviceSubjectClassifier.SubjectCategory {
    val overrideName = overrides[taskName.trim().lowercase(Locale.ROOT)]
    if (!overrideName.isNullOrBlank()) {
      OnDeviceSubjectClassifier.SubjectCategory.entries.find {
        it.displayName.equals(overrideName, ignoreCase = true) || it.name.equals(overrideName, ignoreCase = true)
      }?.let { return it }
    }
    return OnDeviceSubjectClassifier.classify(taskName, noteText)
  }

  // All tasks, ratings, logs, neet scores, planned tasks from DB
  private val allTasksFlow = repository.allTasks
  private val allRatingsFlow = repository.allRatings
  private val allLogsFlow = repository.allLogs

  val allTasks: StateFlow<List<HabitTask>> = repository.allTasks
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
  val allTasksState: StateFlow<List<HabitTask>> = allTasks

  val allLogs: StateFlow<List<HabitTaskLog>> = repository.allLogs
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
  val allLogsState: StateFlow<List<HabitTaskLog>> = allLogs

  val allRatings: StateFlow<List<DayRating>> = repository.allRatings
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val allNeetScores: StateFlow<List<NeetTestScore>> = repository.allNeetScores
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
  val allPlannedTasks: StateFlow<List<PlannedTask>> = repository.allPlannedTasks
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.Eagerly, cachedPlannedTasks)
  val defaultTasks: StateFlow<List<HabitTask>> = repository.defaultTasks
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  val allTaskPresets: StateFlow<List<TaskPreset>> = repository.allTaskPresets
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  val presets: StateFlow<List<TaskPreset>> = allTaskPresets
  val allPlanEvents: StateFlow<List<com.example.data.model.PlanEvent>> = repository.allPlanEvents
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.Eagerly, cachedPlanEvents)
  val allNeetChapters: StateFlow<List<NeetChapter>> = repository.allNeetChapters
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
  val allMcqQuestions: StateFlow<List<McqQuestion>> = repository.allMcqQuestions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  val allMcqTestAttempts: StateFlow<List<McqTestAttempt>> = repository.allMcqTestAttempts
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  private val _pausedMcqSession = MutableStateFlow<PausedMcqSession?>(appContext?.let { PausedMcqSessionStore.load(it) })
  val pausedMcqSession: StateFlow<PausedMcqSession?> = _pausedMcqSession.asStateFlow()
  val allNotes: StateFlow<List<NoteEntity>> = repository.allNotes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  val allAiChats = repository.allAiChats
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val deletedTasks: StateFlow<List<HabitTask>> = repository.deletedTasks
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val noteFolderPreferences: NoteFolderPreferences? = appContext?.let { NoteFolderPreferences(it) }
  val customNoteSubjects: StateFlow<List<String>> =
    noteFolderPreferences?.customSubjects ?: MutableStateFlow(emptyList<String>()).asStateFlow()
  val customNoteSubfolders: StateFlow<Map<String, List<String>>> =
    noteFolderPreferences?.customSubfolders ?: MutableStateFlow(emptyMap<String, List<String>>()).asStateFlow()
  val deletedNoteSubfolders: StateFlow<List<com.example.util.DeletedSubfolderRecord>> =
    noteFolderPreferences?.deletedSubfolders
      ?: MutableStateFlow<List<com.example.util.DeletedSubfolderRecord>>(emptyList()).asStateFlow()

  init {
    // Initialize TimerManager with context and repository to restore any active session robustly
    appContext?.let {
      com.example.util.TimerManager.init(it, repository)
    }

    // Populate default NEET chapters (including Class 11 and Class 12), Tally counters, and Initial Presets off main thread
    viewModelScope.launch(Dispatchers.IO) {
      val existingPresets = repository.allTaskPresets.first()
      if (existingPresets.isEmpty()) {
        val initialPresets = TaskPreset.DEFAULT_PRESETS.map { TaskPreset(name = it) }
        repository.insertAllTaskPresets(initialPresets)
      }
      val existingChapters = repository.allNeetChapters.first()
      if (existingChapters.isEmpty()) {
        repository.insertAllNeetChapters(NeetChapter.DEFAULT_CHAPTERS)
      } else {
        // Automatically insert any missing Class 12 or new default chapters
        val existingNames = existingChapters.map { it.name.trim().lowercase() }.toSet()
        val missingChapters = NeetChapter.DEFAULT_CHAPTERS.filter {
          !existingNames.contains(it.name.trim().lowercase())
        }
        if (missingChapters.isNotEmpty()) {
          repository.insertAllNeetChapters(missingChapters)
        }
      }
      repository.syncLegacyChapterNotesToNotesTable()
      notifyNeetWidgetUpdated()
      notifyTasksWidgetUpdated()
    }

    viewModelScope.launch(Dispatchers.Default) {
      repository.allNeetChapters
        .debounce(600L)
        .collect {
          notifyNeetWidgetUpdated()
        }
    }

    viewModelScope.launch(Dispatchers.Default) {
      combine(repository.allTasks, repository.allLogs) { tasks, logs -> tasks.size to logs.count { it.isCompleted } }
        .distinctUntilChanged()
        .debounce(600L)
        .collect {
          notifyTasksWidgetUpdated()
        }
    }

    // Persist Planner snapshots & mark loaded only when Room emits actual changes
    viewModelScope.launch(Dispatchers.IO) {
      combine(repository.allPlannedTasks, repository.allPlanEvents) { plans, events ->
        plans to events
      }
        .distinctUntilChanged()
        .collect { (plans, events) ->
          _hasPlannerLoaded.value = true
          snapshotCache?.savePlannedTasks(plans)
          snapshotCache?.savePlanEvents(events)
        }
    }

    // Auto-sync Google Tasks to Tracker on launch and periodically while enabled
    viewModelScope.launch(Dispatchers.IO) {
      syncGoogleTasksIfAutoEnabled(force = false)
      while (true) {
        kotlinx.coroutines.delay(10L * 60L * 1000L)
        syncGoogleTasksIfAutoEnabled(force = false)
      }
    }
  }

  private fun notifyNeetWidgetUpdated() {
    appContext?.let { ctx ->
      com.example.widget.NeetProgressAppWidgetProvider.notifyDataChanged(ctx)
    }
  }

  private fun notifyTasksWidgetUpdated() {
    appContext?.let { ctx ->
      com.example.widget.TasksAppWidgetProvider.notifyDataChanged(ctx)
    }
  }

  // Notes Hub & Two-Way NEET Chapter Sync operations
  fun addCustomSubjectFolder(subjectName: String) {
    noteFolderPreferences?.addCustomSubject(subjectName)
  }

  fun renameSubjectFolder(oldSubject: String, newSubject: String) {
    val oldTrimmed = oldSubject.trim()
    val newTrimmed = newSubject.trim()
    if (oldTrimmed.isBlank() || newTrimmed.isBlank() || oldTrimmed.equals(newTrimmed, ignoreCase = true)) return
    viewModelScope.launch {
      noteFolderPreferences?.renameCustomSubject(oldTrimmed, newTrimmed)
      val notes = repository.getAllNotesSync()
      notes.forEach { n ->
        if (!n.isDeleted && n.subject.equals(oldTrimmed, ignoreCase = true)) {
          repository.saveNoteWithChapterSync(n.copy(subject = newTrimmed, chapterId = null))
        }
      }
    }
  }

  fun moveSubjectFolder(sourceSubject: String, targetSubject: String) {
    val src = sourceSubject.trim()
    val dst = targetSubject.trim()
    if (src.isBlank() || dst.isBlank() || src.equals(dst, ignoreCase = true)) return
    viewModelScope.launch {
      val subfolders = customNoteSubfolders.value[src].orEmpty()
      subfolders.forEach { sub ->
        noteFolderPreferences?.moveCustomSubfolder(src, sub, dst)
      }
      noteFolderPreferences?.deleteCustomSubject(src)
      val notes = repository.getAllNotesSync()
      notes.forEach { n ->
        if (!n.isDeleted && n.subject.equals(src, ignoreCase = true)) {
          repository.saveNoteWithChapterSync(n.copy(subject = dst, chapterId = null))
        }
      }
    }
  }

  fun deleteSubjectFolder(subjectName: String) {
    val subj = subjectName.trim()
    if (subj.isBlank()) return
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val customSubs = customNoteSubfolders.value.entries
        .firstOrNull { it.key.equals(subj, ignoreCase = true) }?.value.orEmpty()
      val notes = repository.getAllNotesSync()
      val noteSubNames = notes
        .filter { !it.isDeleted && it.subject.equals(subj, ignoreCase = true) && it.chapterName.isNotBlank() }
        .map { it.chapterName.trim() }
      (customSubs + noteSubNames).distinctBy { it.lowercase() }.forEach { sub ->
        noteFolderPreferences?.softDeleteSubfolder(subj, sub, now)
      }
      noteFolderPreferences?.deleteCustomSubject(subj)
      notes.forEach { n ->
        if (!n.isDeleted && n.subject.equals(subj, ignoreCase = true)) {
          repository.saveNoteWithChapterSync(n.copy(isDeleted = true, deletedAt = now))
        }
      }
    }
  }

  fun addCustomChapterSubfolder(subjectName: String, subfolderName: String) {
    noteFolderPreferences?.addCustomSubfolder(subjectName, subfolderName)
  }

  fun renameChapterSubfolder(subject: String, oldSub: String, newSub: String) {
    if (subject.isBlank() || oldSub.isBlank() || newSub.isBlank() || oldSub.equals(newSub, ignoreCase = true)) return
    viewModelScope.launch {
      noteFolderPreferences?.renameCustomSubfolder(subject, oldSub, newSub)
      val notes = repository.getAllNotesSync()
      notes.forEach { n ->
        if (!n.isDeleted && n.subject.equals(subject, ignoreCase = true) && n.chapterName.equals(oldSub, ignoreCase = true)) {
          repository.saveNoteWithChapterSync(n.copy(chapterName = newSub, chapterId = null))
        }
      }
    }
  }

  fun moveChapterSubfolder(sourceSubject: String, subfolderName: String, targetSubject: String) {
    if (sourceSubject.isBlank() || subfolderName.isBlank() || targetSubject.isBlank()) return
    if (sourceSubject.equals(targetSubject, ignoreCase = true)) return
    viewModelScope.launch {
      noteFolderPreferences?.moveCustomSubfolder(sourceSubject, subfolderName, targetSubject)
      val notes = repository.getAllNotesSync()
      notes.forEach { n ->
        if (!n.isDeleted &&
          n.subject.equals(sourceSubject, ignoreCase = true) &&
          n.chapterName.equals(subfolderName, ignoreCase = true)
        ) {
          repository.saveNoteWithChapterSync(n.copy(subject = targetSubject, chapterId = null))
        }
      }
    }
  }

  fun deleteChapterSubfolder(subject: String, subfolderName: String) {
    if (subject.isBlank() || subfolderName.isBlank()) return
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      noteFolderPreferences?.softDeleteSubfolder(subject, subfolderName, now)
      val notes = repository.getAllNotesSync()
      notes.forEach { n ->
        if (!n.isDeleted &&
          n.subject.equals(subject, ignoreCase = true) &&
          n.chapterName.equals(subfolderName, ignoreCase = true)
        ) {
          repository.saveNoteWithChapterSync(n.copy(isDeleted = true, deletedAt = now))
        }
      }
    }
  }

  fun recoverDeletedSubfolder(record: com.example.util.DeletedSubfolderRecord) {
    viewModelScope.launch {
      if (NeetChapter.SUBJECTS.none { it.equals(record.subject, ignoreCase = true) }) {
        noteFolderPreferences?.addCustomSubject(record.subject)
      }
      noteFolderPreferences?.recoverDeletedSubfolder(record)
      val notes = repository.getAllNotesSync()
      notes.forEach { n ->
        if (n.isDeleted &&
          n.subject.equals(record.subject, ignoreCase = true) &&
          n.chapterName.equals(record.subfolderName, ignoreCase = true)
        ) {
          repository.saveNoteWithChapterSync(n.copy(isDeleted = false, deletedAt = 0L))
        }
      }
    }
  }

  fun permanentlyDeleteSubfolder(record: com.example.util.DeletedSubfolderRecord) {
    viewModelScope.launch {
      noteFolderPreferences?.permanentlyDeleteSubfolder(record)
      val notes = repository.getAllNotesSync()
      notes.forEach { n ->
        if (n.isDeleted &&
          n.subject.equals(record.subject, ignoreCase = true) &&
          n.chapterName.equals(record.subfolderName, ignoreCase = true)
        ) {
          n.getAttachments().forEach { att ->
            com.example.util.NoteMediaUtils.deleteMediaFileIfLocal(att.filePath)
          }
          repository.deleteNoteWithChapterSync(n)
        }
      }
    }
  }

  fun saveNote(note: NoteEntity, onSaved: (Long) -> Unit = {}) {
    viewModelScope.launch {
      if (note.subject.isNotBlank() && NeetChapter.SUBJECTS.none { it.equals(note.subject, ignoreCase = true) }) {
        noteFolderPreferences?.addCustomSubject(note.subject)
      }
      if (note.subject.isNotBlank() && note.chapterName.isNotBlank() && note.chapterId == null) {
        noteFolderPreferences?.addCustomSubfolder(note.subject, note.chapterName)
      }
      val id = repository.saveNoteWithChapterSync(note)
      onSaved(id)
    }
  }

  fun softDeleteNote(note: NoteEntity) {
    viewModelScope.launch {
      val deleted = note.copy(isDeleted = true, deletedAt = System.currentTimeMillis())
      repository.saveNoteWithChapterSync(deleted)
    }
  }

  fun recoverNote(note: NoteEntity) {
    viewModelScope.launch {
      if (note.subject.isNotBlank() && NeetChapter.SUBJECTS.none { it.equals(note.subject, ignoreCase = true) }) {
        noteFolderPreferences?.addCustomSubject(note.subject)
      }
      if (note.subject.isNotBlank() && note.chapterName.isNotBlank()) {
        noteFolderPreferences?.addCustomSubfolder(note.subject, note.chapterName)
      }
      val recovered = note.copy(isDeleted = false, deletedAt = 0L)
      repository.saveNoteWithChapterSync(recovered)
    }
  }

  fun permanentlyDeleteNote(note: NoteEntity) {
    viewModelScope.launch {
      note.getAttachments().forEach { att ->
        com.example.util.NoteMediaUtils.deleteMediaFileIfLocal(att.filePath)
      }
      repository.deleteNoteWithChapterSync(note)
    }
  }

  fun deleteNote(note: NoteEntity) {
    softDeleteNote(note)
  }


  // Combined UI State for currently selected date (Tasks sorted: Incomplete first, Finished at bottom)
  val tasksForSelectedDate: StateFlow<List<TaskItemUiState>> = combine(
    allTasksFlow,
    allLogsFlow,
    repository.allPlanEvents,
    selectedDate,
    activeTimerState
  ) { tasks, logs, planEvents, date, timerState ->
    val dayOfWeekIdx = DateUtils.getDayOfWeekIndex(date)
    val logsForDate = logs.filter { it.date == date }.associateBy { it.taskId }

    // Filter tasks scheduled specifically for this date or recurring on this day.
    // Exclude parent event rows (eventId != null) so only clean event subtasks appear in Tracker.
    val matchedHabitTasks = tasks.filter { it.isScheduledFor(date, dayOfWeekIdx) && it.eventId == null }

    // Map applicable event subtasks as first-class Tracker & 24h-timeline tasks
    val subtaskTasks = mutableListOf<HabitTask>()
    val subtaskCompletions = mutableMapOf<Long, Boolean>()
    val subtaskTimes = mutableMapOf<Long, Long>()
    for (event in planEvents) {
      if (date >= event.startDate && date <= event.endDate) {
        for (subtask in event.getSubtasks()) {
          if (event.isSubtaskApplicableForDate(subtask, date)) {
            val syntheticId = com.example.data.model.PlanEvent.syntheticTaskIdForSubtask(subtask.id)
            val cleanTitle = com.example.data.model.PlanEvent.cleanSubtaskTitle(subtask.title, event.title)
            val resolvedStart = subtask.startMinutes
              ?: com.example.data.model.PlanEvent.parseLegacyStartMinutes(subtask.title)
            val resolvedDuration = subtask.durationMinutes.takeIf { it > 0 }
              ?: event.taskTargetMinutes.takeIf { it > 0 }
              ?: 30
            val resolvedNote = subtask.noteText.takeIf {
              it.isNotBlank() && !com.example.data.model.PlanEvent.isLegacyGeneratedNote(it)
            } ?: com.example.data.model.PlanEvent.buildSubtaskFallbackNote(
              event = event,
              subtask = subtask,
              resolvedStartMinutes = resolvedStart,
              resolvedDurationMinutes = resolvedDuration
            )

            subtaskCompletions[syntheticId] = subtask.isCompleted
            subtaskTimes[syntheticId] = subtask.timeSpentSeconds
            subtaskTasks.add(
              HabitTask(
                id = syntheticId,
                name = cleanTitle,
                targetDate = date,
                targetTimeMinutes = resolvedDuration,
                noteText = resolvedNote,
                isStarred = false,
                isDefault = false,
                eventId = event.id,
                scheduledStartMinutes = resolvedStart
              )
            )
          }
        }
      }
    }

    val combinedTasks = matchedHabitTasks + subtaskTasks

    val list = combinedTasks.map { task ->
      val log = logsForDate[task.id]
      val isRunning = (timerState.isRunning && timerState.taskId == task.id && timerState.date == date)
      val dbSeconds = if (task.id < 0) (subtaskTimes[task.id] ?: 0L) else (log?.timeSpentSeconds ?: 0L)
      val effectiveSeconds = if (timerState.taskId == task.id && timerState.date == date) {
        timerState.elapsedSeconds
      } else {
        dbSeconds
      }
      val isCompleted = if (task.id < 0) (subtaskCompletions[task.id] ?: false) else (log?.isCompleted ?: false)

      TaskItemUiState(
        task = task,
        timeSpentSeconds = effectiveSeconds,
        isCompleted = isCompleted,
        isRunning = isRunning
      )
    }

    // Move finished tasks to the bottom; keep chronological order for scheduled tasks
    list.sortedWith(
      compareBy<TaskItemUiState> { it.isCompleted }
        .thenBy { it.task.scheduledStartMinutes ?: Int.MAX_VALUE }
        .thenBy { it.task.id }
    )
  }.flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = emptyList()
  )

  // Total time spent today (includes running timer session)
  val totalTimeTodaySeconds: StateFlow<Long> = tasksForSelectedDate
    .map { tasks -> tasks.sumOf { it.timeSpentSeconds } }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = 0L
    )

  // Effective Day Rating for selected date: manual rating overrides auto (>4h Best, >1h Average)
  val currentEffectiveDayRating: StateFlow<EffectiveDayRating> = combine(
    allRatingsFlow,
    selectedDate,
    totalTimeTodaySeconds
  ) { ratings, date, totalSecs ->
    val manual = ratings.find { it.date == date }?.ratingType
    DayRatingAutoRules.resolve(manual, totalSecs)
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = EffectiveDayRating(null, isAuto = false)
  )

  // Day Rating for selected date (resolved manual or automatic)
  val currentDayRating: StateFlow<RatingType?> = currentEffectiveDayRating
    .map { it.rating }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = null
    )

  // Detail screen tab selection & Timeline cycle mode
  val selectedDetailTab = MutableStateFlow(DetailTab.TIMELINE)
  val timelineCycleMode = MutableStateFlow(TimelineCycleMode.DAY)

  fun cycleTimelineMode() {
    timelineCycleMode.value = timelineCycleMode.value.next()
  }

  fun setTimelineMode(mode: TimelineCycleMode) {
    timelineCycleMode.value = mode
  }

  // Analytics tab selection (legacy compatibility)
  val selectedAnalyticsTab = MutableStateFlow(AnalyticsTab.DAY)

  // Throttled timer state for multi-day analytics so 1s stopwatch ticks don't recompute 200+ days of history every second
  private val analyticsTimerState = activeTimerState.distinctUntilChanged { old, new ->
    old.taskId == new.taskId &&
      old.isRunning == new.isRunning &&
      old.date == new.date &&
      (old.elapsedSeconds / 10L) == (new.elapsedSeconds / 10L)
  }

  // Effective logs flow including live running session for today
  private val effectiveLogsFlow = combine(
    allLogsFlow,
    analyticsTimerState,
    selectedDate
  ) { logs, timerState, curDate ->
    val mutable = logs.map { log ->
      val effective = if (timerState.taskId == log.taskId && timerState.date == log.date) {
        timerState.elapsedSeconds
      } else {
        log.timeSpentSeconds
      }
      if (effective != log.timeSpentSeconds) log.copy(timeSpentSeconds = effective) else log
    }.toMutableList()

    if (timerState.isRunning && timerState.taskId != null) {
      val runningId = timerState.taskId
      val timerDate = timerState.date.ifBlank { curDate }
      val exists = mutable.any { it.taskId == runningId && it.date == timerDate }
      if (!exists) {
        mutable.add(
          HabitTaskLog(
            taskId = runningId,
            date = timerDate,
            timeSpentSeconds = timerState.currentTotalSeconds,
            isCompleted = false
          )
        )
      }
    }
    mutable
  }.flowOn(Dispatchers.Default)

  // Analytics: Days Summary (recent 30 days)
  val daysAnalytics: StateFlow<List<DaySummary>> = combine(
    allRatingsFlow,
    effectiveLogsFlow,
    allTasksFlow
  ) { ratings, logs, tasks ->
    val ratingsMap = ratings.associateBy { it.date }
    val logsMap = logs.groupBy { it.date }
    val today = DateUtils.today()

    val list = mutableListOf<DaySummary>()
    var cur = today
    for (i in 0..29) {
      val manualRating = ratingsMap[cur]?.ratingType
      val dayLogs = logsMap[cur] ?: emptyList()
      val dayOfWeekIdx = DateUtils.getDayOfWeekIndex(cur)
      val scheduledTasks = tasks.filter { it.isScheduledFor(cur, dayOfWeekIdx) }
      val totalTime = dayLogs.sumOf { it.timeSpentSeconds }
      val completedCount = dayLogs.count { it.isCompleted }
      val resolvedRating = DayRatingAutoRules.resolve(manualRating, totalTime).rating

      list.add(
        DaySummary(
          date = cur,
          dayOfWeekAbbr = DateUtils.formatDayOfWeekAbbr(cur),
          dayOfWeekIndex = dayOfWeekIdx,
          rating = resolvedRating,
          totalTimeSeconds = totalTime,
          completedTasksCount = completedCount,
          totalTasksCount = scheduledTasks.size
        )
      )
      cur = DateUtils.getPreviousDay(cur)
    }
    list
  }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = cachedDays
  )

  // Analytics: Full Current Year Days Summary (all 365/366 days for current year)
  val yearDaysAnalytics: StateFlow<List<DaySummary>> = combine(
    allRatingsFlow,
    effectiveLogsFlow,
    allTasksFlow
  ) { ratings, logs, tasks ->
    val ratingsMap = ratings.associateBy { it.date }
    val logsMap = logs.groupBy { it.date }
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    val yearDays = DateUtils.getDaysInCurrentYear(currentYear)

    yearDays.map { dayDate ->
      val manualRating = ratingsMap[dayDate]?.ratingType
      val dayLogs = logsMap[dayDate] ?: emptyList()
      val dayOfWeekIdx = DateUtils.getDayOfWeekIndex(dayDate)
      val scheduledTasks = tasks.filter { it.isScheduledFor(dayDate, dayOfWeekIdx) }
      val totalTime = dayLogs.sumOf { it.timeSpentSeconds }
      val completedCount = dayLogs.count { it.isCompleted }
      val resolvedRating = DayRatingAutoRules.resolve(manualRating, totalTime).rating

      DaySummary(
        date = dayDate,
        dayOfWeekAbbr = DateUtils.formatDayOfWeekAbbr(dayDate),
        dayOfWeekIndex = dayOfWeekIdx,
        rating = resolvedRating,
        totalTimeSeconds = totalTime,
        completedTasksCount = completedCount,
        totalTasksCount = scheduledTasks.size
      )
    }
  }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = cachedYearDays
  )

  // Analytics: Weeks Summary (current week + previous 5 weeks)
  val weeksAnalytics: StateFlow<List<WeekSummary>> = combine(
    allRatingsFlow,
    effectiveLogsFlow,
    allTasksFlow
  ) { ratings, logs, tasks ->
    val ratingsMap = ratings.associateBy { it.date }
    val logsMap = logs.groupBy { it.date }
    val today = DateUtils.today()

    val weeksList = mutableListOf<WeekSummary>()
    var anchorDate = today

    for (w in 0..5) {
      val daysInWeek = DateUtils.getDaysInWeekForDate(anchorDate)
      val daySummaries = daysInWeek.map { dayDate ->
        val manualRating = ratingsMap[dayDate]?.ratingType
        val dayLogs = logsMap[dayDate] ?: emptyList()
        val dayOfWeekIdx = DateUtils.getDayOfWeekIndex(dayDate)
        val scheduledTasks = tasks.filter { it.isScheduledFor(dayDate, dayOfWeekIdx) }
        val totalSecs = dayLogs.sumOf { it.timeSpentSeconds }

        DaySummary(
          date = dayDate,
          dayOfWeekAbbr = DateUtils.formatDayOfWeekAbbr(dayDate),
          dayOfWeekIndex = dayOfWeekIdx,
          rating = DayRatingAutoRules.resolve(manualRating, totalSecs).rating,
          totalTimeSeconds = totalSecs,
          completedTasksCount = dayLogs.count { it.isCompleted },
          totalTasksCount = scheduledTasks.size
        )
      }

      val bestCount = daySummaries.count { it.rating == RatingType.BEST }
      val averageCount = daySummaries.count { it.rating == RatingType.AVERAGE }
      val worstCount = daySummaries.count { it.rating == RatingType.WORST }
      val totalTime = daySummaries.sumOf { it.totalTimeSeconds }
      val completed = daySummaries.sumOf { it.completedTasksCount }
      val totalTasks = daySummaries.sumOf { it.totalTasksCount }

      val startFormatted = DateUtils.formatShortDate(daysInWeek.first())
      val endFormatted = DateUtils.formatShortDate(daysInWeek.last())
      val label = if (w == 0) "This Week ($startFormatted - $endFormatted)" else "$startFormatted - $endFormatted"

      weeksList.add(
        WeekSummary(
          weekLabel = label,
          startDate = daysInWeek.first(),
          endDate = daysInWeek.last(),
          days = daySummaries,
          bestCount = bestCount,
          averageCount = averageCount,
          worstCount = worstCount,
          totalTimeSeconds = totalTime,
          completedTasksCount = completed,
          totalTasksCount = totalTasks
        )
      )

      anchorDate = DateUtils.getDaysInWeekForDate(anchorDate).first().let {
        DateUtils.getPreviousDay(it)
      }
    }
    weeksList
  }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = cachedWeeks
  )

  // Analytics: Month Summary
  val monthsAnalytics: StateFlow<List<MonthSummary>> = combine(
    allRatingsFlow,
    effectiveLogsFlow,
    allTasksFlow
  ) { ratings, logs, tasks ->
    val ratingsMap = ratings.associateBy { it.date }
    val logsMap = logs.groupBy { it.date }

    val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    val monthTitleSdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    val cal = Calendar.getInstance()

    val monthSummaries = mutableListOf<MonthSummary>()
    for (m in 0..3) {
      val ym = sdf.format(cal.time)
      val monthLabel = monthTitleSdf.format(cal.time)
      val daysInMonth = DateUtils.getDaysInCurrentMonth(ym)

      val daySummaries = daysInMonth.map { dayDate ->
        val manualRating = ratingsMap[dayDate]?.ratingType
        val dayLogs = logsMap[dayDate] ?: emptyList()
        val dayOfWeekIdx = DateUtils.getDayOfWeekIndex(dayDate)
        val scheduledTasks = tasks.filter { it.isScheduledFor(dayDate, dayOfWeekIdx) }
        val totalSecs = dayLogs.sumOf { it.timeSpentSeconds }

        DaySummary(
          date = dayDate,
          dayOfWeekAbbr = DateUtils.formatDayOfWeekAbbr(dayDate),
          dayOfWeekIndex = dayOfWeekIdx,
          rating = DayRatingAutoRules.resolve(manualRating, totalSecs).rating,
          totalTimeSeconds = totalSecs,
          completedTasksCount = dayLogs.count { it.isCompleted },
          totalTasksCount = scheduledTasks.size
        )
      }

      val bestCount = daySummaries.count { it.rating == RatingType.BEST }
      val averageCount = daySummaries.count { it.rating == RatingType.AVERAGE }
      val worstCount = daySummaries.count { it.rating == RatingType.WORST }
      val totalTime = daySummaries.sumOf { it.totalTimeSeconds }
      val completed = daySummaries.sumOf { it.completedTasksCount }
      val totalTasks = daySummaries.sumOf { it.totalTasksCount }

      monthSummaries.add(
        MonthSummary(
          monthLabel = monthLabel,
          yearMonth = ym,
          days = daySummaries,
          bestCount = bestCount,
          averageCount = averageCount,
          worstCount = worstCount,
          totalTimeSeconds = totalTime,
          completedTasksCount = completed,
          totalTasksCount = totalTasks
        )
      )

      cal.add(Calendar.MONTH, -1)
    }
    monthSummaries
  }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = cachedMonths
  )

  // Tally counter for repeated tasks in Analytics
  val taskTallyAnalytics: StateFlow<List<TaskTallyItem>> = combine(
    allTasksFlow,
    effectiveLogsFlow
  ) { tasks, logs ->
    val logsByTask = logs.groupBy { it.taskId }
    tasks.map { task ->
      val taskLogs = logsByTask[task.id] ?: emptyList()
      val completions = taskLogs.count { it.isCompleted }
      val totalTime = taskLogs.sumOf { it.timeSpentSeconds }
      TaskTallyItem(
        taskId = task.id,
        taskName = task.name,
        completionCount = completions,
        totalTimeSeconds = totalTime,
        totalTargetMinutes = task.targetTimeMinutes
      )
    }.sortedByDescending { it.completionCount }
  }.flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList()
  )

  // Past Tasks grouped by date (all dates prior to today)
  val pastTasksGroups: StateFlow<List<PastDayTasksGroup>> = combine(
    allTasksFlow,
    effectiveLogsFlow,
    allPlannedTasks
  ) { tasks, logs, plannedTasks ->
    val today = DateUtils.today()
    val logsByDate = logs.groupBy { it.date }
    val plannedByDate = plannedTasks.groupBy { it.date }
    val tasksMap = tasks.associateBy { it.id }

    // Collect all unique past dates where logs, planned tasks, or scheduled tasks exist
    val pastDates = mutableSetOf<String>()
    logsByDate.keys.filter { it < today }.forEach { pastDates.add(it) }
    plannedByDate.keys.filter { it < today }.forEach { pastDates.add(it) }

    // Also look at past 60 days to catch any scheduled tasks
    var checkDate = DateUtils.getPreviousDay(today)
    for (i in 0..59) {
      val dayIdx = DateUtils.getDayOfWeekIndex(checkDate)
      if (tasks.any { it.isScheduledFor(checkDate, dayIdx) }) {
        pastDates.add(checkDate)
      }
      checkDate = DateUtils.getPreviousDay(checkDate)
    }

    pastDates.sortedDescending().mapNotNull { date ->
      val dayLogs = logsByDate[date]?.associateBy { it.taskId } ?: emptyMap()
      val dayOfWeekIdx = DateUtils.getDayOfWeekIndex(date)

      // Scheduled tasks for this date
      val scheduledTasks = tasks.filter { it.isScheduledFor(date, dayOfWeekIdx) }
      val scheduledTaskIds = scheduledTasks.map { it.id }.toSet()

      // Logged tasks that might not be in scheduled list
      val loggedExtraTasks = (logsByDate[date] ?: emptyList())
        .filter { !scheduledTaskIds.contains(it.taskId) }
        .mapNotNull { log -> tasksMap[log.taskId] }

      val allDayTasks = (scheduledTasks + loggedExtraTasks).distinctBy { it.id }

      val items = allDayTasks.map { task ->
        val log = dayLogs[task.id]
        PastTaskUiItem(
          taskId = task.id,
          taskName = task.name,
          date = date,
          timeSpentSeconds = log?.timeSpentSeconds ?: 0L,
          isCompleted = log?.isCompleted ?: false,
          targetMinutes = task.targetTimeMinutes,
          noteText = task.noteText
        )
      }

      if (items.isNotEmpty()) {
        PastDayTasksGroup(
          date = date,
          formattedDate = DateUtils.formatFullDate(date),
          totalTasksCount = items.size,
          completedTasksCount = items.count { it.isCompleted },
          totalTimeSeconds = items.sumOf { it.timeSpentSeconds },
          tasks = items
        )
      } else {
        null
      }
    }
  }.flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList()
  )

  // Subject Time Breakdown (Physics, Chemistry, Botany, Zoology, General Habits)
  // Excludes phone calendar imported events so analytics reflect only user-created study tasks.
  val subjectTimeBreakdown: StateFlow<List<SubjectTimeBreakdown>> = combine(
    allTasksFlow,
    effectiveLogsFlow,
    taskSubjectOverrides
  ) { tasks, logs, overrides ->
    val userTasks = tasks.filter { !it.isFromCalendar && !it.isFromGoogleTasks }
    val logsByTask = logs.groupBy { it.taskId }
    var physicsSecs = 0L
    var chemistrySecs = 0L
    var botanySecs = 0L
    var zoologySecs = 0L
    var habitsSecs = 0L

    for (task in userTasks) {
      val taskLogs = logsByTask[task.id] ?: emptyList()
      val totalSecs = taskLogs.sumOf { it.timeSpentSeconds }
      val category = resolveSubjectCategory(task.name, task.noteText, overrides)

      when (category) {
        OnDeviceSubjectClassifier.SubjectCategory.PHYSICS -> physicsSecs += totalSecs
        OnDeviceSubjectClassifier.SubjectCategory.CHEMISTRY -> chemistrySecs += totalSecs
        OnDeviceSubjectClassifier.SubjectCategory.BOTANY -> botanySecs += totalSecs
        OnDeviceSubjectClassifier.SubjectCategory.ZOOLOGY -> zoologySecs += totalSecs
        OnDeviceSubjectClassifier.SubjectCategory.HABITS_TASKS -> habitsSecs += totalSecs
      }
    }

    val grandTotal = physicsSecs + chemistrySecs + botanySecs + zoologySecs + habitsSecs
    val denom = if (grandTotal > 0L) grandTotal.toFloat() else 1f

    listOf(
      SubjectTimeBreakdown("Physics", physicsSecs, DateUtils.formatTime(physicsSecs), if (grandTotal > 0) (physicsSecs / denom) * 100f else 0f),
      SubjectTimeBreakdown("Chemistry", chemistrySecs, DateUtils.formatTime(chemistrySecs), if (grandTotal > 0) (chemistrySecs / denom) * 100f else 0f),
      SubjectTimeBreakdown("Botany", botanySecs, DateUtils.formatTime(botanySecs), if (grandTotal > 0) (botanySecs / denom) * 100f else 0f),
      SubjectTimeBreakdown("Zoology", zoologySecs, DateUtils.formatTime(zoologySecs), if (grandTotal > 0) (zoologySecs / denom) * 100f else 0f),
      SubjectTimeBreakdown("Habits & Tasks", habitsSecs, DateUtils.formatTime(habitsSecs), if (grandTotal > 0) (habitsSecs / denom) * 100f else 0f)
    )
  }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = cachedSubjectBreakdown
  )

  // AI-decided Task Subject Attributions: user-created tasks only, sorted with most recent tasks on top
  val taskSubjectAttributions: StateFlow<List<TaskSubjectAttribution>> = combine(
    allTasksFlow,
    effectiveLogsFlow,
    taskSubjectOverrides
  ) { tasks, logs, overrides ->
    val logsByTask = logs.groupBy { it.taskId }
    tasks
      .filter { !it.isFromCalendar && !it.isFromGoogleTasks }
      .map { task ->
        val taskLogs = logsByTask[task.id] ?: emptyList()
        val totalSecs = taskLogs.sumOf { it.timeSpentSeconds }
        val latestDate = taskLogs.maxOfOrNull { it.date }
          ?: task.targetDate?.takeIf { it.isNotBlank() }
          ?: task.targetDates?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.maxOrNull()
          ?: task.startDate?.takeIf { it.isNotBlank() }
          ?: DateUtils.today()
        val category = resolveSubjectCategory(task.name, task.noteText, overrides)
        Triple(
          latestDate,
          task.id,
          TaskSubjectAttribution(
            taskId = task.id,
            taskName = task.name,
            subject = category.displayName,
            timeSpentSeconds = totalSecs,
            formattedTime = DateUtils.formatTime(totalSecs),
            colorHex = category.colorHex,
            taskDate = latestDate
          )
        )
      }
      .sortedWith(
        compareByDescending<Triple<String, Long, TaskSubjectAttribution>> { it.first }
          .thenByDescending { it.second }
      )
      .map { it.third }
  }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = cachedTaskAttributions
  )

  val userTasksCount: StateFlow<Int> = allTasksFlow
    .map { list -> list.count { !it.isFromCalendar && !it.isFromGoogleTasks && !it.isDeleted } }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  val importedCalendarTasksCount: StateFlow<Int> = allTasksFlow
    .map { list -> list.count { it.isFromCalendar && !it.isDeleted } }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  val importedGoogleTasksCount: StateFlow<Int> = allTasksFlow
    .map { list -> list.count { it.isFromGoogleTasks && !it.isDeleted } }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  init {
    // Clear any stale reminder notifications from completed or past-date tasks on startup
    appContext?.let { ctx ->
      viewModelScope.launch(Dispatchers.IO) {
        try {
          val today = DateUtils.today()
          val allTasks = repository.allTasks.first()
          val todayLogs = repository.getLogsForDate(today).first().associateBy { it.taskId }
          val staleIds = allTasks.filter { t ->
            t.isDeleted || t.isArchived ||
              (t.targetDate != null && t.targetDate < today) ||
              (todayLogs[t.id]?.isCompleted == true)
          }.map { it.id }
          AlarmScheduler.clearNotificationsForTaskIds(ctx, staleIds)
        } catch (_: Exception) {}
      }
    }

    // Persist Timeline snapshots off main thread strictly after all analytics StateFlows are initialized
    viewModelScope.launch(Dispatchers.IO) {
      daysAnalytics
        .debounce(350L)
        .collect { days ->
          if (days.isNotEmpty()) {
            _hasTimelineLoaded.value = true
            snapshotCache?.saveDays(days)
          }
        }
    }
    viewModelScope.launch(Dispatchers.IO) {
      yearDaysAnalytics
        .debounce(450L)
        .collect { yearDays ->
          if (yearDays.isNotEmpty()) {
            _hasTimelineLoaded.value = true
            snapshotCache?.saveYearDays(yearDays)
          }
        }
    }
    viewModelScope.launch(Dispatchers.IO) {
      weeksAnalytics
        .debounce(350L)
        .collect { weeks ->
          if (weeks.isNotEmpty()) snapshotCache?.saveWeeks(weeks)
        }
    }
    viewModelScope.launch(Dispatchers.IO) {
      monthsAnalytics
        .debounce(350L)
        .collect { months ->
          if (months.isNotEmpty()) snapshotCache?.saveMonths(months)
        }
    }
    viewModelScope.launch(Dispatchers.IO) {
      subjectTimeBreakdown
        .debounce(350L)
        .collect { items ->
          snapshotCache?.saveSubjectBreakdown(items)
        }
    }
    viewModelScope.launch(Dispatchers.IO) {
      taskSubjectAttributions
        .debounce(350L)
        .collect { items ->
          snapshotCache?.saveTaskAttributions(items)
        }
    }
  }

  // Selected NEET historical weightage window (5 / 10 / 15 years)
  private val _selectedWeightageWindow = MutableStateFlow(com.example.util.WeightageWindow.FIVE_YEAR)
  val selectedWeightageWindow: StateFlow<com.example.util.WeightageWindow> = _selectedWeightageWindow.asStateFlow()

  fun setWeightageWindow(window: com.example.util.WeightageWindow) {
    _selectedWeightageWindow.value = window
  }

  // Enhanced On-Device AI Preset Analysis Engine (100% offline, no cloud calls or chat history UI)
  val aiPresetQuestions: StateFlow<List<com.example.util.AiPresetQuestion>> = combine(
    allNeetChapters,
    allNeetScores,
    subjectTimeBreakdown,
    yearDaysAnalytics,
    _selectedWeightageWindow
  ) { chapters, scores, subjectTimes, days, weightageWindow ->
    com.example.util.OnDeviceAiEngine.buildPresetQuestions(
      chapters = chapters,
      testScores = scores,
      subjectTimes = subjectTimes,
      days = days,
      weightageWindow = weightageWindow
    )
  }.flowOn(Dispatchers.Default).stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = com.example.util.OnDeviceAiEngine.buildPresetQuestions(
      chapters = emptyList(),
      testScores = emptyList(),
      subjectTimes = cachedSubjectBreakdown,
      days = cachedYearDays,
      weightageWindow = com.example.util.WeightageWindow.FIVE_YEAR
    )
  )

  fun runOnDeviceAiPreset(
    questionId: String,
    onResult: (com.example.util.AiAnalysisReport) -> Unit
  ) {
    val activeWindow = _selectedWeightageWindow.value
    viewModelScope.launch(Dispatchers.Default) {
      val report = com.example.util.OnDeviceAiEngine.generateAnalysisReport(
        questionId = questionId,
        chapters = allNeetChapters.value,
        testScores = allNeetScores.value,
        subjectTimes = subjectTimeBreakdown.value,
        days = yearDaysAnalytics.value,
        taskAttributions = taskSubjectAttributions.value,
        weightageWindow = activeWindow
      )
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        onResult(report)
      }
    }
  }

  // Navigation across days
  fun selectDate(date: String) {
    flushActiveTimer()
    selectedDate.value = date
  }

  fun goToPreviousDay() {
    flushActiveTimer()
    selectedDate.value = DateUtils.getPreviousDay(selectedDate.value)
  }

  fun goToNextDay() {
    flushActiveTimer()
    selectedDate.value = DateUtils.getNextDay(selectedDate.value)
  }

  fun goToToday() {
    flushActiveTimer()
    selectedDate.value = DateUtils.today()
  }

  // Day Rating Action
  fun setDayRating(ratingType: RatingType) {
    viewModelScope.launch {
      repository.setDayRating(selectedDate.value, ratingType)
    }
  }

  // Task Actions
  fun addTask(
    name: String,
    targetDates: Set<String> = emptySet(),
    repeatDaysMask: Int = 0,
    targetTimeMinutes: Int = 0,
    isDefault: Boolean = false,
    isStarred: Boolean = false,
    noteText: String = "",
    noteImageUri: String? = null,
    reminderTime: String? = null
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val curDate = selectedDate.value

      if (targetDates.isNotEmpty()) {
        // Multi-day selection option
        targetDates.forEach { date ->
          val newId = repository.insertTask(
            name = name.trim(),
            targetDate = date,
            repeatDaysMask = 0,
            targetTimeMinutes = targetTimeMinutes,
            isDefault = false,
            isStarred = isStarred,
            noteText = noteText.trim(),
            noteImageUri = noteImageUri,
            reminderTime = reminderTime
          )
          if (!reminderTime.isNullOrBlank() && appContext != null) {
            val taskForAlarm = HabitTask(
              id = newId,
              name = name.trim(),
              targetDate = date,
              reminderTime = reminderTime
            )
            AlarmScheduler.scheduleAlarm(appContext, taskForAlarm)
          }
          val allPlans = repository.allPlannedTasks.first()
          val existsInPlan = allPlans.any {
            it.title.equals(name.trim(), ignoreCase = true) && it.date == date
          }
          if (!existsInPlan) {
            repository.insertPlannedTask(
              PlannedTask(
                title = name.trim(),
                date = date,
                targetTimeMinutes = targetTimeMinutes,
                notes = noteText.trim(),
                isStarred = isStarred,
                isCompleted = false
              )
            )
          }
        }
      } else {
        // If no repeat days mask is specified and not marked as recurring default,
        // the task is specific to this selected date!
        val specificDate = if (!isDefault && repeatDaysMask == 0) curDate else null

        val newId = repository.insertTask(
          name = name.trim(),
          targetDate = specificDate,
          repeatDaysMask = repeatDaysMask,
          targetTimeMinutes = targetTimeMinutes,
          isDefault = isDefault,
          isStarred = isStarred,
          noteText = noteText.trim(),
          noteImageUri = noteImageUri,
          reminderTime = reminderTime
        )

        if (!reminderTime.isNullOrBlank() && appContext != null) {
          val taskForAlarm = HabitTask(
            id = newId,
            name = name.trim(),
            targetDate = specificDate,
            repeatDaysMask = repeatDaysMask,
            reminderTime = reminderTime
          )
          AlarmScheduler.scheduleAlarm(appContext, taskForAlarm)
        }

        // Sync: task added in tracker should also appear in plan for that date!
        val allPlans = repository.allPlannedTasks.first()
        val existsInPlan = allPlans.any {
          it.title.equals(name.trim(), ignoreCase = true) && it.date == curDate
        }
        if (!existsInPlan) {
          repository.insertPlannedTask(
            PlannedTask(
              title = name.trim(),
              date = curDate,
              targetTimeMinutes = targetTimeMinutes,
              notes = noteText.trim(),
              isStarred = isStarred,
              isCompleted = false
            )
          )
        }
      }
    }
  }

  fun updateTask(task: HabitTask) {
    if (task.id < 0) {
      viewModelScope.launch(Dispatchers.IO) {
        repository.updateEventSubtaskDetails(
          syntheticTaskId = task.id,
          newTitle = task.name,
          newDurationMinutes = task.targetTimeMinutes,
          newNoteText = task.noteText,
          newStartMinutes = task.scheduledStartMinutes
        )
      }
      return
    }
    viewModelScope.launch {
      repository.updateTask(task)
      if (appContext != null) {
        if (!task.reminderTime.isNullOrBlank()) {
          AlarmScheduler.scheduleAlarm(appContext, task)
        } else {
          AlarmScheduler.cancelAlarm(appContext, task.id)
        }
      }
      if (task.targetDate != null) {
        val plans = repository.allPlannedTasks.first()
        val matchedPlan = plans.find { it.date == task.targetDate && (it.title.equals(task.name, ignoreCase = true) || it.id == task.id) }
        if (matchedPlan != null) {
          repository.updatePlannedTask(matchedPlan.copy(title = task.name, targetTimeMinutes = task.targetTimeMinutes, isStarred = task.isStarred, notes = task.noteText))
        } else {
          repository.insertPlannedTask(
            PlannedTask(
              title = task.name,
              date = task.targetDate,
              targetTimeMinutes = task.targetTimeMinutes,
              notes = task.noteText,
              isStarred = task.isStarred,
              isCompleted = false
            )
          )
        }
      }
    }
  }

  fun updatePlannedTask(task: PlannedTask) {
    viewModelScope.launch {
      repository.updatePlannedTask(task)
      val allTasks = allTasksFlow.first()
      val matched = allTasks.find {
        it.name.equals(task.title.trim(), ignoreCase = true) || it.targetDate == task.date
      }
      if (matched != null) {
        repository.updateTask(matched.copy(name = task.title.trim(), targetDate = task.date, targetTimeMinutes = task.targetTimeMinutes, isStarred = task.isStarred, noteText = task.notes))
      }
    }
  }

  fun updateTaskTargetTimer(task: HabitTask, newTargetMinutes: Int) {
    viewModelScope.launch {
      repository.updateTask(task.copy(targetTimeMinutes = newTargetMinutes))
    }
  }

  fun deleteTask(taskId: Long) {
    if (com.example.util.TimerManager.isTimerRunning(taskId)) {
      com.example.util.TimerManager.stopTimer()
    }
    if (taskId < 0) {
      viewModelScope.launch(Dispatchers.IO) {
        repository.deleteEventSubtask(taskId)
      }
      return
    }
    viewModelScope.launch {
      val task = repository.allTasks.first().find { it.id == taskId }
        ?: allTasksState.value.find { it.id == taskId }
      repository.softDeleteTaskById(taskId)
      if (appContext != null) {
        AlarmScheduler.cancelAlarm(appContext, taskId)
      }

      // Sync deletion to Planner directly from authoritative DB records (covers voice & UI deletes)
      if (task != null) {
        val plans = repository.allPlannedTasks.first()
        val matchedPlans = if (task.targetDate != null) {
          plans.filter {
            it.title.equals(task.name.trim(), ignoreCase = true) && it.date == task.targetDate
          }
        } else {
          val curDate = selectedDate.value
          plans.filter {
            it.title.equals(task.name.trim(), ignoreCase = true) && it.date == curDate
          }
        }
        matchedPlans.forEach { matchedPlan ->
          repository.deletePlannedTaskById(matchedPlan.id)
        }
      }
    }
  }

  fun recoverTask(task: HabitTask) {
    viewModelScope.launch {
      repository.recoverTaskById(task.id)
      if (appContext != null && !task.reminderTime.isNullOrBlank()) {
        AlarmScheduler.scheduleAlarm(appContext, task.copy(isDeleted = false, deletedAt = 0L))
      }
    }
  }

  fun permanentlyDeleteTask(task: HabitTask) {
    viewModelScope.launch {
      repository.deleteTaskById(task.id)
      if (appContext != null) {
        AlarmScheduler.cancelAlarm(appContext, task.id)
      }
    }
  }

  fun toggleTaskComplete(taskId: Long) {
    val curDate = selectedDate.value
    if (taskId < 0) {
      if (com.example.util.TimerManager.isTimerRunning(taskId, curDate)) {
        com.example.util.TimerManager.stopTimer()
      }
      viewModelScope.launch {
        val events = allPlanEvents.value
        for (ev in events) {
          for (st in ev.getSubtasks()) {
            val synId = com.example.data.model.PlanEvent.syntheticTaskIdForSubtask(st.id)
            if (synId == taskId) {
              toggleEventSubtaskComplete(ev, st.id)
              return@launch
            }
          }
        }
      }
      return
    }
    // If the task being completed currently has a running timer, stop and save it
    if (com.example.util.TimerManager.isTimerRunning(taskId, curDate)) {
      com.example.util.TimerManager.stopTimer()
    }
    viewModelScope.launch {
      repository.toggleTaskComplete(taskId, curDate)

      // Check resulting completion state: cancel active notification/alarm immediately when completed
      val logs = repository.getLogsForDate(curDate).first()
      val isDone = logs.find { it.taskId == taskId }?.isCompleted ?: true
      val task = repository.allTasks.first().find { it.id == taskId }
      if (appContext != null && isDone) {
        if (task?.targetDate != null && task.targetDate == curDate) {
          AlarmScheduler.cancelTaskReminder(appContext, taskId)
        } else {
          AlarmScheduler.cancelNotificationOnly(appContext, taskId)
        }
      }

      // Sync completion with PlannedTask if one exists for curDate
      if (task != null) {
        val plans = repository.allPlannedTasks.first()
        val matchedPlan = plans.find {
          it.title.equals(task.name, ignoreCase = true) && it.date == curDate
        }
        if (matchedPlan != null) {
          repository.updatePlannedTask(matchedPlan.copy(isCompleted = isDone))
        }
      }
    }
  }

  fun toggleTaskCompleteForDate(taskId: Long, date: String) {
    if (com.example.util.TimerManager.isTimerRunning(taskId, date)) {
      com.example.util.TimerManager.stopTimer()
    }
    viewModelScope.launch {
      repository.toggleTaskComplete(taskId, date)
      if (appContext != null && taskId > 0L) {
        val isDone = repository.getLogsForDate(date).first().find { it.taskId == taskId }?.isCompleted ?: true
        if (isDone) {
          val task = repository.allTasks.first().find { it.id == taskId }
          if (task?.targetDate != null && task.targetDate == date) {
            AlarmScheduler.cancelTaskReminder(appContext, taskId)
          } else {
            AlarmScheduler.cancelNotificationOnly(appContext, taskId)
          }
        }
      }
    }
  }

  // Timer controls with Background Tracking
  fun toggleTimer(taskId: Long) {
    val curDate = selectedDate.value
    val current = com.example.util.TimerManager.activeTimerState.value
    if (current.taskId == taskId && current.date == curDate) {
      if (current.isRunning) {
        com.example.util.TimerManager.pauseTimer()
      } else {
        com.example.util.TimerManager.resumeTimer()
      }
    } else {
      val taskItem = tasksForSelectedDate.value.find { it.task.id == taskId }
      val taskName = taskItem?.task?.name
        ?: allTasksState.value.find { it.id == taskId }?.name
        ?: "Task"
      val effectiveInitial = taskItem?.timeSpentSeconds
        ?: com.example.util.TimerManager.getEffectiveTaskSeconds(taskId, curDate, 0L)
      com.example.util.TimerManager.startTimer(taskId, taskName, curDate, effectiveInitial)
    }
  }

  fun pauseTimer() {
    com.example.util.TimerManager.pauseTimer()
  }

  fun resumeTimer() {
    com.example.util.TimerManager.resumeTimer()
  }

  fun stopActiveTimer() {
    com.example.util.TimerManager.stopTimer()
  }

  fun updateTaskSchedule(taskId: Long, startMinutes: Int?, durationMinutes: Int? = null) {
    viewModelScope.launch(Dispatchers.IO) {
      if (taskId < 0) {
        repository.updateEventSubtaskSchedule(
          syntheticTaskId = taskId,
          startMinutes = startMinutes?.coerceIn(0, 1439),
          durationMinutes = durationMinutes?.coerceIn(5, 720)
        )
        return@launch
      }
      val existing = repository.allTasks.first().find { it.id == taskId } ?: return@launch
      val clampedStart = startMinutes?.coerceIn(0, 1439)
      val clampedDuration = durationMinutes?.coerceIn(5, 720) ?: existing.targetTimeMinutes
      repository.updateTask(
        existing.copy(
          scheduledStartMinutes = clampedStart,
          targetTimeMinutes = clampedDuration
        )
      )
    }
  }

  fun applyGeneratedPrepPlan(plan: com.example.util.GeneratedPrepPlan) {
    viewModelScope.launch(Dispatchers.IO) {
      val subtasks = plan.blocks.map { block ->
        val cleanTitle = com.example.data.model.PlanEvent.cleanSubtaskTitle(block.title, plan.testName)
        val timeRange = com.example.data.model.PlanEvent.formatTimeRange(block.startMinutes, block.durationMinutes)
        val structuredNote = buildString {
          append("${plan.testName} • $timeRange")
          if (block.chapterName.isNotBlank()) {
            append("\n${block.chapterName}")
            if (block.subject.isNotBlank()) append(" (${block.subject})")
          }
          if (block.reason.isNotBlank()) {
            append("\n${block.reason}")
          }
        }
        com.example.data.model.PlanSubtask(
          title = cleanTitle,
          isCompleted = false,
          targetDate = block.date,
          assignedDates = block.date,
          startMinutes = block.startMinutes,
          durationMinutes = block.durationMinutes,
          noteText = structuredNote,
          timeSpentSeconds = 0L
        )
      }
      val event = com.example.data.model.PlanEvent(
        title = plan.testName,
        startDate = plan.startDate,
        endDate = plan.testDate,
        taskTitle = plan.testName,
        taskTargetMinutes = 0,
        notes = "${plan.testName} • Test on ${plan.testDate}",
        subtasksJson = com.example.data.model.PlanEvent.serializeSubtasks(subtasks)
      )
      repository.insertPlanEvent(event)
    }
  }

  private fun flushActiveTimer() {
    com.example.util.TimerManager.flushTimer()
  }

  // NEET Test Score actions
  fun addNeetScore(score: NeetTestScore) {
    viewModelScope.launch {
      repository.insertNeetScore(score)
    }
  }

  fun deleteNeetScore(score: NeetTestScore) {
    viewModelScope.launch {
      repository.deleteNeetScore(score)
    }
  }

  // Planned Task actions (Sync with Tracker!)
  fun addPlannedTask(task: PlannedTask) {
    viewModelScope.launch {
      repository.insertPlannedTask(task)

      // Automatically sync with device calendar if enabled
      if (autoCalendarSyncEnabled.value && appContext != null) {
        com.example.util.CalendarSyncUtil.syncEventToDeviceCalendar(
          context = appContext,
          title = task.title,
          description = task.notes.ifBlank { "Planned task inside Habit Tracker app" },
          startDateStr = task.date,
          endDateStr = task.date,
          targetTimeMinutes = task.targetTimeMinutes
        )
      }

      // Also create a HabitTask for that specific date so it appears in Tracker on that date!
      val allTasks = allTasksFlow.stateIn(viewModelScope).value
      val existing = allTasks.find {
        it.name.equals(task.title.trim(), ignoreCase = true) &&
          (it.targetDate == task.date || it.isDefault)
      }
      if (existing == null) {
        repository.insertTask(
          name = task.title.trim(),
          targetDate = task.date, // Specific to this date only!
          repeatDaysMask = 0,
          targetTimeMinutes = task.targetTimeMinutes,
          isDefault = false,
          isStarred = task.isStarred,
          noteText = task.notes
        )
      }
    }
  }

  fun togglePlannedTaskCompleted(task: PlannedTask) {
    viewModelScope.launch {
      val newCompleted = !task.isCompleted
      repository.updatePlannedTask(task.copy(isCompleted = newCompleted))

      // Sync with HabitTaskLog in Tracker for that date
      val allTasks = allTasksFlow.stateIn(viewModelScope).value
      val matched = allTasks.find {
        it.name.equals(task.title.trim(), ignoreCase = true) &&
          (it.targetDate == task.date || it.isDefault || it.isScheduledFor(task.date, DateUtils.getDayOfWeekIndex(task.date)))
      }
      if (matched != null) {
        val logs = repository.getLogsForDate(task.date).stateIn(viewModelScope).value
        val log = logs.find { it.taskId == matched.id }
        if (log != null && log.isCompleted != newCompleted) {
          repository.toggleTaskComplete(matched.id, task.date)
        } else if (log == null && newCompleted) {
          repository.toggleTaskComplete(matched.id, task.date)
        }
      }
    }
  }

  fun togglePlannedTaskStarred(task: PlannedTask) {
    viewModelScope.launch {
      val newStarred = !task.isStarred
      repository.updatePlannedTask(task.copy(isStarred = newStarred))

      // Sync starred status with HabitTask if exists
      val allTasks = allTasksFlow.stateIn(viewModelScope).value
      val matched = allTasks.find {
        it.name.equals(task.title.trim(), ignoreCase = true) && it.targetDate == task.date
      }
      if (matched != null) {
        repository.updateTask(matched.copy(isStarred = newStarred))
      }
    }
  }

  fun togglePlannedTaskArchived(task: PlannedTask) {
    viewModelScope.launch {
      val newArchived = !task.isArchived
      repository.updatePlannedTask(task.copy(isArchived = newArchived))
    }
  }

  fun toggleEventSubtaskComplete(event: com.example.data.model.PlanEvent, subtaskId: String) {
    viewModelScope.launch {
      val subtasks = event.getSubtasks()
      val updated = subtasks.map {
        if (it.id == subtaskId) it.copy(isCompleted = !it.isCompleted) else it
      }
      val updatedEvent = event.copy(subtasksJson = com.example.data.model.PlanEvent.serializeSubtasks(updated))
      repository.updatePlanEvent(updatedEvent)
    }
  }

  fun deletePlannedTask(taskId: Long) {
    viewModelScope.launch {
      val plans = repository.allPlannedTasks.first()
      val plan = plans.find { it.id == taskId }
      repository.deletePlannedTaskById(taskId)

      // Also clean up matching HabitTask if it was single-day for that date
      if (plan != null) {
        val allTasks = allTasksFlow.first()
        val matched = allTasks.find {
          it.name.equals(plan.title, ignoreCase = true) && it.targetDate == plan.date
        }
        if (matched != null) {
          repository.softDeleteTaskById(matched.id)
        }
      }
    }
  }

  // Jump directly to a planned task: switches date to planned date, ensures habit exists, and starts tracking
  fun jumpToPlannedTask(plannedTask: PlannedTask) {
    selectDate(plannedTask.date)
    viewModelScope.launch {
      val existingTasks = allTasksFlow.stateIn(viewModelScope).value
      val match = existingTasks.find {
        it.name.equals(plannedTask.title, ignoreCase = true) &&
          (it.targetDate == plannedTask.date || it.isDefault)
      }
      if (match == null) {
        repository.insertTask(
          name = plannedTask.title,
          targetDate = plannedTask.date,
          repeatDaysMask = 0,
          targetTimeMinutes = plannedTask.targetTimeMinutes,
          isStarred = plannedTask.isStarred,
          noteText = plannedTask.notes
        )
      }
    }
  }

  // Query completed tasks on a specific date for Analytics Day Popup
  fun getDayCompletedTasks(date: String): List<DayCompletedTaskItem> {
    val dayOfWeekIdx = DateUtils.getDayOfWeekIndex(date)
    val tasks = allTasksState.value
    val logs = allLogsState.value.filter { it.date == date }.associateBy { it.taskId }
    val scheduled = tasks.filter { it.isScheduledFor(date, dayOfWeekIdx) }
    return scheduled.map { task ->
      val log = logs[task.id]
      DayCompletedTaskItem(
        taskName = task.name,
        timeSpentSeconds = log?.timeSpentSeconds ?: 0L,
        isCompleted = log?.isCompleted ?: false,
        targetMinutes = task.targetTimeMinutes
      )
    }
  }

  // NEET Chapters Operations
  fun addNeetChapter(
    name: String,
    subject: String,
    isCompleted: Boolean = false,
    isPyqDone: Boolean = false,
    isRevisionDone: Boolean = false,
    isExerciseDone: Boolean = false,
    isArDone: Boolean = false,
    ncertReadCount: Int = 0,
    notes: String = ""
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val chapter = NeetChapter(
        name = name.trim(),
        subject = subject,
        isCompleted = isCompleted,
        isPyqDone = isPyqDone,
        isRevisionDone = isRevisionDone || (ncertReadCount > 0),
        isExerciseDone = isExerciseDone,
        isArDone = isArDone,
        ncertReadCount = ncertReadCount,
        notes = notes.trim()
      )
      repository.insertNeetChapter(chapter)
      notifyNeetWidgetUpdated()
    }
  }

  fun updateNeetChapter(chapter: NeetChapter) {
    viewModelScope.launch {
      repository.updateNeetChapter(chapter)
      notifyNeetWidgetUpdated()
    }
  }

  fun toggleChapterCompleted(chapter: NeetChapter) {
    viewModelScope.launch {
      repository.updateNeetChapter(chapter.copy(isCompleted = !chapter.isCompleted))
      notifyNeetWidgetUpdated()
    }
  }

  fun toggleChapterPyq(chapter: NeetChapter) {
    viewModelScope.launch {
      repository.updateNeetChapter(chapter.copy(isPyqDone = !chapter.isPyqDone))
      notifyNeetWidgetUpdated()
    }
  }

  fun toggleChapterRevision(chapter: NeetChapter) {
    viewModelScope.launch {
      repository.updateNeetChapter(chapter.copy(isRevisionDone = !chapter.isRevisionDone))
      notifyNeetWidgetUpdated()
    }
  }

  fun toggleChapterExercise(chapter: NeetChapter) {
    viewModelScope.launch {
      repository.updateNeetChapter(chapter.copy(isExerciseDone = !chapter.isExerciseDone))
      notifyNeetWidgetUpdated()
    }
  }

  fun toggleChapterAr(chapter: NeetChapter) {
    viewModelScope.launch {
      repository.updateNeetChapter(chapter.copy(isArDone = !chapter.isArDone))
      notifyNeetWidgetUpdated()
    }
  }

  fun incrementChapterNcert(chapter: NeetChapter) {
    val newCount = chapter.ncertReadCount + 1
    viewModelScope.launch {
      repository.updateNeetChapter(
        chapter.copy(
          ncertReadCount = newCount,
          isRevisionDone = (newCount > 0)
        )
      )
      notifyNeetWidgetUpdated()
    }
  }

  fun decrementChapterNcert(chapter: NeetChapter) {
    val newCount = (chapter.ncertReadCount - 1).coerceAtLeast(0)
    viewModelScope.launch {
      repository.updateNeetChapter(
        chapter.copy(
          ncertReadCount = newCount,
          isRevisionDone = (newCount > 0)
        )
      )
      notifyNeetWidgetUpdated()
    }
  }

  fun deleteNeetChapter(chapter: NeetChapter) {
    viewModelScope.launch {
      repository.deleteNeetChapter(chapter)
      notifyNeetWidgetUpdated()
    }
  }

  // NEET MCQ Question Bank & Test Operations
  fun importMcqQuestions(questions: List<McqQuestion>) {
    if (questions.isEmpty()) return
    viewModelScope.launch(Dispatchers.IO) {
      repository.insertAllMcqQuestions(questions)
    }
  }

  fun saveMcqQuestion(question: McqQuestion) {
    viewModelScope.launch(Dispatchers.IO) {
      if (question.id == 0L) {
        repository.insertMcqQuestion(question)
      } else {
        repository.updateMcqQuestion(question)
      }
    }
  }

  fun deleteMcqQuestion(question: McqQuestion) {
    deleteMcqQuestions(listOf(question))
  }

  fun deleteMcqQuestions(questions: List<McqQuestion>) {
    if (questions.isEmpty()) return
    viewModelScope.launch(Dispatchers.IO) {
      val ids = questions.map { it.id }.filter { it > 0L }
      val candidatePaths = questions.flatMap { listOf(it.diagramPath, it.sourcePagePath) }
      if (ids.isNotEmpty()) {
        repository.deleteMcqQuestionsByIds(ids)
      } else {
        questions.forEach { repository.deleteMcqQuestion(it) }
      }
      val remaining = repository.getAllMcqQuestionsDirect()
      val remainingRefs = remaining
        .flatMap { listOfNotNull(it.diagramPath, it.sourcePagePath) }
        .filter { it.isNotBlank() }
        .toSet()
      McqDiagramStorage.deletePathsIfUnreferenced(candidatePaths, remainingRefs)
    }
  }

  fun savePausedMcqSession(session: PausedMcqSession?) {
    _pausedMcqSession.value = session
    appContext?.let { ctx ->
      if (session == null) PausedMcqSessionStore.clear(ctx)
      else PausedMcqSessionStore.save(ctx, session)
    }
  }

  fun completeMcqTest(result: com.example.ui.components.McqTestFinishResult) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.updateAllMcqQuestions(result.updatedQuestions)
      repository.insertMcqTestAttempt(result.attempt)
    }
    savePausedMcqSession(null)
  }

  fun deleteMcqAttempt(attemptId: Long) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.deleteMcqTestAttemptById(attemptId)
    }
  }

  // Presets Management (Independent of daily tasks until added)
  fun addPreset(
    name: String,
    targetTimeMinutes: Int = 0,
    noteText: String = "",
    noteImageUri: String? = null
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      repository.insertTaskPreset(
        name = name.trim(),
        targetTimeMinutes = targetTimeMinutes,
        noteText = noteText.trim(),
        noteImageUri = noteImageUri
      )
    }
  }

  fun deletePreset(id: Long) {
    viewModelScope.launch {
      repository.deleteTaskPresetById(id)
    }
  }

  fun addTaskFromPreset(
    preset: TaskPreset,
    targetDate: String? = null,
    targetDates: Set<String> = emptySet(),
    repeatDaysMask: Int = 0
  ) {
    if (targetDates.isNotEmpty()) {
      scheduleTaskForDates(
        name = preset.name,
        dates = targetDates,
        targetTimeMinutes = preset.targetTimeMinutes,
        noteText = preset.noteText,
        noteImageUri = preset.noteImageUri
      )
    } else if (repeatDaysMask != 0) {
      addTask(
        name = preset.name,
        repeatDaysMask = repeatDaysMask,
        targetTimeMinutes = preset.targetTimeMinutes,
        isDefault = false,
        noteText = preset.noteText,
        noteImageUri = preset.noteImageUri
      )
    } else {
      // Default to the current day / selected day the task is being added on!
      val dayToAdd = targetDate ?: selectedDate.value
      addTask(
        name = preset.name,
        targetDates = setOf(dayToAdd),
        repeatDaysMask = 0,
        targetTimeMinutes = preset.targetTimeMinutes,
        isDefault = false,
        noteText = preset.noteText,
        noteImageUri = preset.noteImageUri
      )
    }
  }

  fun schedulePresetForDates(preset: TaskPreset, dates: Set<String>) {
    if (dates.isEmpty()) return
    scheduleTaskForDates(
      name = preset.name,
      dates = dates,
      targetTimeMinutes = preset.targetTimeMinutes,
      isStarred = false,
      noteText = preset.noteText,
      noteImageUri = preset.noteImageUri
    )
  }

  fun scheduleTaskForDates(
    name: String,
    dates: Set<String>,
    targetTimeMinutes: Int = 0,
    isStarred: Boolean = false,
    noteText: String = "",
    noteImageUri: String? = null
  ) {
    if (name.isBlank() || dates.isEmpty()) return
    viewModelScope.launch {
      val allTasks = repository.allTasks.first()
      dates.forEach { date ->
        val alreadyScheduled = allTasks.any {
          it.name.equals(name.trim(), ignoreCase = true) && it.targetDate == date
        }
        if (!alreadyScheduled) {
          repository.insertTask(
            name = name.trim(),
            targetDate = date,
            targetTimeMinutes = targetTimeMinutes,
            isStarred = isStarred,
            noteText = noteText.trim(),
            noteImageUri = noteImageUri
          )
        }
        val allPlans = repository.allPlannedTasks.first()
        val existsInPlan = allPlans.any {
          it.title.equals(name.trim(), ignoreCase = true) && it.date == date
        }
        if (!existsInPlan) {
          repository.insertPlannedTask(
            PlannedTask(
              title = name.trim(),
              date = date,
              targetTimeMinutes = targetTimeMinutes,
              notes = noteText.trim(),
              isStarred = isStarred
            )
          )
        }
      }
    }
  }

  // Plan Event Management
  fun addPlanEvent(
    title: String,
    startDate: String,
    endDate: String,
    taskTitle: String,
    taskTargetMinutes: Int,
    notes: String,
    subtasks: List<com.example.data.model.EventSubtask> = emptyList()
  ) {
    viewModelScope.launch {
      val event = com.example.data.model.PlanEvent(
        title = title,
        startDate = startDate,
        endDate = endDate,
        taskTitle = taskTitle,
        taskTargetMinutes = taskTargetMinutes,
        notes = notes,
        subtasksJson = com.example.data.model.PlanEvent.serializeSubtasks(subtasks)
      )
      repository.insertPlanEvent(event)

      // Automatically sync with device calendar if enabled
      if (autoCalendarSyncEnabled.value && appContext != null) {
        com.example.util.CalendarSyncUtil.syncEventToDeviceCalendar(
          context = appContext,
          title = title,
          description = notes.ifBlank { "NEET Study Event in Habit Tracker" },
          startDateStr = startDate,
          endDateStr = endDate,
          targetTimeMinutes = taskTargetMinutes
        )
      }
    }
  }

  fun updatePlanEvent(event: com.example.data.model.PlanEvent) {
    viewModelScope.launch {
      repository.updatePlanEvent(event)
    }
  }

  fun deletePlanEvent(event: com.example.data.model.PlanEvent) {
    viewModelScope.launch {
      repository.deletePlanEvent(event)
    }
  }

  fun deletePlanEventById(id: Long) {
    viewModelScope.launch {
      repository.deletePlanEventById(id)
    }
  }

  // Full Data Export & Import (All DB tables + Notes + Images + PDFs + Preferences)
  private suspend fun buildFullBackupPayload(): BackupPayload {
    val themeObj = themePreferences?.let { tp ->
      org.json.JSONObject().apply {
        put("customColorHex", tp.customColorHex.value)
        put("customFontColorHex", tp.customFontColorHex.value)
        put("uiOpacity", tp.uiOpacity.value.toDouble())
        put("textSizeScale", tp.textSizeScale.value.toDouble())
        put("autoCalendarSync", tp.autoCalendarSync.value)
        put("autoGoogleTasksSync", tp.autoGoogleTasksSync.value)
      }
    }
    val goalObj = goalPreferences?.let { gp ->
      val g = gp.goal.value
      org.json.JSONObject().apply {
        put("title", g.title)
        put("examDate", g.examDate)
        put("dailyStudyHoursTarget", g.dailyStudyHoursTarget)
        put("motivationQuote", g.motivationQuote)
      }
    }

    val chapterBtnsJson = chapterButtonPreferences?.let { cbp ->
      val arr = org.json.JSONArray()
      cbp.buttons.value.forEach { btn ->
        arr.put(org.json.JSONObject().apply {
          put("id", btn.id)
          put("name", btn.name)
          put("colorHex", btn.colorHex)
          put("isBuiltIn", btn.isBuiltIn)
          put("isEnabled", btn.isEnabled)
          put("isCounter", btn.isCounter)
        })
      }
      arr.toString()
    }

    return BackupPayload(
      tasks = repository.allTasks.first(),
      logs = repository.allLogs.first(),
      ratings = repository.allRatings.first(),
      scores = repository.allNeetScores.first(),
      plannedTasks = repository.allPlannedTasks.first(),
      events = repository.allPlanEvents.first(),
      presets = repository.allTaskPresets.first(),
      chapters = repository.allNeetChapters.first(),
      mcqQuestions = repository.allMcqQuestions.first(),
      mcqAttempts = repository.allMcqTestAttempts.first(),
      notes = repository.allNotes.first(),
      aiChats = repository.allAiChats.first(),
      customSubjects = noteFolderPreferences?.customSubjects?.value ?: emptyList(),
      customSubfolders = noteFolderPreferences?.customSubfolders?.value ?: emptyMap(),
      themePrefs = themeObj,
      goalPrefs = goalObj,
      chapterButtonsJson = chapterBtnsJson
    )
  }

  suspend fun exportDataToJson(): String {
    val payload = buildFullBackupPayload()
    return BackupArchiveManager.serializePayloadToJson(payload)
  }

  suspend fun exportAllDataToJson(): String = exportDataToJson()

  suspend fun exportFullBackupZipToUri(context: Context, destUri: Uri) {
    val payload = buildFullBackupPayload()
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      context.contentResolver.openOutputStream(destUri)?.use { os ->
        BackupArchiveManager.exportPayloadToZipStream(payload, os, context)
      } ?: throw IllegalStateException("Unable to open destination file for export")
    }
  }

  suspend fun exportFullBackupZipToCacheFile(context: Context): File {
    val payload = buildFullBackupPayload()
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val file = File(exportDir, "Habit_Tracker_Full_Backup_${DateUtils.today()}.zip")
      FileOutputStream(file).use { fos ->
        BackupArchiveManager.exportPayloadToZipStream(payload, fos, context)
      }
      file
    }
  }

  private suspend fun applyImportedPayload(result: BackupImportResult) {
    val p = result.payload
    repository.importData(
      tasks = p.tasks,
      logs = p.logs,
      ratings = p.ratings,
      scores = p.scores,
      plannedTasks = p.plannedTasks,
      events = p.events,
      chapters = p.chapters,
      presets = p.presets,
      notes = p.notes,
      aiChats = p.aiChats,
      mcqQuestions = p.mcqQuestions,
      mcqAttempts = p.mcqAttempts
    )
    repository.syncLegacyChapterNotesToNotesTable()

    if (p.customSubjects.isNotEmpty() || p.customSubfolders.isNotEmpty()) {
      noteFolderPreferences?.importFolders(p.customSubjects, p.customSubfolders)
    }

    p.themePrefs?.let { tp ->
      tp.optString("customColorHex", "").takeIf { it.isNotBlank() }?.let { setCustomColorHex(it) }
      tp.optString("customFontColorHex", "").takeIf { it.isNotBlank() }?.let { setCustomFontColorHex(it) }
      if (tp.has("uiOpacity")) setUiOpacity(tp.optDouble("uiOpacity", 0.85).toFloat())
      if (tp.has("textSizeScale")) setTextSizeScale(tp.optDouble("textSizeScale", 1.0).toFloat())
      if (tp.has("autoCalendarSync")) setAutoCalendarSyncEnabled(tp.optBoolean("autoCalendarSync", false))
      if (tp.has("autoGoogleTasksSync")) setAutoGoogleTasksSyncEnabled(tp.optBoolean("autoGoogleTasksSync", false))
    }

    p.goalPrefs?.let { gp ->
      updateGoal(
        AppGoal(
          title = gp.optString("title", "NEET 2026 Target: 680+ Score"),
          examDate = gp.optString("examDate", "2026-05-03"),
          dailyStudyHoursTarget = gp.optInt("dailyStudyHoursTarget", 10),
          motivationQuote = gp.optString("motivationQuote", "Every single formula and NCERT line matters. Stay relentless.")
        )
      )
    }

    notifyNeetWidgetUpdated()
    notifyTasksWidgetUpdated()
  }

  suspend fun importBackupFromUri(context: Context, uri: Uri): BackupImportResult {
    val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      val mediaDir = NoteMediaUtils.getMediaDir(context)
      context.contentResolver.openInputStream(uri)?.use { ins ->
        BackupArchiveManager.importFromStream(ins, mediaDir)
      } ?: throw IllegalStateException("Unable to read selected backup file")
    }
    applyImportedPayload(result)
    return result
  }

  suspend fun importDataFromJson(jsonString: String): Int {
    val payload = BackupArchiveManager.parsePayloadFromJson(jsonString)
    val result = BackupImportResult(payload = payload, mediaRestoredCount = 0)
    applyImportedPayload(result)
    return result.totalRecordsCount
  }

  fun resetAllData() {
    viewModelScope.launch {
      repository.resetAllData()
      notifyNeetWidgetUpdated()
      notifyTasksWidgetUpdated()
    }
  }

  fun addPresetAsDefaultTask(presetName: String) {
    if (presetName.isBlank()) return
    viewModelScope.launch {
      val allTasks = repository.allTasks.first()
      val existing = allTasks.find { it.name.equals(presetName.trim(), ignoreCase = true) }
      if (existing != null) {
        repository.updateTask(existing.copy(isDefault = true))
      } else {
        repository.insertTask(
          name = presetName.trim(),
          repeatDaysMask = HabitTask.EVERYDAY_MASK,
          targetTimeMinutes = 0,
          isDefault = true
        )
      }
    }
  }

  fun removeDefaultStatus(taskId: Long) {
    viewModelScope.launch {
      val task = repository.allTasks.first().find { it.id == taskId }
      if (task != null) {
        repository.updateTask(task.copy(isDefault = false))
      }
    }
  }

  fun removeDefaultStatusByName(taskName: String) {
    viewModelScope.launch {
      val task = repository.allTasks.first().find { it.name.equals(taskName.trim(), ignoreCase = true) }
      if (task != null) {
        repository.updateTask(task.copy(isDefault = false))
      }
    }
  }

  fun syncAllTasksToCalendar(onResult: (Int) -> Unit) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
      val context = appContext
      if (context != null) {
        val userTasksOnly = repository.allTasks.first().filter { !it.isFromCalendar && !it.isFromGoogleTasks && !it.isDeleted }
        val count = CalendarSyncUtil.syncAllTasksToDeviceCalendar(context, userTasksOnly)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
          onResult(count)
        }
      } else {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onResult(0) }
      }
    }
  }

  fun removeAllExportedCalendarEvents(onResult: (Int) -> Unit) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
      val context = appContext
      if (context != null) {
        val count = CalendarSyncUtil.removeAllSyncedEventsFromDeviceCalendar(context)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
          onResult(count)
        }
      } else {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onResult(0) }
      }
    }
  }

  fun removeAllCalendarSync(onResult: (Int) -> Unit) = removeAllExportedCalendarEvents(onResult)

  fun removeAllImportedCalendarTasks(onResult: (Int) -> Unit) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
      val context = appContext
      val flaggedTasks = repository.getCalendarImportedTasksDirect()
      val removedKeys = flaggedTasks.mapNotNull { t ->
        t.targetDate?.let { t.name.trim().lowercase(Locale.US) to it }
      }.toMutableSet()

      var removedCount = repository.deleteAllCalendarImportedTasks()

      // Also safely remove legacy untagged imports (created before v7.9 isFromCalendar flag)
      // strictly when they match a non-app event currently on the device calendar AND have 0 logged time.
      if (context != null) {
        val deviceKeys = CalendarSyncUtil.queryAllDeviceCalendarEventKeys(context)
        if (deviceKeys.isNotEmpty()) {
          val remaining = repository.allTasks.first()
          val allLogsMap = repository.allLogs.first().groupBy { it.taskId }
          for (task in remaining) {
            if (task.isFromCalendar || task.isDefault || task.eventId != null) continue
            val tDate = task.targetDate ?: continue
            val key = task.name.trim().lowercase(Locale.US) to tDate
            val hasLoggedTime = (allLogsMap[task.id]?.sumOf { it.timeSpentSeconds } ?: 0L) > 0L
            if (deviceKeys.contains(key) && !hasLoggedTime) {
              repository.deleteTaskById(task.id)
              removedKeys.add(key)
              removedCount++
            }
          }
        }
      }

      // Remove matching synced PlannedTasks so Planner stays in sync
      if (removedKeys.isNotEmpty()) {
        val planned = repository.allPlannedTasks.first()
        for (p in planned) {
          val key = p.title.trim().lowercase(Locale.US) to p.date
          if (removedKeys.contains(key)) {
            repository.deletePlannedTaskById(p.id)
          }
        }
      }

      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        onResult(removedCount)
      }
    }
  }

  fun importCalendarEvents(onResult: (Int) -> Unit) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
      val context = appContext
      if (context != null) {
        val imported = CalendarSyncUtil.importEventsFromDeviceCalendar(context)
        val existingTasks = repository.allTasks.first()
        var count = 0
        for (t in imported) {
          val alreadyExists = existingTasks.any {
            !it.isDeleted &&
              it.name.equals(t.name, ignoreCase = true) &&
              (it.targetDate == t.targetDate || (it.targetDate == null && t.targetDate == null))
          }
          if (!alreadyExists) {
            repository.insertTask(
              name = t.name,
              targetDate = t.targetDate,
              noteText = t.noteText,
              isFromCalendar = true
            )
            count++
          }
        }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
          onResult(count)
        }
      } else {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onResult(0) }
      }
    }
  }

  fun importGoogleTasks(onResult: (Result<Int>) -> Unit) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
      val context = appContext
      if (context == null) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
          onResult(Result.failure(IllegalStateException("App context unavailable.")))
        }
        return@launch
      }
      val fetchRes = GoogleTasksSyncManager.fetchAllOpenTasks(context)
      if (fetchRes.isFailure) {
        val err = fetchRes.exceptionOrNull() ?: Exception("Failed to fetch Google Tasks.")
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
          onResult(Result.failure(err))
        }
        return@launch
      }
      val fetched = fetchRes.getOrDefault(emptyList())
      val existingTasks = repository.allTasks.first()
      val existingIds = existingTasks.mapNotNull { it.googleTaskId }.toSet()
      val toImport = GoogleTasksSyncManager.filterNewTasks(fetched, existingIds)
      var importedCount = 0
      val fallbackDate = DateUtils.today()
      for (item in toImport) {
        val noteBuilder = buildString {
          append("Google Tasks (${item.listTitle})")
          if (item.notes.isNotBlank()) {
            append("\n")
            append(item.notes)
          }
        }
        repository.insertTask(
          name = item.title,
          targetDate = item.dueDate ?: fallbackDate,
          noteText = noteBuilder,
          isFromGoogleTasks = true,
          googleTaskId = item.googleTaskId
        )
        importedCount++
      }
      val syncedNow = System.currentTimeMillis()
      if (themePreferences != null) {
        themePreferences.setLastGoogleTasksSyncAt(syncedNow)
      } else {
        _fallbackLastGoogleTasksSyncAt.value = syncedNow
      }
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        onResult(Result.success(importedCount))
      }
    }
  }

  /**
   * Silently pulls open Google Tasks into the Tracker when auto-sync is enabled and Google is connected.
   * Throttled to once per minute unless [force] is true.
   */
  fun syncGoogleTasksIfAutoEnabled(force: Boolean = false) {
    if (!autoGoogleTasksSyncEnabled.value) return
    val context = appContext ?: return
    if (GoogleTasksSyncManager.getConnectedAccount(context) == null) return
    if (isGoogleAutoSyncRunning) return
    val elapsed = System.currentTimeMillis() - lastGoogleTasksSyncAt.value
    if (!force && lastGoogleTasksSyncAt.value > 0L && elapsed < 60_000L) return

    isGoogleAutoSyncRunning = true
    importGoogleTasks {
      isGoogleAutoSyncRunning = false
    }
  }

  fun removeAllImportedGoogleTasks(onResult: (Int) -> Unit) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
      val flagged = repository.getGoogleTasksImportedDirect()
      val removedCount = repository.deleteAllGoogleTasksImported()
      if (appContext != null) {
        AlarmScheduler.clearNotificationsForTaskIds(appContext, flagged.map { it.id })
      }
      val removedKeys = flagged.mapNotNull { t ->
        t.targetDate?.let { t.name.trim().lowercase(Locale.US) to it }
      }.toSet()
      if (removedKeys.isNotEmpty()) {
        val planned = repository.allPlannedTasks.first()
        for (p in planned) {
          val key = p.title.trim().lowercase(Locale.US) to p.date
          if (removedKeys.contains(key)) {
            repository.deletePlannedTaskById(p.id)
          }
        }
      }
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        onResult(removedCount)
      }
    }
  }

  fun disconnectGoogleTasks(onDone: () -> Unit) {
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
      appContext?.let { GoogleTasksSyncManager.disconnect(it) }
      kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        onDone()
      }
    }
  }

  fun moveTaskToNextDay(taskId: Long) {
    viewModelScope.launch {
      val task = repository.allTasks.first().find { it.id == taskId }
      if (task != null) {
        val baseDate = task.targetDate ?: task.targetDates?.split(",")?.firstOrNull() ?: DateUtils.today()
        val nextDay = DateUtils.getNextDay(baseDate)
        val updated = task.copy(targetDate = nextDay, targetDates = null)
        repository.updateTask(updated)
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    flushActiveTimer()
  }

  companion object {
    fun provideFactory(
      repository: HabitRepository,
      themePreferences: ThemePreferences? = null,
      goalPreferences: GoalPreferences? = null,
      context: Context? = null
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return HabitViewModel(repository, themePreferences, goalPreferences, context?.applicationContext) as T
        }
      }
  }
}
