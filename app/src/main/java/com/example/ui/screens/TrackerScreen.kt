package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Today
import com.example.ui.components.GoalDialog
import com.example.ui.components.VoiceCommandPopupDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HabitTask
import com.example.data.model.RatingType
import com.example.ui.HabitViewModel
import com.example.ui.components.AddTaskDialog
import com.example.ui.components.DayRatingSection
import com.example.ui.components.EditTaskDialog
import com.example.ui.components.HamburgerMenuDialog
import com.example.ui.components.PresetsDialog
import com.example.ui.components.TaskRowItem
import com.example.ui.components.TrackerDayTimelineView
import com.example.util.DateUtils

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackerScreen(
  viewModel: HabitViewModel,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
  val tasks by viewModel.tasksForSelectedDate.collectAsStateWithLifecycle()
  val presets by viewModel.presets.collectAsStateWithLifecycle()
  val currentRating by viewModel.currentDayRating.collectAsStateWithLifecycle()
  val totalTimeSeconds by viewModel.totalTimeTodaySeconds.collectAsStateWithLifecycle()
  val planEvents by viewModel.allPlanEvents.collectAsStateWithLifecycle()
  val goal by viewModel.goal.collectAsStateWithLifecycle()
  val activeGoal = remember(goal) {
    goal?.takeIf { it.title.isNotBlank() && it.targetDate.isNotBlank() }
  }

  var showAddDialog by remember { mutableStateOf(false) }
  var showPresetsDialog by remember { mutableStateOf(false) }
  var showGoalDialog by remember { mutableStateOf(false) }
  var taskToEdit by remember { mutableStateOf<HabitTask?>(null) }
  var totalDragX by remember { mutableFloatStateOf(0f) }
  var expandedEventIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
  var isCompletedExpanded by remember { mutableStateOf(false) }
  var showVoiceDialog by remember { mutableStateOf(false) }
  var isTimelineMode by rememberSaveable { mutableStateOf(false) }

  val isToday = remember(selectedDate) { selectedDate == DateUtils.today() }
  val prevDay = remember(selectedDate) { DateUtils.getPreviousDay(selectedDate) }
  val nextDay = remember(selectedDate) { DateUtils.getNextDay(selectedDate) }

  val prevDayFormatted = remember(prevDay) { DateUtils.formatShortDate(prevDay) }
  val nextDayFormatted = remember(nextDay) { DateUtils.formatShortDate(nextDay) }
  val dayAbbr = remember(selectedDate) { DateUtils.formatDayOfWeekAbbr(selectedDate) }
  val fullDate = remember(selectedDate) { DateUtils.formatFullDate(selectedDate) }

  val activeTasks = remember(tasks) { tasks.filter { !it.isCompleted } }
  val completedTasks = remember(tasks) { tasks.filter { it.isCompleted } }

  val activeEventsWithSubtasksToday = remember(planEvents, selectedDate) {
    planEvents.filter { event ->
      selectedDate >= event.startDate && selectedDate <= event.endDate &&
        event.getSubtasks().any { event.isSubtaskApplicableForDate(it, selectedDate) }
    }
  }

  val isBarsVisible by viewModel.isBarsVisible.collectAsStateWithLifecycle()
  val lazyListState = rememberLazyListState()
  val density = LocalDensity.current

  val pullThresholdPx = remember(density) { with(density) { 64.dp.toPx() } }
  var rawPullDownPx by remember { mutableFloatStateOf(0f) }
  var crossedPullThreshold by remember { mutableStateOf(false) }

  val animatedPullPx by animateFloatAsState(
    targetValue = rawPullDownPx.coerceIn(0f, pullThresholdPx * 1.6f),
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "trackerPullDownOffset"
  )

  val nestedScrollConnection = remember(isTimelineMode, pullThresholdPx) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // When user starts pulling back up while holding the pull-down indicator, absorb it first
        if (!isTimelineMode && rawPullDownPx > 0f && available.y < 0f && source == NestedScrollSource.Drag) {
          val next = (rawPullDownPx + available.y).coerceAtLeast(0f)
          val consumedY = next - rawPullDownPx
          rawPullDownPx = next
          crossedPullThreshold = rawPullDownPx >= pullThresholdPx
          return Offset(0f, consumedY)
        }
        viewModel.onScrollDelta(available.y)
        return Offset.Zero
      }

      override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (
          !isTimelineMode &&
          source == NestedScrollSource.Drag &&
          available.y > 0f &&
          lazyListState.firstVisibleItemIndex == 0 &&
          lazyListState.firstVisibleItemScrollOffset == 0
        ) {
          val damped = available.y * 0.55f
          val next = (rawPullDownPx + damped).coerceIn(0f, pullThresholdPx * 1.6f)
          rawPullDownPx = next
          val crossed = next >= pullThresholdPx
          if (crossed && !crossedPullThreshold) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          }
          crossedPullThreshold = crossed
          return Offset(0f, available.y)
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        if (!isTimelineMode && rawPullDownPx > 0f) {
          if (rawPullDownPx >= pullThresholdPx) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            isTimelineMode = true
          }
          rawPullDownPx = 0f
          crossedPullThreshold = false
        }
        return Velocity.Zero
      }
    }
  }

  val fabBottomPadding by animateDpAsState(
    targetValue = if (isBarsVisible) 132.dp else 18.dp,
    animationSpec = tween(durationMillis = 220),
    label = "trackerFabBottomPad"
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .nestedScroll(nestedScrollConnection)
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Collapsible Top Header placed outside LazyColumn to prevent scroll offset snap-back
      AnimatedVisibility(
        visible = isBarsVisible,
        enter = expandVertically(tween(220)) + fadeIn(tween(220)),
        exit = shrinkVertically(tween(220)) + fadeOut(tween(220))
      ) {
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
              .testTag("btn_tracker_hamburger")
          ) {
            Icon(
              imageVector = Icons.Default.Menu,
              contentDescription = "Open Settings & Hub",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(24.dp)
            )
          }

          Box(modifier = Modifier.weight(1f)) {
            DayNavigationHeader(
              selectedDate = selectedDate,
              prevDayText = prevDayFormatted,
              nextDayText = nextDayFormatted,
              totalTimeSeconds = totalTimeSeconds,
              isToday = isToday,
              onPreviousClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.goToPreviousDay()
              },
              onNextClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.goToNextDay()
              },
              onTodayClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.goToToday()
              }
            )
          }
        }
      }

      // Subtle pull-down gesture indicator (no big mode buttons)
      if (!isTimelineMode) {
        val pullProgress = (animatedPullPx / pullThresholdPx).coerceIn(0f, 1f)
        val isReady = pullProgress >= 0.98f
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height((24.dp + with(density) { (animatedPullPx * 0.45f).toDp() }))
            .pointerInput(pullThresholdPx) {
              detectVerticalDragGestures(
                onDragStart = {
                  rawPullDownPx = 0f
                  crossedPullThreshold = false
                },
                onDragEnd = {
                  if (rawPullDownPx >= pullThresholdPx) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isTimelineMode = true
                  }
                  rawPullDownPx = 0f
                  crossedPullThreshold = false
                },
                onDragCancel = {
                  rawPullDownPx = 0f
                  crossedPullThreshold = false
                },
                onVerticalDrag = { _, dragAmount ->
                  val next = (rawPullDownPx + dragAmount * 0.7f).coerceIn(0f, pullThresholdPx * 1.6f)
                  rawPullDownPx = next
                  val crossed = next >= pullThresholdPx
                  if (crossed && !crossedPullThreshold) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  }
                  crossedPullThreshold = crossed
                }
              )
            }
            .testTag("tracker_pull_to_timeline_handle"),
          contentAlignment = Alignment.Center
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
          ) {
            Box(
              modifier = Modifier
                .width((28.dp + (18.dp * pullProgress)))
                .height(3.5.dp)
                .clip(CircleShape)
                .background(
                  if (isReady) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f + 0.35f * pullProgress)
                )
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = if (isReady) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f + 0.38f * pullProgress),
                modifier = Modifier.size(11.dp)
              )
              Text(
                text = if (isReady) "Release for 24h timeline" else "Swipe down for 24h timeline",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 9.5.sp,
                  fontWeight = if (isReady) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isReady) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f + 0.38f * pullProgress)
              )
            }
          }
        }
      }

      AnimatedContent(
        targetState = isTimelineMode,
        transitionSpec = {
          if (targetState) {
            (slideInVertically(tween(260)) { -it / 6 } + fadeIn(tween(220))) togetherWith
              (slideOutVertically(tween(220)) { it / 8 } + fadeOut(tween(180)))
          } else {
            (slideInVertically(tween(260)) { it / 6 } + fadeIn(tween(220))) togetherWith
              (slideOutVertically(tween(220)) { -it / 8 } + fadeOut(tween(180)))
          }
        },
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        label = "trackerViewModeTransition"
      ) { showTimeline ->
      if (showTimeline) {
        TrackerDayTimelineView(
          tasks = tasks,
          isToday = isToday,
          onToggleTimer = { viewModel.toggleTimer(it) },
          onToggleComplete = { viewModel.toggleTaskComplete(it) },
          onEditTask = { taskToEdit = it },
          onRescheduleTask = { taskId, startMin, durMin ->
            viewModel.updateTaskSchedule(taskId, startMin, durMin)
          },
          onExitTimeline = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            isTimelineMode = false
          },
          modifier = Modifier.fillMaxSize()
        )
      } else {
      // Upper scrolling area with task counter and habits list
      Box(
        modifier = Modifier
          .fillMaxSize()
          .offset { IntOffset(0, (animatedPullPx * 0.25f).roundToInt()) }
          .pointerInput(Unit) {
            detectHorizontalDragGestures(
              onDragStart = { totalDragX = 0f },
              onDragEnd = {
                if (totalDragX < -70f) {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  viewModel.goToNextDay()
                } else if (totalDragX > 70f) {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  viewModel.goToPreviousDay()
                }
                totalDragX = 0f
              },
              onDragCancel = { totalDragX = 0f },
              onHorizontalDrag = { _, dragAmount ->
                totalDragX += dragAmount
              }
            )
          }
      ) {
        LazyColumn(
          state = lazyListState,
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
          contentPadding = PaddingValues(top = 8.dp, bottom = 148.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

        // 2. Active Event Subtasks for Today (if any)
        if (activeEventsWithSubtasksToday.isNotEmpty()) {
          item(key = "event_subtasks_section") {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
              ),
              elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
              border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Default.Event,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Event Subtasks for Today",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }

                Spacer(modifier = Modifier.height(10.dp))

                activeEventsWithSubtasksToday.forEach { event ->
                  val applicableSubtasks = event.getSubtasks().filter {
                    event.isSubtaskApplicableForDate(it, selectedDate)
                  }
                  if (applicableSubtasks.isNotEmpty()) {
                    val isExpanded = expandedEventIds.contains(event.id)
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                          expandedEventIds = if (isExpanded) expandedEventIds - event.id else expandedEventIds + event.id
                        }
                        .padding(vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = event.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      IconButton(
                        onClick = {
                          expandedEventIds = if (isExpanded) expandedEventIds - event.id else expandedEventIds + event.id
                        },
                        modifier = Modifier.size(28.dp)
                      ) {
                        Icon(
                          imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                          contentDescription = if (isExpanded) "Collapse subtasks" else "Expand subtasks",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(20.dp)
                        )
                      }
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = "(${applicableSubtasks.count { it.isCompleted }}/${applicableSubtasks.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }

                    if (isExpanded) {
                      applicableSubtasks.forEach { subtask ->
                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              viewModel.toggleEventSubtaskComplete(event, subtask.id)
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Checkbox(
                            checked = subtask.isCompleted,
                            onCheckedChange = {
                              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              viewModel.toggleEventSubtaskComplete(event, subtask.id)
                            }
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(
                            text = subtask.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                              textDecoration = if (subtask.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (subtask.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                   else MaterialTheme.colorScheme.onSurface
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // 2. Tasks List Header with counter and Default Tasks manager
        item(key = "tasks_header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f, fill = false)
            ) {
              Text(
                text = "Habits & Tasks",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 17.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer)
                  .padding(horizontal = 7.dp, vertical = 2.dp)
              ) {
                val completedCount = tasks.count { it.isCompleted }
                Text(
                  text = "$completedCount/${tasks.size}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                )
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              // Goal Countdown display: If an active goal exists, just show no of days in right side of habit and task
              if (activeGoal != null) {
                val daysLeft = DateUtils.daysBetween(DateUtils.today(), activeGoal.targetDate)
                val countdownLabel = if (daysLeft > 1L) "$daysLeft days" else if (daysLeft == 1L) "1 day" else if (daysLeft == 0L) "0 days" else "${-daysLeft} days ago"

                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .clickable { showGoalDialog = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = countdownLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                  )
                }
              }
            }
          }
        }

        // 3. Tasks List Items: Active tasks + Expandable Completed Tasks section
        if (tasks.isEmpty()) {
          item(key = "empty_tasks") {
            EmptyTasksPlaceholder(
              onAddTaskClick = { showAddDialog = true }
            )
          }
        } else {
          // Active Tasks
          items(
            items = activeTasks,
            key = { it.task.id }
          ) { taskState ->
            TaskRowItem(
              taskUiState = taskState,
              onToggleTimer = { viewModel.toggleTimer(taskState.task.id) },
              onToggleComplete = { viewModel.toggleTaskComplete(taskState.task.id) },
              onEditTask = { taskToEdit = taskState.task },
              onDeleteTask = { viewModel.deleteTask(taskState.task.id) },
              onMoveToNextDay = { viewModel.moveTaskToNextDay(taskState.task.id) }
            )
          }

          // Completed Tasks in an expandable section with down arrow
          if (completedTasks.isNotEmpty()) {
            item(key = "completed_tasks_header") {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isCompletedExpanded = !isCompletedExpanded
                  },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                  containerColor = Color.Transparent
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = androidx.compose.foundation.BorderStroke(
                  1.dp,
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = null,
                      tint = com.example.ui.theme.RatingBestGreen,
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Completed Tasks",
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                      Text(
                        text = "${completedTasks.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurface
                      )
                    }
                  }

                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = if (isCompletedExpanded) "Hide" else "Show",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    IconButton(
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isCompletedExpanded = !isCompletedExpanded
                      },
                      modifier = Modifier.size(28.dp)
                    ) {
                      Icon(
                        imageVector = if (isCompletedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isCompletedExpanded) "Collapse completed tasks" else "Expand completed tasks",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                  }
                }
              }
            }

            if (isCompletedExpanded) {
              items(
                items = completedTasks,
                key = { it.task.id }
              ) { taskState ->
                TaskRowItem(
                  taskUiState = taskState,
                  onToggleTimer = { viewModel.toggleTimer(taskState.task.id) },
                  onToggleComplete = { viewModel.toggleTaskComplete(taskState.task.id) },
                  onEditTask = { taskToEdit = taskState.task },
                  onDeleteTask = { viewModel.deleteTask(taskState.task.id) },
                  onMoveToNextDay = { viewModel.moveTaskToNextDay(taskState.task.id) }
                )
              }
            }
          }
        }
      }
      }
      }
      }
    }

    // Floating Action Buttons column: Add Task (+) and Mic button below it
    Column(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(end = 20.dp, bottom = fabBottomPadding),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Mic button for voice commands
      SmallFloatingActionButton(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          showVoiceDialog = true
        },
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.testTag("fab_voice_command")
      ) {
        Icon(
          imageVector = Icons.Default.Mic,
          contentDescription = "Voice Commands",
          modifier = Modifier.size(20.dp)
        )
      }

      // Add Task FAB
      Surface(
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .combinedClickable(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              showAddDialog = true
            },
            onLongClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              showPresetsDialog = true
            }
          )
          .testTag("fab_add_task"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
        tonalElevation = 6.dp
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Add Task (Hold for Presets)",
            modifier = Modifier.size(28.dp)
          )
        }
      }
    }

    // 4. Rate this day: hides simultaneously with the floating bottom navigation bar (exact same curve & duration)
    AnimatedVisibility(
      visible = isBarsVisible,
      enter = slideInVertically(
        animationSpec = tween(durationMillis = 220),
        initialOffsetY = { it }
      ) + fadeIn(animationSpec = tween(durationMillis = 220)),
      exit = slideOutVertically(
        animationSpec = tween(durationMillis = 220),
        targetOffsetY = { it }
      ) + fadeOut(animationSpec = tween(durationMillis = 220)),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = 72.dp)
    ) {
      DayRatingSection(
        selectedRating = currentRating,
        dayAbbreviation = dayAbbr,
        fullDateLabel = fullDate,
        onRatingSelected = { rating ->
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          viewModel.setDayRating(rating)
        }
      )
    }

    if (showVoiceDialog) {
      VoiceCommandPopupDialog(
        viewModel = viewModel,
        onDismiss = { showVoiceDialog = false }
      )
    }
  }

  // Add Task Dialog Sheet
  if (showAddDialog) {
    AddTaskDialog(
      selectedDate = selectedDate,
      onDismiss = { showAddDialog = false },
      onConfirm = { name, targetDates, repeatMask, targetMinutes, reminderTime, noteText, noteImageUri ->
        viewModel.addTask(
          name = name,
          targetDates = targetDates,
          repeatDaysMask = repeatMask,
          targetTimeMinutes = targetMinutes,
          isDefault = false,
          isStarred = false,
          noteText = noteText,
          noteImageUri = noteImageUri,
          reminderTime = reminderTime
        )
        showAddDialog = false
      }
    )
  }


  // Edit Task Dialog (Change Name, Frequency of Days, Target Timer, Default status, Text/Image notes)
  taskToEdit?.let { task ->
    EditTaskDialog(
      task = task,
      onDismiss = { taskToEdit = null },
      onConfirm = { updatedTask ->
        viewModel.updateTask(updatedTask)
        taskToEdit = null
      },
      onDelete = {
        viewModel.deleteTask(task.id)
        taskToEdit = null
      }
    )
  }

  // Presets Dialog (replaces Defaults)
  if (showPresetsDialog) {
    PresetsDialog(
      presets = presets,
      onDismiss = { showPresetsDialog = false },
      onAddPreset = { name -> viewModel.addPreset(name) },
      onDeletePreset = { id -> viewModel.deletePreset(id) },
      onSchedulePresetForDates = { preset, dates ->
        viewModel.schedulePresetForDates(preset, dates)
      },
      onAddPresetToDay = { preset ->
        viewModel.addTaskFromPreset(preset, selectedDate)
        // Keep dialog open so user can add multiple presets without having to reopen
      }
    )
  }

  // Goal Dialog
  if (showGoalDialog) {
    GoalDialog(
      currentGoal = activeGoal,
      onSetGoal = { title, targetDate -> viewModel.setGoal(title, targetDate) },
      onClearGoal = { viewModel.clearGoal() },
      onDismiss = { showGoalDialog = false }
    )
  }
}

