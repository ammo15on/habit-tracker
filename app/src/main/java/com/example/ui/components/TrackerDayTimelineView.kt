package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.HabitTask
import com.example.ui.TaskItemUiState
import com.example.util.DateUtils
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private const val MINUTES_PER_DAY = 24 * 60
private const val MIN_DP_PER_HOUR = 44f
private const val MAX_DP_PER_HOUR = 280f
private const val DEFAULT_DP_PER_HOUR = 76f
private val TIME_GUTTER_WIDTH = 56.dp

private data class TimelinePlacement(
  val item: TaskItemUiState,
  val startMin: Int,
  val durationMin: Int,
  val lane: Int,
  val totalLanes: Int
)

private fun formatMinutesOfDay(minutes: Int): String {
  val clamped = minutes.coerceIn(0, MINUTES_PER_DAY - 1)
  val h24 = clamped / 60
  val m = clamped % 60
  val amPm = if (h24 < 12) "AM" else "PM"
  val h12 = when (h24 % 12) {
    0 -> 12
    else -> h24 % 12
  }
  return String.format(Locale.getDefault(), "%d:%02d %s", h12, m, amPm)
}

private fun formatHourLabel(hour: Int): String {
  return String.format(Locale.getDefault(), "%02d:00", hour)
}

private fun snapStepForZoom(dpPerHour: Float): Int {
  return when {
    dpPerHour >= 200f -> 1
    dpPerHour >= 72f -> 5
    else -> 15
  }
}

private fun snapMinutes(raw: Int, step: Int): Int {
  val snapped = ((raw + step / 2f) / step).toInt() * step
  return snapped.coerceIn(0, MINUTES_PER_DAY - 5)
}

private fun computeOverlapPlacements(items: List<TaskItemUiState>): List<TimelinePlacement> {
  if (items.isEmpty()) return emptyList()
  val sorted = items.sortedWith(
    compareBy<TaskItemUiState> { it.task.scheduledStartMinutes ?: 0 }
      .thenByDescending { it.task.targetTimeMinutes.coerceAtLeast(30) }
  )

  // Assign greedy lanes inside overlapping clusters
  data class Temp(val item: TaskItemUiState, val start: Int, val end: Int, val lane: Int)
  val placed = mutableListOf<Temp>()
  val laneEnds = mutableListOf<Int>()

  for (st in sorted) {
    val start = (st.task.scheduledStartMinutes ?: 0).coerceIn(0, MINUTES_PER_DAY - 5)
    val dur = st.task.targetTimeMinutes.let { if (it > 0) it else 45 }.coerceIn(15, 720)
    val end = (start + dur).coerceAtMost(MINUTES_PER_DAY)

    var chosenLane = -1
    for (i in laneEnds.indices) {
      if (laneEnds[i] <= start) {
        chosenLane = i
        break
      }
    }
    if (chosenLane == -1) {
      chosenLane = laneEnds.size
      laneEnds.add(end)
    } else {
      laneEnds[chosenLane] = end
    }
    placed.add(Temp(st, start, end, chosenLane))
  }

  return placed.map { cur ->
    val maxLaneInOverlap = placed.filter { other ->
      other.start < cur.end && other.end > cur.start
    }.maxOfOrNull { it.lane } ?: cur.lane
    TimelinePlacement(
      item = cur.item,
      startMin = cur.start,
      durationMin = (cur.end - cur.start).coerceAtLeast(15),
      lane = cur.lane,
      totalLanes = (maxLaneInOverlap + 1).coerceAtLeast(1)
    )
  }
}

private fun findNextOpenSlotMinutes(
  scheduled: List<TaskItemUiState>,
  preferredStart: Int,
  desiredDuration: Int
): Int {
  val busy = scheduled.mapNotNull { st ->
    val s = st.task.scheduledStartMinutes ?: return@mapNotNull null
    val d = st.task.targetTimeMinutes.let { if (it > 0) it else 45 }.coerceIn(15, 720)
    s to (s + d).coerceAtMost(MINUTES_PER_DAY)
  }.sortedBy { it.first }

  var candidate = snapMinutes(preferredStart.coerceIn(0, MINUTES_PER_DAY - desiredDuration), 15)
  var attempts = 0
  while (candidate + desiredDuration <= MINUTES_PER_DAY && attempts < 100) {
    val conflict = busy.firstOrNull { (bs, be) -> candidate < be && (candidate + desiredDuration) > bs }
    if (conflict == null) return candidate
    candidate = snapMinutes(conflict.second, 15)
    attempts++
  }
  return snapMinutes(preferredStart.coerceIn(0, MINUTES_PER_DAY - 15), 15)
}

