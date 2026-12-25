package com.example.ui.screens

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.NeetChapter
import com.example.data.model.NeetTallyCounter
import com.example.data.model.NeetTestScore
import com.example.data.model.RatingType
import com.example.ui.AiChatMessage
import com.example.ui.DaySummary
import com.example.ui.DetailTab
import com.example.ui.HabitViewModel
import com.example.ui.MonthSummary
import com.example.ui.SubjectTimeBreakdown
import com.example.ui.TaskSubjectAttribution
import com.example.ui.TimelineCycleMode
import com.example.ui.WeekSummary
import com.example.util.ChapterButtonItem
import com.example.ui.components.AddEditChapterDialog
import com.example.ui.components.AddEditTallyDialog
import com.example.ui.components.AddNeetScoreDialog
import com.example.ui.components.CompletedDayTasksDialog
import com.example.ui.components.HamburgerMenuDialog
import com.example.ui.components.NeetProgressWidgetCard
import androidx.compose.material.icons.filled.Insights
import com.example.ui.theme.RatingAverageGrey
import com.example.ui.theme.RatingBestGreen
import com.example.ui.theme.RatingWorstBlack
import com.example.ui.components.ScheduleInputMode
import com.example.ui.components.TestPrepScheduleDialog
import com.example.ui.components.WeightageExplorerCard
import com.example.util.AiAnalysisReport
import com.example.util.WeightageWindow
import com.example.util.AiPresetQuestion
import com.example.util.DateUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
  viewModel: HabitViewModel,
  onNavigateToDate: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  val selectedTab by viewModel.selectedDetailTab.collectAsStateWithLifecycle()
  val timelineMode by viewModel.timelineCycleMode.collectAsStateWithLifecycle()

  val weeksAnalytics by viewModel.weeksAnalytics.collectAsStateWithLifecycle()
  val monthsAnalytics by viewModel.monthsAnalytics.collectAsStateWithLifecycle()
  val daysAnalytics by viewModel.daysAnalytics.collectAsStateWithLifecycle()
  val yearDaysAnalytics by viewModel.yearDaysAnalytics.collectAsStateWithLifecycle()
  val tallyAnalytics by viewModel.taskTallyAnalytics.collectAsStateWithLifecycle()
  val neetScores by viewModel.allNeetScores.collectAsStateWithLifecycle()
  val neetChapters by viewModel.allNeetChapters.collectAsStateWithLifecycle()
  val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()
  val neetTallyCounters by viewModel.allNeetTallyCounters.collectAsStateWithLifecycle()
  val subjectTimeBreakdown by viewModel.subjectTimeBreakdown.collectAsStateWithLifecycle()
  val taskSubjectAttributions by viewModel.taskSubjectAttributions.collectAsStateWithLifecycle()
  val taskSubjectOverrides by viewModel.taskSubjectOverrides.collectAsStateWithLifecycle()
  val hasTimelineLoaded by viewModel.hasTimelineLoaded.collectAsStateWithLifecycle()
  val chapterButtons by viewModel.chapterButtons.collectAsStateWithLifecycle()
  val aiPresetQuestions by viewModel.aiPresetQuestions.collectAsStateWithLifecycle()
  val selectedWeightageWindow by viewModel.selectedWeightageWindow.collectAsStateWithLifecycle()
  val allTasksState by viewModel.allTasksState.collectAsStateWithLifecycle()

  var activeAiReport by remember { mutableStateOf<AiAnalysisReport?>(null) }
  var showScheduleGenerator by remember { mutableStateOf(false) }
  var scheduleInitialMode by remember { mutableStateOf<ScheduleInputMode?>(null) }
  var taskAttributionToCategorize by remember { mutableStateOf<TaskSubjectAttribution?>(null) }
  var selectedDateForTasks by remember { mutableStateOf<String?>(null) }
  val dayTasks by remember(selectedDateForTasks, daysAnalytics) {
    derivedStateOf {
      selectedDateForTasks?.let { viewModel.getDayCompletedTasks(it) } ?: emptyList()
    }
  }

  var showAddNeetDialog by remember { mutableStateOf(false) }
  var showAddChapterDialog by remember { mutableStateOf(false) }
  var chapterToEdit by remember { mutableStateOf<NeetChapter?>(null) }
  var showAddTallyDialog by remember { mutableStateOf(false) }
  var tallyToEdit by remember { mutableStateOf<NeetTallyCounter?>(null) }

  val pagerState = rememberPagerState(
    initialPage = selectedTab.ordinal,
    pageCount = { 3 }
  )
  val coroutineScope = rememberCoroutineScope()

  // Sync pagerState -> viewModel.selectedDetailTab
  LaunchedEffect(pagerState.currentPage) {
    if (viewModel.selectedDetailTab.value.ordinal != pagerState.currentPage) {
      viewModel.selectedDetailTab.value = DetailTab.entries[pagerState.currentPage]
    }
  }

  // Sync viewModel.selectedDetailTab -> pagerState
  LaunchedEffect(selectedTab) {
    if (pagerState.currentPage != selectedTab.ordinal) {
      pagerState.animateScrollToPage(
        page = selectedTab.ordinal,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 160)
      )
    }
  }

  val isBarsVisible by viewModel.isBarsVisible.collectAsStateWithLifecycle()
  val nestedScrollConnection = remember {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        viewModel.onScrollDelta(available.y)
        return Offset.Zero
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .nestedScroll(nestedScrollConnection)
  ) {
    // Top Bar & Tab Row - Automatically hides when scrolling down for more screen space!
    AnimatedVisibility(
      visible = isBarsVisible,
      enter = expandVertically(tween(220)) + fadeIn(tween(220)),
      exit = shrinkVertically(tween(220)) + fadeOut(tween(220))
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Top Header: Flush-left Hamburger aligned identically with Tracker & Planner
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 0.dp, end = 12.dp, top = 4.dp, bottom = 2.dp),
          horizontalArrangement = Arrangement.Start,
          verticalAlignment = Alignment.Top
        ) {
          IconButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.openHamburgerMenu()
            },
            modifier = Modifier
              .size(48.dp)
              .testTag("btn_detail_hamburger")
          ) {
            Icon(
              imageVector = Icons.Default.Menu,
              contentDescription = "Open Settings & Hub",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(24.dp)
            )
          }

          TabRow(
            selectedTabIndex = pagerState.currentPage,
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .testTag("detail_tab_row"),
            containerColor = Color.Transparent,
            divider = {}
          ) {
            // 1. Timeline Tab
            Tab(
              selected = pagerState.currentPage == 0,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (pagerState.currentPage != 0) {
                  coroutineScope.launch {
                    pagerState.animateScrollToPage(
                      page = 0,
                      animationSpec = tween(durationMillis = 160)
                    )
                  }
                }
              },
              modifier = Modifier
                .height(48.dp)
                .testTag("tab_timeline")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.CalendarMonth,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = "Timeline",
                  fontSize = 13.5.sp,
                  letterSpacing = (-0.2).sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                  fontWeight = if (pagerState.currentPage == 0) FontWeight.Bold else FontWeight.SemiBold
                )
              }
            }

            // 2. NEET Tab
            Tab(
              selected = pagerState.currentPage == 1,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                coroutineScope.launch {
                  pagerState.animateScrollToPage(
                    page = 1,
                    animationSpec = tween(durationMillis = 160)
                  )
                }
              },
              modifier = Modifier
                .height(48.dp)
                .testTag("tab_neet")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.School,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = "NEET",
                  fontSize = 13.5.sp,
                  letterSpacing = (-0.2).sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                  fontWeight = if (pagerState.currentPage == 1) FontWeight.Bold else FontWeight.SemiBold
                )
              }
            }

            // 3. Analytics Tab
            Tab(
              selected = pagerState.currentPage == 2,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                coroutineScope.launch {
                  pagerState.animateScrollToPage(
                    page = 2,
                    animationSpec = tween(durationMillis = 160)
                  )
                }
              },
              modifier = Modifier
                .height(48.dp)
                .testTag("tab_analytics")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Insights,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = "Analytics",
                  fontSize = 13.5.sp,
                  letterSpacing = (-0.2).sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                  fontWeight = if (pagerState.currentPage == 2) FontWeight.Bold else FontWeight.SemiBold
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
      }
    }

    // Main Tab Content Area with Smooth Horizontal Pager Swiping across Tabs!
    HorizontalPager(
      state = pagerState,
      beyondBoundsPageCount = 2,
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .padding(horizontal = 16.dp)
    ) { page ->
      when (page) {
        0 -> {
          TimelineSectionView(
            days = yearDaysAnalytics,
            weeks = weeksAnalytics,
            months = monthsAnalytics,
            hasLoaded = hasTimelineLoaded,
            onDayClick = { date ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              selectedDateForTasks = date
            }
          )
        }

        1 -> {
          NeetSectionView(
            chapters = neetChapters,
            tallyCounters = neetTallyCounters,
            habitTallyList = tallyAnalytics,
            testScores = neetScores,
            chapterButtons = chapterButtons,
            onToggleChapterButtonEnabled = { viewModel.toggleChapterButtonEnabled(it) },
            onAddCustomChapterButton = { name, colorHex, isCounter, isToggleWithCounter ->
              viewModel.addCustomChapterButton(name, colorHex, isCounter, isToggleWithCounter)
            },
            onRemoveChapterButton = { viewModel.removeChapterButton(it) },
            onResetChapterButtonsToDefaults = { viewModel.resetChapterButtonsToDefaults() },
            onToggleChapterCustomFlag = { chapter, btnId -> viewModel.toggleChapterCustomFlag(chapter, btnId) },
            onUpdateChapterCustomCounter = { chapter, btnId, delta -> viewModel.updateChapterCustomCounter(chapter, btnId, delta) },
            onToggleChapterCustomToggleOnly = { chapter, btnId -> viewModel.toggleChapterCustomToggleOnly(chapter, btnId) },
            onUpdateChapterCustomCountOnly = { chapter, btnId, delta -> viewModel.updateChapterCustomCountOnly(chapter, btnId, delta) },
            onToggleChapterCompleted = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.toggleChapterCompleted(it)
            },
            onToggleChapterPyq = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.toggleChapterPyq(it)
            },
            onIncrementChapterNcert = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.incrementChapterNcert(it)
            },
            onDecrementChapterNcert = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.decrementChapterNcert(it)
            },
            onToggleChapterExercise = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.toggleChapterExercise(it)
            },
            onToggleChapterAr = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.toggleChapterAr(it)
            },
            onAddChapterClick = { showAddChapterDialog = true },
            onEditChapterClick = { chapterToEdit = it },
            onDeleteChapterClick = { viewModel.deleteNeetChapter(it) },
            onAddTallyClick = { showAddTallyDialog = true },
            onEditTallyClick = { tallyToEdit = it },
            onIncrementTally = { counter, delta ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.incrementNeetTally(counter, delta)
            },
            onDecrementTally = { counter, delta ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.decrementNeetTally(counter, delta)
            },
            onResetTally = { viewModel.resetNeetTally(it) },
            onDeleteTally = { viewModel.deleteNeetTallyCounter(it) },
            onAddScoreClick = { showAddNeetDialog = true },
            onDeleteScoreClick = { viewModel.deleteNeetScore(it) },
            allNotes = allNotes,
            onOpenChapterNotes = { ch ->
              viewModel.openFullScreenNotes(
                subject = ch.subject,
                chapterId = ch.id,
                chapterName = ch.name
              )
            }
          )
        }

        2 -> {
          AnalyticsSectionView(
            chapters = neetChapters,
            testScores = neetScores,
            subjectTimeBreakdown = subjectTimeBreakdown,
            taskSubjectAttributions = taskSubjectAttributions,
            taskSubjectOverrides = taskSubjectOverrides,
            isBarsVisible = isBarsVisible,
            onTaskCategoryClick = { attr ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              taskAttributionToCategorize = attr
            },
            days = daysAnalytics,
            presetQuestions = aiPresetQuestions,
            weightageWindow = selectedWeightageWindow,
            onWeightageWindowChange = { viewModel.setWeightageWindow(it) },
            onOpenScheduleGenerator = { mode ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              scheduleInitialMode = mode
              showScheduleGenerator = true
            },
            onPresetQuestionClick = { question ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.runOnDeviceAiPreset(question.id) { report ->
                activeAiReport = report
              }
            }
          )
        }
      }
    }
  }

  if (showScheduleGenerator) {
    TestPrepScheduleDialog(
      initialMode = scheduleInitialMode,
      initialWindow = selectedWeightageWindow,
      userChapters = neetChapters,
      allNotes = allNotes,
      testScores = neetScores,
      subjectTimes = subjectTimeBreakdown,
      existingTasks = allTasksState,
      onApplyPlan = { plan ->
        viewModel.applyGeneratedPrepPlan(plan)
        onNavigateToDate(plan.startDate)
      },
      onDismiss = { showScheduleGenerator = false }
    )
  }

  // On-Device AI Analysis Report Popup Sheet
  activeAiReport?.let { report ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { activeAiReport = null },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface
    ) {
      AiAnalysisReportSheetContent(
        report = report,
        onClose = { activeAiReport = null }
      )
    }
  }

  // Completed Tasks for Selected Day Dialog
  selectedDateForTasks?.let { date ->
    CompletedDayTasksDialog(
      date = date,
      tasks = dayTasks,
      onDismiss = { selectedDateForTasks = null },
      onNavigateToTracker = { targetDate ->
        selectedDateForTasks = null
        onNavigateToDate(targetDate)
      }
    )
  }

  // Manual Subject Category Override Dialog for AI Task Allocations
  taskAttributionToCategorize?.let { attr ->
    val normalizedKey = attr.taskName.trim().lowercase(Locale.ROOT)
    val currentOverride = taskSubjectOverrides[normalizedKey]
    val categories = listOf(
      "Physics" to Color(0xFF3B82F6),
      "Chemistry" to Color(0xFFEC4899),
      "Botany" to Color(0xFF10B981),
      "Zoology" to Color(0xFFF59E0B),
      "Habits & Tasks" to Color(0xFF8B5CF6)
    )

    AlertDialog(
      onDismissRequest = { taskAttributionToCategorize = null },
      title = {
        Text(
          text = "Change Subject Category",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          val resolvedDate = attr.taskDate.takeIf { it.isNotBlank() }
          if (resolvedDate != null) {
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                taskAttributionToCategorize = null
                onNavigateToDate(resolvedDate)
              },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_go_to_task_day"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Today,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Go to Task's Day ($resolvedDate)",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
          }
          Text(
            text = "Applies everywhere for \"${attr.taskName}\".",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(2.dp))
          categories.forEach { (categoryName, categoryColor) ->
            val isSelected = attr.subject.equals(categoryName, ignoreCase = true)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (isSelected) categoryColor.copy(alpha = 0.16f)
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                )
                .border(
                  width = if (isSelected) 1.5.dp else 1.dp,
                  color = if (isSelected) categoryColor else Color.Transparent,
                  shape = RoundedCornerShape(10.dp)
                )
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  viewModel.setTaskSubjectOverride(attr.taskName, categoryName)
                  taskAttributionToCategorize = null
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(categoryColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = categoryName,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                  ),
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
              if (isSelected) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = "Selected",
                  tint = categoryColor,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      },
      dismissButton = {
        if (!currentOverride.isNullOrBlank()) {
          TextButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.setTaskSubjectOverride(attr.taskName, null)
              taskAttributionToCategorize = null
            }
          ) {
            Text("Reset to AI Auto")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { taskAttributionToCategorize = null }) {
          Text("Cancel")
        }
      }
    )
  }

  // Add NEET Test Score Dialog
  if (showAddNeetDialog) {
    AddNeetScoreDialog(
      onDismiss = { showAddNeetDialog = false },
      onConfirm = { newScore ->
        viewModel.addNeetScore(newScore)
        showAddNeetDialog = false
      }
    )
  }

  // Add Chapter Dialog
  if (showAddChapterDialog) {
    AddEditChapterDialog(
      chapter = null,
      onDismiss = { showAddChapterDialog = false },
      onSave = { name, subject, isCompleted, isPyqDone, isRevisionDone, isExerciseDone, isArDone, ncertReadCount, notes ->
        viewModel.addNeetChapter(
          name = name,
          subject = subject,
          isCompleted = isCompleted,
          isPyqDone = isPyqDone,
          isRevisionDone = isRevisionDone,
          isExerciseDone = isExerciseDone,
          isArDone = isArDone,
          ncertReadCount = ncertReadCount,
          notes = notes
        )
        showAddChapterDialog = false
      }
    )
  }

  // Edit Chapter Dialog
  chapterToEdit?.let { chapter ->
    AddEditChapterDialog(
      chapter = chapter,
      onDismiss = { chapterToEdit = null },
      onSave = { name, subject, isCompleted, isPyqDone, isRevisionDone, isExerciseDone, isArDone, ncertReadCount, notes ->
        viewModel.updateNeetChapter(
          chapter.copy(
            name = name,
            subject = subject,
            isCompleted = isCompleted,
            isPyqDone = isPyqDone,
            isRevisionDone = isRevisionDone,
            isExerciseDone = isExerciseDone,
            isArDone = isArDone,
            ncertReadCount = ncertReadCount,
            notes = notes
          )
        )
        chapterToEdit = null
      },
      onDelete = {
        viewModel.deleteNeetChapter(chapter)
        chapterToEdit = null
      }
    )
  }

  // Add Tally Counter Dialog
  if (showAddTallyDialog) {
    AddEditTallyDialog(
      counter = null,
      onDismiss = { showAddTallyDialog = false },
      onSave = { title, initialCount, target, unit ->
        viewModel.addNeetTallyCounter(
          title = title,
          initialCount = initialCount,
          target = target,
          unit = unit
        )
        showAddTallyDialog = false
      }
    )
  }

  // Edit Tally Counter Dialog
  tallyToEdit?.let { counter ->
    AddEditTallyDialog(
      counter = counter,
      onDismiss = { tallyToEdit = null },
      onSave = { title, count, target, unit ->
        viewModel.updateNeetTallyCounter(
          counter.copy(
            title = title,
            count = count,
            target = target,
            unit = unit
          )
        )
        tallyToEdit = null
      },
      onDelete = {
        viewModel.deleteNeetTallyCounter(counter)
        tallyToEdit = null
      },
      onReset = {
        viewModel.resetNeetTally(counter)
        tallyToEdit = null
      }
    )
  }
}