@Composable
private fun DayNavigationHeader(
  selectedDate: String,
  prevDayText: String,
  nextDayText: String,
  totalTimeSeconds: Long,
  isToday: Boolean,
  onPreviousClick: () -> Unit,
  onNextClick: () -> Unit,
  onTodayClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("top_day_nav_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = Color.Transparent
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        // Previous Day Button
        OutlinedButton(
          onClick = onPreviousClick,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier.testTag("btn_prev_day")
        ) {
          Icon(
            imageVector = Icons.Default.ArrowBack,
            contentDescription = "Previous Day",
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = prevDayText,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp)
          )
        }

        // Center: Total Active Time Ticker
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(horizontal = 4.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Total Time",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }

          Text(
            text = DateUtils.formatTime(totalTimeSeconds),
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.Bold,
              fontFamily = FontFamily.Monospace,
              fontSize = 20.sp
            ),
            color = MaterialTheme.colorScheme.primary
          )
        }

        // Next Day Button
        OutlinedButton(
          onClick = onNextClick,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
          modifier = Modifier.testTag("btn_next_day")
        ) {
          Text(
            text = nextDayText,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Default.ArrowForward,
            contentDescription = "Next Day",
            modifier = Modifier.size(16.dp)
          )
        }
      }

      if (!isToday) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
              .clickable { onTodayClick() }
              .padding(horizontal = 12.dp, vertical = 4.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Today,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Jump to Today",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyTasksPlaceholder(
  onAddTaskClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 12.dp),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = Color.Transparent
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = Icons.Default.EventNote,
        contentDescription = null,
        modifier = Modifier.size(48.dp),
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = "No tasks created yet",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Create your own habits and study goals with custom timers (or choose NEET presets).",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onAddTaskClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
      ) {
        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Add First Task")
      }
    }
  }
}