@Composable
fun TrackerDayTimelineView(
  tasks: List<TaskItemUiState>,
  isToday: Boolean,
  onToggleTimer: (Long) -> Unit,
  onToggleComplete: (Long) -> Unit,
  onEditTask: (HabitTask) -> Unit,
  onRescheduleTask: (taskId: Long, startMinutes: Int?, durationMinutes: Int?) -> Unit,
  onExitTimeline: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val scrollState = rememberScrollState()

  var dpPerHour by remember { mutableFloatStateOf(DEFAULT_DP_PER_HOUR) }
  var isUnscheduledExpanded by remember { mutableStateOf(true) }

  val scheduledTasks = remember(tasks) { tasks.filter { it.task.scheduledStartMinutes != null } }
  val unscheduledTasks = remember(tasks) { tasks.filter { it.task.scheduledStartMinutes == null } }
  val placements = remember(scheduledTasks) { computeOverlapPlacements(scheduledTasks) }

  val nowMinutes = remember(isToday) {
    val cal = Calendar.getInstance()
    cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
  }

  val snapStep = remember(dpPerHour) { snapStepForZoom(dpPerHour) }
  val pxPerHour = with(density) { dpPerHour.dp.toPx() }
  val pxPerMinute = pxPerHour / 60f
  val totalTimelineHeightDp = (dpPerHour * 24f).dp

  // Auto-scroll near current hour or earliest scheduled task once on entry
  var didAutoScroll by remember { mutableStateOf(false) }
  LaunchedEffect(didAutoScroll, scheduledTasks.size, isToday) {
    if (!didAutoScroll) {
      val anchorMin = if (isToday) {
        (nowMinutes - 60).coerceAtLeast(0)
      } else {
        (scheduledTasks.mapNotNull { it.task.scheduledStartMinutes }.minOrNull() ?: (7 * 60)) - 30
      }.coerceAtLeast(0)
      val targetPx = (anchorMin * pxPerMinute).roundToInt()
      scrollState.scrollTo(targetPx)
      didAutoScroll = true
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .pointerInput(onExitTimeline) {
        var accumulatedY = 0f
        detectVerticalDragGestures(
          onDragStart = { accumulatedY = 0f },
          onDragEnd = {
            if (accumulatedY < -25f && onExitTimeline != null) {
              onExitTimeline()
            }
            accumulatedY = 0f
          },
          onDragCancel = { accumulatedY = 0f },
          onVerticalDrag = { _, dragAmount ->
            accumulatedY += dragAmount
          }
        )
      }
  ) {
    // Subtle swipe/tap handle to return to Task List
    if (onExitTimeline != null) {
      var headerDragY by remember { mutableFloatStateOf(0f) }
      val exitThresholdPx = remember(density) { with(density) { 40.dp.toPx() } }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 28.dp)
          .clickable { onExitTimeline() }
          .pointerInput(exitThresholdPx) {
            detectVerticalDragGestures(
              onDragStart = { headerDragY = 0f },
              onDragEnd = {
                if (kotlin.math.abs(headerDragY) >= exitThresholdPx) {
                  onExitTimeline()
                }
                headerDragY = 0f
              },
              onDragCancel = { headerDragY = 0f },
              onVerticalDrag = { _, dragAmount ->
                headerDragY += dragAmount
              }
            )
          }
          .testTag("timeline_exit_handle"),
        contentAlignment = Alignment.Center
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Box(
            modifier = Modifier
              .width(34.dp)
              .height(3.5.dp)
              .clip(RoundedCornerShape(50))
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
          )
          Text(
            text = "Swipe or tap here for task list",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
          )
        }
      }
    }

    // Zoom & Granularity Toolbar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(end = 6.dp)
      ) {
        Text(
          text = "24-Hour Day Grid",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "Pinch or +/− to zoom • Snap: ${snapStep}m • Drag handle",
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = {
            dpPerHour = (dpPerHour * 0.78f).coerceIn(MIN_DP_PER_HOUR, MAX_DP_PER_HOUR)
          },
          enabled = dpPerHour > MIN_DP_PER_HOUR + 1f,
          modifier = Modifier.testTag("timeline_zoom_out")
        ) {
          Icon(
            Icons.Default.Remove,
            contentDescription = "Zoom out timeline",
            modifier = Modifier.size(18.dp)
          )
        }

        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        ) {
          Text(
            text = String.format(Locale.getDefault(), "%.1fx", dpPerHour / 60f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            maxLines = 1
          )
        }

        IconButton(
          onClick = {
            dpPerHour = (dpPerHour * 1.3f).coerceIn(MIN_DP_PER_HOUR, MAX_DP_PER_HOUR)
          },
          enabled = dpPerHour < MAX_DP_PER_HOUR - 1f,
          modifier = Modifier.testTag("timeline_zoom_in")
        ) {
          Icon(
            Icons.Default.Add,
            contentDescription = "Zoom in timeline",
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }

    // Collapsible Unscheduled Tasks Tray
    if (unscheduledTasks.isNotEmpty()) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .clickable { isUnscheduledExpanded = !isUnscheduledExpanded }
              .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Default.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Unscheduled (${unscheduledTasks.size})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
            }
            Icon(
              imageVector = if (isUnscheduledExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
              contentDescription = if (isUnscheduledExpanded) "Collapse unscheduled" else "Expand unscheduled",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp)
            )
          }

          AnimatedVisibility(visible = isUnscheduledExpanded) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              unscheduledTasks.take(6).forEach { st ->
                val dur = st.task.targetTimeMinutes.let { if (it > 0) it else 45 }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = st.task.name,
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = "${dur}m • tap Place to slot on timeline",
                      fontSize = 10.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  TextButton(
                    onClick = {
                      val preferred = if (isToday) (nowMinutes + 15) else 8 * 60
                      val slot = findNextOpenSlotMinutes(scheduledTasks, preferred, dur)
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      onRescheduleTask(st.task.id, slot, null)
                    }
                  ) {
                    Text("Place", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                  }
                }
              }
              if (unscheduledTasks.size > 6) {
                Text(
                  text = "+${unscheduledTasks.size - 6} more unscheduled tasks (visible in List view)",
                  fontSize = 10.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
              }
            }
          }
        }
      }
    }

    // Pinch-zoomable 24-Hour Scroll Canvas
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 8.dp)
        .pointerInput(Unit) {
          // Two-finger pinch detector only; single-finger drags pass through to verticalScroll
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var isPinching = false
            do {
              val event = awaitPointerEvent()
              val pressedCount = event.changes.count { it.pressed }
              if (pressedCount >= 2) {
                val zoom = event.calculateZoom()
                if (zoom != 1f) {
                  isPinching = true
                  dpPerHour = (dpPerHour * zoom).coerceIn(MIN_DP_PER_HOUR, MAX_DP_PER_HOUR)
                  event.changes.forEach { it.consume() }
                }
              }
            } while (event.changes.any { it.pressed } || isPinching && event.changes.isNotEmpty())
          }
        }
        .verticalScroll(scrollState)
        .testTag("tracker_24h_timeline_scroll")
    ) {
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .height(totalTimelineHeightDp)
          .padding(bottom = 24.dp)
      ) {
        val availableEventWidth = maxWidth - TIME_GUTTER_WIDTH - 6.dp
        val tickStep = when {
          dpPerHour >= 200f -> 5
          dpPerHour >= 140f -> 15
          dpPerHour >= 72f -> 30
          else -> 60
        }

        // Hour and sub-hour gridlines + left gutter labels
        for (minute in 0 until MINUTES_PER_DAY step tickStep) {
          val yDp = ((minute / 60f) * dpPerHour).dp
          val isHour = minute % 60 == 0
          val isHalf = minute % 60 == 30
          val lineColor = when {
            isHour -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            isHalf -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f)
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .offset(y = yDp),
            verticalAlignment = Alignment.Top
          ) {
            Box(
              modifier = Modifier
                .width(TIME_GUTTER_WIDTH)
                .padding(end = 6.dp),
              contentAlignment = Alignment.TopEnd
            ) {
              if (isHour) {
                Text(
                  text = formatHourLabel(minute / 60),
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              } else if (isHalf || (tickStep == 15) || (tickStep == 5 && minute % 10 == 0)) {
                Text(
                  text = String.format(Locale.getDefault(), ":%02d", minute % 60),
                  fontSize = 8.5.sp,
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
              }
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .padding(top = 6.dp)
                .height(if (isHour) 1.dp else 0.6.dp)
                .background(lineColor)
            )
          }
        }

        // Vertical divider separating left 24h ruler from task lane
        Box(
          modifier = Modifier
            .offset(x = TIME_GUTTER_WIDTH)
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        )

        // Current-time live line for Today
        if (isToday) {
          val nowYD = ((nowMinutes / 60f) * dpPerHour).dp
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .offset(y = nowYD)
              .zIndex(5f),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              shape = RoundedCornerShape(4.dp),
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.width(TIME_GUTTER_WIDTH - 4.dp)
            ) {
              Text(
                text = String.format(Locale.getDefault(), "%02d:%02d", nowMinutes / 60, nowMinutes % 60),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onError,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
              )
            }
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error)
            )
            Box(
              modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .background(MaterialTheme.colorScheme.error)
            )
          }
        }

        // Scheduled Task Blocks
        placements.forEach { placement ->
          val st = placement.item
          val task = st.task
          val laneWidth = availableEventWidth / placement.totalLanes.toFloat()
          val xOffset = TIME_GUTTER_WIDTH + 4.dp + (laneWidth * placement.lane.toFloat())

          var dragging by remember(task.id) { mutableStateOf(false) }
          var dragOffsetPx by remember(task.id) { mutableFloatStateOf(0f) }
          var resizeDeltaPx by remember(task.id) { mutableFloatStateOf(0f) }
          var lastHapticSnap by remember(task.id) { mutableIntStateOf(placement.startMin) }

          val liveStartRaw = placement.startMin + (dragOffsetPx / pxPerMinute).roundToInt()
          val liveStartMin = snapMinutes(liveStartRaw, snapStep)
          val liveDurRaw = placement.durationMin + (resizeDeltaPx / pxPerMinute).roundToInt()
          val liveDurMin = ((liveDurRaw / snapStep.coerceAtLeast(5)) * snapStep.coerceAtLeast(5))
            .coerceIn(15, 720)
            .coerceAtMost(MINUTES_PER_DAY - liveStartMin)

          val blockHeightDp = ((liveDurMin / 60f) * dpPerHour).dp.coerceAtLeast(48.dp)
          val blockYOffsetPx = ((liveStartMin / 60f) * pxPerHour).roundToInt()

          val accentColor = when {
            task.name.contains("[High", ignoreCase = true) || task.noteText.contains("[High Priority]", ignoreCase = true) ->
              Color(0xFFDC2626)
            task.name.contains("[Medium", ignoreCase = true) || task.noteText.contains("[Medium Priority]", ignoreCase = true) ->
              Color(0xFFD97706)
            task.name.contains("[Coverage", ignoreCase = true) || task.noteText.contains("[Coverage]", ignoreCase = true) ->
              Color(0xFF0D9488)
            task.eventId != null -> MaterialTheme.colorScheme.tertiary
            task.isStarred -> Color(0xFFF59E0B)
            else -> MaterialTheme.colorScheme.primary
          }

          Box(
            modifier = Modifier
              .offset { IntOffset(with(density) { xOffset.roundToPx() }, blockYOffsetPx) }
              .width(laneWidth - 3.dp)
              .height(blockHeightDp)
              .zIndex(if (dragging) 10f else 1f)
              .pointerInput(task.id, snapStep, pxPerMinute) {
                detectDragGesturesAfterLongPress(
                  onDragStart = {
                    dragging = true
                    dragOffsetPx = 0f
                    lastHapticSnap = placement.startMin
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  },
                  onDragCancel = {
                    dragging = false
                    dragOffsetPx = 0f
                  },
                  onDragEnd = {
                    val finalStart = snapMinutes(
                      placement.startMin + (dragOffsetPx / pxPerMinute).roundToInt(),
                      snapStep
                    )
                    dragging = false
                    dragOffsetPx = 0f
                    onRescheduleTask(task.id, finalStart, null)
                  },
                  onDrag = { change, dragAmount ->
                    change.consume()
                    dragOffsetPx += dragAmount.y
                    val snapped = snapMinutes(
                      placement.startMin + (dragOffsetPx / pxPerMinute).roundToInt(),
                      snapStep
                    )
                    if (snapped != lastHapticSnap) {
                      lastHapticSnap = snapped
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                  }
                )
              }
          ) {
            Surface(
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .border(
                  width = if (dragging || st.isRunning) 2.dp else 1.dp,
                  color = if (st.isRunning) accentColor else accentColor.copy(alpha = if (dragging) 0.95f else 0.55f),
                  shape = RoundedCornerShape(10.dp)
                )
                .clickable { onEditTask(task) },
              color = if (st.isCompleted) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
              } else {
                accentColor.copy(alpha = if (dragging) 0.24f else 0.14f)
              },
              shadowElevation = if (dragging) 8.dp else 0.dp
            ) {
              Row(modifier = Modifier.fillMaxSize()) {
                // Left priority stripe + immediate vertical swipe handle
                Box(
                  modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight()
                    .background(accentColor.copy(alpha = if (st.isCompleted) 0.35f else 0.85f))
                    .pointerInput(task.id, snapStep, pxPerMinute) {
                      detectVerticalDragGestures(
                        onDragStart = {
                          dragging = true
                          dragOffsetPx = 0f
                          lastHapticSnap = placement.startMin
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDragCancel = {
                          dragging = false
                          dragOffsetPx = 0f
                        },
                        onDragEnd = {
                          val finalStart = snapMinutes(
                            placement.startMin + (dragOffsetPx / pxPerMinute).roundToInt(),
                            snapStep
                          )
                          dragging = false
                          dragOffsetPx = 0f
                          onRescheduleTask(task.id, finalStart, null)
                        },
                        onVerticalDrag = { change, dragAmount ->
                          change.consume()
                          dragOffsetPx += dragAmount
                          val snapped = snapMinutes(
                            placement.startMin + (dragOffsetPx / pxPerMinute).roundToInt(),
                            snapStep
                          )
                          if (snapped != lastHapticSnap) {
                            lastHapticSnap = snapped
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          }
                        }
                      )
                    },
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = "Drag to reschedule task",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                  )
                }

                // Task info & inline actions
                Column(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = task.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                          fontWeight = FontWeight.Bold,
                          textDecoration = if (st.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        maxLines = if (blockHeightDp >= 72.dp) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                      Text(
                        text = "${formatMinutesOfDay(liveStartMin)} – ${formatMinutesOfDay(liveStartMin + liveDurMin)}" +
                          if (st.timeSpentSeconds > 0L) " • ${DateUtils.formatTime(st.timeSpentSeconds)}" else "",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (dragging) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(
                        onClick = { onToggleTimer(task.id) },
                        modifier = Modifier.testTag("timeline_timer_${task.id}")
                      ) {
                        Icon(
                          imageVector = if (st.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                          contentDescription = if (st.isRunning) "Pause timer" else "Start timer",
                          tint = accentColor,
                          modifier = Modifier.size(18.dp)
                        )
                      }
                      IconButton(
                        onClick = { onToggleComplete(task.id) },
                        modifier = Modifier.testTag("timeline_complete_${task.id}")
                      ) {
                        Icon(
                          imageVector = if (st.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                          contentDescription = if (st.isCompleted) "Mark incomplete" else "Mark complete",
                          tint = if (st.isCompleted) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(18.dp)
                        )
                      }
                      if (laneWidth > 180.dp) {
                        IconButton(
                          onClick = { onRescheduleTask(task.id, null, null) }
                        ) {
                          Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Unschedule task",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                          )
                        }
                      }
                    }
                  }

                  // Bottom edge resize handle when block is tall enough
                  if (blockHeightDp >= 64.dp) {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .pointerInput(task.id, snapStep, pxPerMinute) {
                          detectVerticalDragGestures(
                            onDragEnd = {
                              val finalDur = ((placement.durationMin + (resizeDeltaPx / pxPerMinute).roundToInt()) / 5) * 5
                              resizeDeltaPx = 0f
                              onRescheduleTask(
                                task.id,
                                placement.startMin,
                                finalDur.coerceIn(15, (MINUTES_PER_DAY - placement.startMin).coerceAtLeast(15))
                              )
                            },
                            onDragCancel = { resizeDeltaPx = 0f },
                            onVerticalDrag = { change, amount ->
                              change.consume()
                              resizeDeltaPx += amount
                            }
                          )
                        },
                      contentAlignment = Alignment.Center
                    ) {
                      Box(
                        modifier = Modifier
                          .width(34.dp)
                          .height(3.dp)
                          .clip(RoundedCornerShape(2.dp))
                          .background(accentColor.copy(alpha = 0.5f))
                      )
                    }
                  }
                }
              }
            }

            // Floating live-time preview pill when dragging
            if (dragging) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor,
                shadowElevation = 4.dp,
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .offset(y = (-24).dp)
              ) {
                Text(
                  text = formatMinutesOfDay(liveStartMin),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  fontFamily = FontFamily.Monospace,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
              }
            }
          }
        }
      }
    }
  }
}