// -------------------------------------------------------------
// TIMELINE SECTION VIEW (Unified clean dashboard with month selector)
// -------------------------------------------------------------
@Composable
private fun TimelineSectionView(
  days: List<DaySummary>,
  weeks: List<WeekSummary>,
  months: List<MonthSummary>,
  hasLoaded: Boolean,
  onDayClick: (String) -> Unit
) {
  var selectedMonthIndex by remember(months) { mutableStateOf(0) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // 1. Current Week Total Time & Overview on Top
    val currentWeek = weeks.firstOrNull()
    if (currentWeek != null) {
      item(key = "current_week_card") {
        WeekSummaryCard(week = currentWeek, onDayClick = onDayClick)
      }
    }

    // 2. Current Month Box as it is
    val currentMonth = months.firstOrNull()
    if (currentMonth != null) {
      item(key = "current_month_card") {
        MonthSummaryCard(month = currentMonth, onDayClick = onDayClick)
      }
    }

    // 3. Below current month: Current Year Total Time and Emoji Overview (hidden only until snapshot/DB arrives)
    if (hasLoaded || days.isNotEmpty()) {
      item(key = "current_year_overview_card") {
        val yearBest = days.count { it.rating == RatingType.BEST }
        val yearAvg = days.count { it.rating == RatingType.AVERAGE }
        val yearWorst = days.count { it.rating == RatingType.WORST }
        val yearTotalSecs = days.sumOf { it.totalTimeSeconds }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "Current Year Overview (${Calendar.getInstance().get(Calendar.YEAR)})",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 17.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "Total Active Time: ${DateUtils.formatTime(yearTotalSecs)}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.primary
                )
              )
            }
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp)
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            RatingCountEmojiChip(
              emoji = "😊",
              label = "Best",
              count = yearBest,
              modifier = Modifier.weight(1f)
            )
            RatingCountEmojiChip(
              emoji = "😐",
              label = "Average",
              count = yearAvg,
              modifier = Modifier.weight(1f)
            )
            RatingCountEmojiChip(
              emoji = "😞",
              label = "Worst",
              count = yearWorst,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
      }
    }

    // 4. Month Selector & Selected Month View
    if (months.isNotEmpty()) {
      item(key = "month_selector_section") {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Select Month to View",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
          )

          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            items(months.indices.toList()) { index ->
              val m = months[index]
              val isSelected = index == selectedMonthIndex
              FilterChip(
                selected = isSelected,
                onClick = { selectedMonthIndex = index },
                label = { Text(m.monthLabel) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                  selectedLabelColor = MaterialTheme.colorScheme.primary
                )
              )
            }
          }
        }
      }

      val selectedMonth = months.getOrNull(selectedMonthIndex) ?: months.first()
      item(key = "selected_month_card") {
        MonthSummaryCard(month = selectedMonth, onDayClick = onDayClick)
      }
    }
  }
}

// -------------------------------------------------------------
// REFINED ANALYTICS SECTION (Rich progress data & focused AI coach)
// -------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnalyticsSectionView(
  chapters: List<NeetChapter>,
  testScores: List<NeetTestScore>,
  subjectTimeBreakdown: List<SubjectTimeBreakdown>,
  taskSubjectAttributions: List<TaskSubjectAttribution> = emptyList(),
  taskSubjectOverrides: Map<String, String> = emptyMap(),
  isBarsVisible: Boolean = true,
  onTaskCategoryClick: (TaskSubjectAttribution) -> Unit = {},
  days: List<DaySummary>,
  presetQuestions: List<AiPresetQuestion> = emptyList(),
  weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR,
  onWeightageWindowChange: (WeightageWindow) -> Unit = {},
  onOpenScheduleGenerator: (ScheduleInputMode?) -> Unit = {},
  onPresetQuestionClick: (AiPresetQuestion) -> Unit = {}
) {
  val haptic = LocalHapticFeedback.current
  val listState = rememberLazyListState()

  val totalChapters = chapters.size
  val completedChapters = remember(chapters) { chapters.count { it.isCompleted } }

  val ratingStats = remember(days) {
    var best = 0
    var avg = 0
    var worst = 0
    var totalSecs = 0L
    for (d in days) {
      when (d.rating) {
        RatingType.BEST -> best++
        RatingType.AVERAGE -> avg++
        RatingType.WORST -> worst++
        null -> {}
      }
      totalSecs += d.totalTimeSeconds
    }
    Triple(Triple(best, avg, worst), best + avg + worst, totalSecs)
  }
  val bestRatingsCount = ratingStats.first.first
  val avgRatingsCount = ratingStats.first.second
  val worstRatingsCount = ratingStats.first.third
  val ratedDaysCount = ratingStats.second
  val totalStudySeconds = ratingStats.third

  val bottomClearance by animateDpAsState(
    targetValue = if (isBarsVisible) 104.dp else 24.dp,
    animationSpec = tween(durationMillis = 220),
    label = "analyticsBottomClearance"
  )

  LazyColumn(
    state = listState,
    modifier = Modifier
      .fillMaxSize()
      .navigationBarsPadding(),
    contentPadding = PaddingValues(bottom = bottomClearance),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
      // 0. TEST PREP SCHEDULE GENERATOR (Aesthetic Hero Card — Offline OCR Image / PDF / Text)
      item(key = "test_prep_schedule_generator_card") {
        val primary = MaterialTheme.colorScheme.primary
        val tertiary = MaterialTheme.colorScheme.tertiary
        val surfaceContainer = MaterialTheme.colorScheme.surface
        val heroBrush = Brush.linearGradient(
          colors = listOf(
            primary.copy(alpha = 0.14f),
            tertiary.copy(alpha = 0.10f),
            surfaceContainer
          ),
          start = Offset(0f, 0f),
          end = Offset(900f, 600f)
        )
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_schedule_generator_card"),
          shape = RoundedCornerShape(22.dp),
          color = Color.Transparent,
          tonalElevation = 2.dp,
          border = BorderStroke(1.dp, primary.copy(alpha = 0.28f))
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(heroBrush)
          ) {
            // Subtle atmospheric glow orb in top-right corner
            Box(
              modifier = Modifier
                .size(150.dp)
                .align(Alignment.TopEnd)
                .clip(CircleShape)
                .background(
                  Brush.radialGradient(
                    colors = listOf(
                      primary.copy(alpha = 0.18f),
                      tertiary.copy(alpha = 0.06f),
                      Color.Transparent
                    )
                  )
                )
            )

            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              // Top row: glowing icon badge + title + subtle offline badge
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .size(44.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(
                        Brush.linearGradient(
                          colors = listOf(primary, tertiary)
                        )
                      ),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.AutoAwesome,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(22.dp)
                    )
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "Test Prep Planner",
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp
                      ),
                      color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = "Auto-fill your 24h grid from any test syllabus",
                      style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                  border = BorderStroke(1.dp, primary.copy(alpha = 0.25f))
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Lock,
                      contentDescription = null,
                      tint = primary,
                      modifier = Modifier.size(10.dp)
                    )
                    Text(
                      text = "OFFLINE",
                      fontSize = 9.sp,
                      fontWeight = FontWeight.ExtraBold,
                      letterSpacing = 0.6.sp,
                      color = primary
                    )
                  }
                }
              }

              // Insight summary pill chips row
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = primary.copy(alpha = 0.10f)
                ) {
                  Text(
                    text = "${weightageWindow.shortLabel} Weightage",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = tertiary.copy(alpha = 0.12f)
                ) {
                  Text(
                    text = "Open-Slot Smart Fit",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tertiary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                  Text(
                    text = "100% Syllabus Coverage",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                  )
                }
              }

              // Three balanced tactile action tiles
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                val actions = listOf(
                  Triple(
                    "Scan Image",
                    "Photo OCR",
                    ScheduleInputMode.IMAGE
                  ) to Pair(Icons.Default.Image, "btn_analytics_gen_image"),
                  Triple(
                    "Import PDF",
                    "Multi-page",
                    ScheduleInputMode.PDF
                  ) to Pair(Icons.Default.Description, "btn_analytics_gen_pdf"),
                  Triple(
                    "Paste Text",
                    "Syllabus",
                    ScheduleInputMode.TEXT
                  ) to Pair(Icons.Default.EditNote, "btn_analytics_gen_text")
                )

                actions.forEachIndexed { idx, (meta, iconAndTag) ->
                  val (title, subtitle, mode) = meta
                  val (icon, tag) = iconAndTag
                  val accent = when (idx) {
                    0 -> primary
                    1 -> tertiary
                    else -> MaterialTheme.colorScheme.secondary
                  }
                  Surface(
                    onClick = { onOpenScheduleGenerator(mode) },
                    modifier = Modifier
                      .weight(1f)
                      .defaultMinSize(minHeight = 82.dp)
                      .testTag(tag),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center
                    ) {
                      Box(
                        modifier = Modifier
                          .size(34.dp)
                          .clip(CircleShape)
                          .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                      ) {
                        Icon(
                          imageVector = icon,
                          contentDescription = title,
                          tint = accent,
                          modifier = Modifier.size(18.dp)
                        )
                      }
                      Spacer(modifier = Modifier.height(6.dp))
                      Text(
                        text = title,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = subtitle,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 0b. 5Y / 10Y / 15Y HISTORICAL WEIGHTAGE EXPLORER
      item(key = "historical_weightage_explorer") {
        WeightageExplorerCard(
          selectedWindow = weightageWindow,
          onWindowSelected = onWeightageWindowChange
        )
      }

      // 1. HOME SCREEN WIDGET COMPONENT (Chapters, PYQ, NCERT completed out of total)
      item(key = "neet_widget_component") {
        NeetProgressWidgetCard(
          chapters = chapters
        )
      }

      // 2. SUBJECT-WISE DETAILED PROGRESS MATRIX
      item(key = "subject_mastery_matrix") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.School,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Subject Completion Matrix",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Text(
                text = "$completedChapters/$totalChapters Chapters",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = RatingBestGreen
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val subjectStats = remember(chapters) {
              listOf("Botany", "Zoology", "Physics", "Chemistry").map { subj ->
                val subjChapters = chapters.filter { it.subject.equals(subj, ignoreCase = true) }
                val subTotal = subjChapters.size
                val subDone = subjChapters.count { it.isCompleted }
                val subPyq = subjChapters.count { it.isPyqDone }
                val subEx = subjChapters.count { it.isExerciseDone }
                val subAr = subjChapters.count { it.isArDone }
                val subNcert = subjChapters.count { it.ncertReadCount > 0 || it.isRevisionDone }
                listOf(subj, subTotal, subDone, subPyq, subEx, subAr, subNcert)
              }
            }
            subjectStats.forEach { stat ->
              val subj = stat[0] as String
              val subTotal = stat[1] as Int
              val subDone = stat[2] as Int
              val subPyq = stat[3] as Int
              val subEx = stat[4] as Int
              val subAr = stat[5] as Int
              val subNcert = stat[6] as Int
              val subProgress = if (subTotal > 0) subDone.toFloat() / subTotal else 0f
              val subPercent = if (subTotal > 0) (subDone * 100) / subTotal else 0

              val subjColor = when (subj) {
                "Botany" -> Color(0xFF059669)
                "Zoology" -> Color(0xFFD97706)
                "Physics" -> Color(0xFF2563EB)
                else -> Color(0xFF7C3AED)
              }

              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 5.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(subjColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = subj,
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onSurface
                    )
                  }

                  Text(
                    text = "$subDone/$subTotal ($subPercent%) • PYQ: $subPyq • Ex: $subEx • A&R: $subAr • NCERT: $subNcert",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontSize = 10.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  )
                }

                Spacer(modifier = Modifier.height(4.dp))

                LinearProgressIndicator(
                  progress = subProgress,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                  color = subjColor,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
              }
            }
          }
        }
      }

      // 3. TIME DEDICATION & ALLOCATION (% VS TARGET)
      item(key = "subject_breakdown_card") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Schedule,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Time Dedication & Allocation",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Text(
                text = "Target: 40% Bio | 30% Phy | 30% Chem",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // AI Smart Dedication Banner
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Psychology,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "On-Device AI categorizes task names into Physics, Chemistry, Botany, Zoology, or Habits & Tasks.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              subjectTimeBreakdown.forEach { sub ->
                val barColor = when (sub.name) {
                  "Physics" -> Color(0xFF3B82F6)
                  "Chemistry" -> Color(0xFFEC4899)
                  "Botany" -> Color(0xFF10B981)
                  "Zoology" -> Color(0xFFF59E0B)
                  else -> Color(0xFF8B5CF6)
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = sub.name,
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = "${sub.formattedTime}  (${String.format(java.util.Locale.getDefault(), "%.1f", sub.percentage)}%)",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                      ),
                      color = barColor
                    )
                  }

                  LinearProgressIndicator(
                    progress = (sub.percentage / 100f).coerceIn(0f, 1f),
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(3.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                  )
                }
              }
            }

            // Task-by-task AI Allocation Breakdown (User-created tasks only)
            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(8.dp))

            if (taskSubjectAttributions.isEmpty()) {
              Text(
                text = "No user-created tasks yet. Phone calendar events are excluded from AI Task Allocations.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
              )
            } else {
              var showAllTasks by remember { mutableStateOf(false) }

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { showAllTasks = !showAllTasks }
                  .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "AI Task Allocations (${taskSubjectAttributions.size})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = "User tasks only • Tap to edit category or open day",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = if (showAllTasks) "Collapse" else "View All",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                  )
                  Icon(
                    imageVector = if (showAllTasks) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }

              Spacer(modifier = Modifier.height(6.dp))

              val displayedTasks = if (showAllTasks) taskSubjectAttributions else taskSubjectAttributions.take(5)
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                displayedTasks.forEach { taskAttr ->
                  val pillColor = Color(taskAttr.colorHex)
                  val isOverridden = taskSubjectOverrides.containsKey(taskAttr.taskName.trim().lowercase(Locale.ROOT))
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                      .border(
                        width = if (isOverridden) 1.dp else 0.dp,
                        color = if (isOverridden) pillColor.copy(alpha = 0.55f) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                      )
                      .clickable { onTaskCategoryClick(taskAttr) }
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      modifier = Modifier.weight(1f),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(4.dp))
                          .background(pillColor.copy(alpha = 0.18f))
                          .padding(horizontal = 6.dp, vertical = 2.dp)
                      ) {
                        Text(
                          text = if (isOverridden) "${taskAttr.subject} ★" else taskAttr.subject,
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold,
                          color = pillColor,
                          maxLines = 1,
                          softWrap = false
                        )
                      }
                      Spacer(modifier = Modifier.width(8.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = taskAttr.taskName,
                          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                          color = MaterialTheme.colorScheme.onSurface,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                        if (taskAttr.taskDate.isNotBlank()) {
                          Text(
                            text = taskAttr.taskDate,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                          )
                        }
                      }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                      text = taskAttr.formattedTime,
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 4. STUDY CONSISTENCY & DAILY RATINGS INSIGHTS
      item(key = "consistency_insights_card") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.DateRange,
                  contentDescription = null,
                  tint = RatingBestGreen,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Study Consistency & Ratings",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Text(
                text = "Total: ${DateUtils.formatTime(totalStudySeconds)}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val bestPct = if (ratedDaysCount > 0) (bestRatingsCount * 100) / ratedDaysCount else 0
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(RatingBestGreen.copy(alpha = 0.12f))
                  .border(1.dp, RatingBestGreen.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                  .padding(8.dp)
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                  Text("😊 Best", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RatingBestGreen)
                  Text("$bestRatingsCount days", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RatingBestGreen)
                  Text("$bestPct%", fontSize = 10.sp, color = RatingBestGreen)
                }
              }

              val avgPct = if (ratedDaysCount > 0) (avgRatingsCount * 100) / ratedDaysCount else 0
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color.Transparent)
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                  .padding(8.dp)
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                  Text("😐 Average", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                  Text("$avgRatingsCount days", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                  Text("$avgPct%", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }

              val worstPct = if (ratedDaysCount > 0) (worstRatingsCount * 100) / ratedDaysCount else 0
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                  .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                  .padding(8.dp)
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                  Text("😞 Worst", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                  Text("$worstRatingsCount days", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                  Text("$worstPct%", fontSize = 10.sp, color = Color(0xFFEF4444))
                }
              }
            }
          }
        }
      }

      // 5. NEET TEST SCORES OVERVIEW (If scores exist)
      if (testScores.isNotEmpty()) {
        item(key = "test_scores_analytics_card") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = "Mock Tests Performance (${testScores.size} tests)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(8.dp))

              val avgScore = testScores.map { it.totalScore }.average().toInt()
              val maxScore = testScores.maxOf { it.totalScore }
              val latestScore = testScores.maxByOrNull { it.date }?.totalScore ?: 0

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF3B82F6).copy(alpha = 0.12f))
                    .padding(8.dp)
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("Average", fontSize = 10.sp, color = Color(0xFF3B82F6), fontWeight = FontWeight.SemiBold)
                    Text("$avgScore/720", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3B82F6))
                  }
                }

                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RatingBestGreen.copy(alpha = 0.12f))
                    .padding(8.dp)
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("High Score", fontSize = 10.sp, color = RatingBestGreen, fontWeight = FontWeight.SemiBold)
                    Text("$maxScore/720", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RatingBestGreen)
                  }
                }

                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF8B5CF6).copy(alpha = 0.12f))
                    .padding(8.dp)
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("Latest", fontSize = 10.sp, color = Color(0xFF8B5CF6), fontWeight = FontWeight.SemiBold)
                    Text("$latestScore/720", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B5CF6))
                  }
                }
              }
            }
          }
        }
      }

      // 6. ON-DEVICE AI INSIGHTS (100% Offline Preset Questions -> Popup Analysis Sheet)
      item(key = "on_device_ai_insights_card") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Psychology,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "On-Device AI Insights",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
              ) {
                Text(
                  text = "Offline • Private",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
            }

            Text(
              text = "Tap any analysis below for a detailed report computed instantly from your local study data.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            presetQuestions.forEach { q ->
              val accent = Color(q.accentColorHex)
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (q.isDynamicHighlight) accent.copy(alpha = 0.10f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                  )
                  .border(
                    width = 1.dp,
                    color = if (q.isDynamicHighlight) accent.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(12.dp)
                  )
                  .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPresetQuestionClick(q)
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("ai_preset_${q.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Text(
                      text = q.category.uppercase(Locale.ROOT),
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = accent
                    )
                    if (q.isDynamicHighlight) {
                      Box(
                        modifier = Modifier
                          .size(6.dp)
                          .clip(CircleShape)
                          .background(accent)
                      )
                    }
                  }
                  Text(
                    text = q.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 13.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = q.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                  imageVector = Icons.Default.ChevronRight,
                  contentDescription = "Open Analysis",
                  tint = accent,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }
        }
      }
    }
  }

@Composable
private fun AiAnalysisReportSheetContent(
  report: AiAnalysisReport,
  onClose: () -> Unit
) {
  val accent = Color(report.accentColorHex)
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 20.dp)
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = accent.copy(alpha = 0.14f)
        ) {
          Text(
            text = report.badge,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }
        Text(
          text = report.title,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface
        )
      }
      IconButton(
        onClick = onClose,
        modifier = Modifier.size(48.dp)
      ) {
        Icon(Icons.Default.Close, contentDescription = "Close report")
      }
    }

    if (report.headlineMetrics.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        report.headlineMetrics.take(4).forEach { (label, value) ->
          Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = label,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 380.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      items(report.sections) { section ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = section.heading,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface
            )
            section.bullets.forEach { bullet ->
              Row(verticalAlignment = Alignment.Top) {
                Text(
                  text = "•",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                  color = accent,
                  modifier = Modifier.padding(end = 8.dp, top = 1.dp)
                )
                Text(
                  text = bullet,
                  style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
                )
              }
            }
          }
        }
      }
    }

    Text(
      text = report.summaryLine,
      style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Button(
      onClick = onClose,
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("btn_close_ai_report_sheet"),
      shape = RoundedCornerShape(12.dp)
    ) {
      Text("Done")
    }
  }
}

// -------------------------------------------------------------
// 1. WEEKS VIEW
// -------------------------------------------------------------
@Composable
private fun WeeksAnalyticsView(
  weeks: List<WeekSummary>,
  onDayClick: (String) -> Unit
) {
  val totalBest = weeks.sumOf { it.bestCount }
  val totalAverage = weeks.sumOf { it.averageCount }
  val totalWorst = weeks.sumOf { it.worstCount }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      RatingCountSummaryCard(
        bestCount = totalBest,
        averageCount = totalAverage,
        worstCount = totalWorst,
        title = "Weekly Ratings Overview"
      )
    }

    items(weeks) { week ->
      WeekSummaryCard(week = week, onDayClick = onDayClick)
    }
  }
}

@Composable
private fun WeekSummaryCard(
  week: WeekSummary,
  onDayClick: (String) -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .border(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(16.dp)
        )
        .padding(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = week.weekLabel,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              modifier = Modifier.size(13.dp),
              tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Total: ${DateUtils.formatTime(week.totalTimeSeconds)}",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
              ),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Color.Transparent)
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                RoundedCornerShape(8.dp)
              )
              .padding(horizontal = 6.dp, vertical = 4.dp)
          ) {
            Text(
              text = "😊 ${week.bestCount}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Color.Transparent)
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                RoundedCornerShape(8.dp)
              )
              .padding(horizontal = 6.dp, vertical = 4.dp)
          ) {
            Text(
              text = "😐 ${week.averageCount}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Color.Transparent)
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                RoundedCornerShape(8.dp)
              )
              .padding(horizontal = 6.dp, vertical = 4.dp)
          ) {
            Text(
              text = "😞 ${week.worstCount}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 7 Days row (Mon..Sun)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        week.days.forEach { day ->
          DayRatingBadge(
            day = day,
            onClick = { onDayClick(day.date) }
          )
        }
      }
    }
  }
}

// -------------------------------------------------------------
// 2. MONTHS VIEW
// -------------------------------------------------------------
@Composable
private fun MonthsAnalyticsView(
  months: List<MonthSummary>,
  onDayClick: (String) -> Unit
) {
  val totalBest = months.sumOf { it.bestCount }
  val totalAverage = months.sumOf { it.averageCount }
  val totalWorst = months.sumOf { it.worstCount }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      RatingCountSummaryCard(
        bestCount = totalBest,
        averageCount = totalAverage,
        worstCount = totalWorst,
        title = "Monthly Ratings Overview"
      )
    }

    items(months) { month ->
      MonthSummaryCard(month = month, onDayClick = onDayClick)
    }
  }
}

@Composable
private fun MonthSummaryCard(
  month: MonthSummary,
  onDayClick: (String) -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .border(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(16.dp)
        )
        .padding(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = month.monthLabel,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Total Active: ${DateUtils.formatTime(month.totalTimeSeconds)}",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = FontFamily.Monospace,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Color.Transparent)
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                RoundedCornerShape(8.dp)
              )
              .padding(horizontal = 6.dp, vertical = 4.dp)
          ) {
            Text(
              text = "😊 ${month.bestCount}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Color.Transparent)
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                RoundedCornerShape(8.dp)
              )
              .padding(horizontal = 6.dp, vertical = 4.dp)
          ) {
            Text(
              text = "😐 ${month.averageCount}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Color.Transparent)
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                RoundedCornerShape(8.dp)
              )
              .padding(horizontal = 6.dp, vertical = 4.dp)
          ) {
            Text(
              text = "😞 ${month.worstCount}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Weekday column headers
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEach { dayHeader ->
          Text(
            text = dayHeader,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      val firstDate = month.days.firstOrNull()?.date
      val startDayOffset = if (firstDate != null) DateUtils.getDayOfWeekIndex(firstDate) else 0
      val gridCells = buildList<DaySummary?> {
        repeat(startDayOffset) { add(null) }
        addAll(month.days)
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        gridCells.chunked(7).forEach { weekChunk ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            weekChunk.forEach { day ->
              Box(modifier = Modifier.weight(1f)) {
                if (day != null) {
                  MiniDayGridCell(
                    day = day,
                    onClick = { onDayClick(day.date) }
                  )
                }
              }
            }
            if (weekChunk.size < 7) {
              repeat(7 - weekChunk.size) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}

// -------------------------------------------------------------
// 3. DAYS VIEW
// -------------------------------------------------------------
@Composable
private fun DaysAnalyticsView(
  days: List<DaySummary>,
  onDayClick: (String) -> Unit
) {
  val totalBest = days.count { it.rating == RatingType.BEST }
  val totalAverage = days.count { it.rating == RatingType.AVERAGE }
  val totalWorst = days.count { it.rating == RatingType.WORST }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      RatingCountSummaryCard(
        bestCount = totalBest,
        averageCount = totalAverage,
        worstCount = totalWorst,
        title = "Daily Ratings Overview"
      )
    }

    items(days) { day ->
      DayAnalyticsRow(day = day, onClick = { onDayClick(day.date) })
    }
  }
}

@Composable
private fun DayAnalyticsRow(
  day: DaySummary,
  onClick: () -> Unit
) {
  val rating = day.rating
  val ratingBg = when (rating) {
    RatingType.BEST -> RatingBestGreen.copy(alpha = 0.2f)
    RatingType.AVERAGE -> RatingAverageGrey.copy(alpha = 0.4f)
    RatingType.WORST -> RatingWorstBlack.copy(alpha = 0.2f)
    null -> Color.Transparent
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() },
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ratingBg)
            .border(
              width = 1.dp,
              color = if (rating != null) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
              shape = RoundedCornerShape(10.dp)
            ),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = when (rating) {
              RatingType.BEST -> "😊"
              RatingType.AVERAGE -> "😐"
              RatingType.WORST -> "😞"
              null -> day.dayOfWeekAbbr
            },
            fontSize = if (rating != null) 18.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
          Text(
            text = DateUtils.formatFullDate(day.date),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Rating: ${rating?.label ?: "Unrated"}  •  Tasks: ${day.completedTasksCount}/${day.totalTasksCount}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Text(
        text = DateUtils.formatTime(day.totalTimeSeconds),
        style = MaterialTheme.typography.labelMedium.copy(
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        ),
        color = MaterialTheme.colorScheme.primary
      )
    }
  }
}

@Composable
private fun RatingCountSummaryCard(
  bestCount: Int,
  averageCount: Int,
  worstCount: Int,
  title: String
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        RatingCountEmojiChip(
          emoji = "😊",
          label = "Best",
          count = bestCount,
          modifier = Modifier.weight(1f)
        )
        RatingCountEmojiChip(
          emoji = "😐",
          label = "Average",
          count = averageCount,
          modifier = Modifier.weight(1f)
        )
        RatingCountEmojiChip(
          emoji = "😞",
          label = "Worst",
          count = worstCount,
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun RatingCountEmojiChip(
  emoji: String,
  label: String,
  count: Int,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Text(text = emoji, fontSize = 18.sp)
      Spacer(modifier = Modifier.width(6.dp))
      Column {
        Text(
          text = "$count",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun DayRatingBadge(
  day: DaySummary,
  onClick: () -> Unit
) {
  val rating = day.rating
  val ratingBg = when (rating) {
    RatingType.BEST -> RatingBestGreen.copy(alpha = 0.2f)
    RatingType.AVERAGE -> RatingAverageGrey.copy(alpha = 0.4f)
    RatingType.WORST -> RatingWorstBlack.copy(alpha = 0.2f)
    null -> Color.Transparent
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable { onClick() }
      .padding(4.dp)
  ) {
    Text(
      text = day.dayOfWeekAbbr,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(4.dp))
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(ratingBg)
        .border(
          width = 1.dp,
          color = if (rating != null) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
          shape = RoundedCornerShape(8.dp)
        ),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = when (rating) {
          RatingType.BEST -> "😊"
          RatingType.AVERAGE -> "😐"
          RatingType.WORST -> "😞"
          null -> day.date.takeLast(2)
        },
        fontSize = if (rating != null) 16.sp else 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
    }
  }
}

@Composable
private fun MiniDayGridCell(
  day: DaySummary,
  onClick: () -> Unit
) {
  val rating = day.rating
  val ratingBg = when (rating) {
    RatingType.BEST -> RatingBestGreen.copy(alpha = 0.2f)
    RatingType.AVERAGE -> RatingAverageGrey.copy(alpha = 0.4f)
    RatingType.WORST -> RatingWorstBlack.copy(alpha = 0.2f)
    null -> Color.Transparent
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(34.dp)
      .clip(RoundedCornerShape(6.dp))
      .background(ratingBg)
      .border(
        width = 1.dp,
        color = if (rating != null) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
        shape = RoundedCornerShape(6.dp)
      )
      .clickable { onClick() },
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = when (rating) {
        RatingType.BEST -> "😊"
        RatingType.AVERAGE -> "😐"
        RatingType.WORST -> "😞"
        null -> day.date.takeLast(2)
      },
      fontSize = if (rating != null) 14.sp else 11.sp,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}
