package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.theme.RatingBestGreen
import com.example.ui.theme.RatingWorstBlack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.AttemptQuestionSnapshot
import com.example.data.model.McqQuestion
import com.example.data.model.McqTestAttempt
import com.example.data.model.McqTimerMode
import com.example.data.model.PausedMcqSession
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

data class McqTestFinishResult(
  val attempt: McqTestAttempt,
  val updatedQuestions: List<McqQuestion>,
  val graduatedCount: Int,
  val advancedStreakCount: Int,
  val snapshots: List<AttemptQuestionSnapshot>
)

private fun formatTestTimer(seconds: Long): String {
  val safe = seconds.coerceAtLeast(0L)
  val h = safe / 3600L
  val m = (safe % 3600L) / 60L
  val s = safe % 60L
  return if (h > 0) {
    String.format(Locale.US, "%d:%02d:%02d", h, m, s)
  } else {
    String.format(Locale.US, "%02d:%02d", m, s)
  }
}

@Composable
fun NeetMcqTestScreen(
  questions: List<McqQuestion>,
  chapterSummary: String,
  timerMode: McqTimerMode,
  countdownTotalSeconds: Long,
  initialSession: PausedMcqSession? = null,
  onPauseAndExit: (PausedMcqSession) -> Unit,
  onFinishTest: (McqTestFinishResult) -> Unit,
  onToggleQuestionBookmark: (McqQuestion) -> Unit,
  onToggleQuestionWholePage: (McqQuestion) -> Unit = onToggleQuestionBookmark,
  onMapQuestionAnswer: (McqQuestion, String?) -> Unit,
  onCloseAfterResult: () -> Unit
) {
  if (questions.isEmpty()) {
    onCloseAfterResult()
    return
  }

  var currentIndex by remember {
    mutableIntStateOf((initialSession?.currentIndex ?: 0).coerceIn(0, questions.lastIndex))
  }
  val answers = remember {
    mutableStateMapOf<Long, String>().apply {
      initialSession?.answers?.forEach { (k, v) -> put(k, v) }
    }
  }
  val bookmarked = remember {
    mutableStateMapOf<Long, Boolean>().apply {
      questions.forEach { q -> put(q.id, q.isBookmarked) }
      initialSession?.bookmarkedIds?.forEach { id -> put(id, true) }
    }
  }
  val visitedIds = remember {
    mutableStateMapOf<Long, Boolean>().apply {
      initialSession?.visitedIds?.forEach { put(it, true) }
      questions.getOrNull(currentIndex)?.let { put(it.id, true) }
    }
  }
  val showWholePageMap = remember(questions) {
    mutableStateMapOf<Long, Boolean>().apply {
      questions.forEach { q -> put(q.id, q.showWholePage) }
    }
  }

  var elapsedSeconds by remember { mutableLongStateOf(initialSession?.elapsedSeconds ?: 0L) }
  var isPausedDialogVisible by remember { mutableStateOf(false) }
  var finishedResult by remember { mutableStateOf<McqTestFinishResult?>(null) }
  var zoomDiagramPath by remember { mutableStateOf<String?>(null) }

  val paletteState = rememberLazyListState()
  LaunchedEffect(currentIndex) {
    questions.getOrNull(currentIndex)?.let { visitedIds[it.id] = true }
    try { paletteState.animateScrollToItem(currentIndex) } catch (_: Exception) {}
  }

  fun computeAndFinish() {
    val nowMs = System.currentTimeMillis()
    var correct = 0
    var wrong = 0
    var skipped = 0
    var unmapped = 0
    var score = 0
    var maxScore = 0
    var graduated = 0
    var advancedStreak = 0
    var bookmarkedCount = 0
    val updatedQuestions = mutableListOf<McqQuestion>()
    val snapshots = mutableListOf<AttemptQuestionSnapshot>()

    for (q in questions) {
      val bm = bookmarked[q.id] == true
      if (bm) bookmarkedCount++
      val pick = answers[q.id]
      val outcome = q.copy(isBookmarked = bm).applyAttemptOutcome(pick, nowMs = nowMs)
      updatedQuestions.add(outcome.updatedQuestion)
      if (!q.isUnmapped()) maxScore += 4
      score += outcome.scoreDelta
      when (outcome.resultType) {
        "CORRECT" -> correct++
        "WRONG" -> wrong++
        "UNMAPPED" -> unmapped++
        else -> skipped++
      }
      if (outcome.graduatedFromWrong) graduated++
      if (outcome.advancedWrongStreak) advancedStreak++
      snapshots.add(
        AttemptQuestionSnapshot(
          questionId = q.id,
          chapterName = q.chapterName,
          questionPreview = q.questionText.take(110),
          selectedOption = pick,
          correctOption = q.correctOption,
          resultType = outcome.resultType,
          isBookmarked = bm,
          scoreDelta = outcome.scoreDelta
        )
      )
    }

    val attempt = McqTestAttempt(
      timestamp = nowMs,
      chapterSummary = chapterSummary.ifBlank { "MCQ Practice" },
      timerMode = timerMode.name,
      durationSeconds = elapsedSeconds,
      totalQuestions = questions.size,
      correctCount = correct,
      wrongCount = wrong,
      skippedCount = skipped,
      bookmarkedCount = bookmarkedCount,
      unmappedCount = unmapped,
      score = score,
      maxScore = maxScore,
      itemsJson = McqTestAttempt.serializeSnapshots(snapshots)
    )
    val result = McqTestFinishResult(attempt, updatedQuestions, graduated, advancedStreak, snapshots)
    finishedResult = result
    onFinishTest(result)
  }

  // Live timer ticker (paused while Submit dialog is open or after Finish)
  LaunchedEffect(finishedResult, isPausedDialogVisible, timerMode, countdownTotalSeconds) {
    while (finishedResult == null && !isPausedDialogVisible) {
      delay(1000L)
      elapsedSeconds++
      if (timerMode == McqTimerMode.COUNTDOWN && countdownTotalSeconds > 0L && elapsedSeconds >= countdownTotalSeconds) {
        computeAndFinish()
        break
      }
    }
  }

  BackHandler {
    if (finishedResult != null) {
      onCloseAfterResult()
    } else {
      isPausedDialogVisible = true
    }
  }

  zoomDiagramPath?.let { path ->
    NeetDiagramZoomDialog(
      diagramPath = path,
      title = "Q.${currentIndex + 1} Diagram",
      onDismiss = { zoomDiagramPath = null }
    )
  }

  if (isPausedDialogVisible && finishedResult == null) {
    val answeredCount = answers.size
    val skippedCount = (questions.size - answeredCount).coerceAtLeast(0)
    AlertDialog(
      onDismissRequest = { isPausedDialogVisible = false },
      containerColor = MaterialTheme.colorScheme.surface,
      titleContentColor = MaterialTheme.colorScheme.onSurface,
      textContentColor = MaterialTheme.colorScheme.onSurface,
      title = { Text("Submit Test?", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "Answered: $answeredCount • Unanswered: $skippedCount\nYou can pause to continue later or finish now to calculate your NEET score (+4 / −1 / 0).",
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      },
      confirmButton = {
        Button(
          onClick = {
            isPausedDialogVisible = false
            computeAndFinish()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          ),
          modifier = Modifier.testTag("test_finish_btn")
        ) {
          Text("Finish & Score")
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(
            onClick = {
              isPausedDialogVisible = false
              onPauseAndExit(
                PausedMcqSession(
                  questionIds = questions.map { it.id },
                  answers = answers.toMap(),
                  visitedIds = visitedIds.keys.toSet(),
                  bookmarkedIds = bookmarked.filterValues { it }.keys.toSet(),
                  currentIndex = currentIndex,
                  timerMode = timerMode,
                  elapsedSeconds = elapsedSeconds,
                  countdownTotalSeconds = countdownTotalSeconds,
                  chapterSummary = chapterSummary
                )
              )
            },
            modifier = Modifier.testTag("test_pause_btn")
          ) {
            Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(" Pause")
          }
          TextButton(onClick = { isPausedDialogVisible = false }) {
            Text("Continue")
          }
        }
      }
    )
  }

  Dialog(
    onDismissRequest = { if (finishedResult != null) onCloseAfterResult() else isPausedDialogVisible = true },
    properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      color = MaterialTheme.colorScheme.background
    ) {
      val result = finishedResult
      if (result != null) {
        TestResultContent(
          result = result,
          questions = questions,
          onMapQuestionAnswer = onMapQuestionAnswer,
          onDone = onCloseAfterResult
        )
      } else {
        val currentQ = questions[currentIndex]
        val remainingSecs = if (timerMode == McqTimerMode.COUNTDOWN && countdownTotalSeconds > 0L) {
          (countdownTotalSeconds - elapsedSeconds).coerceAtLeast(0L)
        } else elapsedSeconds
        val timerColor = when {
          timerMode == McqTimerMode.COUNTDOWN && remainingSecs <= 60L -> RatingWorstBlack
          timerMode == McqTimerMode.COUNTDOWN && remainingSecs <= 300L -> Color(0xFFF59E0B)
          else -> MaterialTheme.colorScheme.primary
        }

        Column(modifier = Modifier.fillMaxSize()) {
          // 1. Top Bar: Timer running on left + Submit button on right
          Surface(
            tonalElevation = 0.dp,
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clip(RoundedCornerShape(10.dp))
                  .background(timerColor.copy(alpha = 0.14f))
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Icon(
                  Icons.Default.Schedule,
                  contentDescription = "Test timer",
                  tint = timerColor,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                  Text(
                    text = formatTestTimer(remainingSecs),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = timerColor,
                    modifier = Modifier.testTag("test_timer_text")
                  )
                  Text(
                    text = if (timerMode == McqTimerMode.COUNTDOWN) "Remaining" else "Elapsed",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              Button(
                onClick = { isPausedDialogVisible = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("test_submit_btn")
              ) {
                Text("Submit", fontWeight = FontWeight.Bold)
              }
            }
          }

          // 2. Horizontal Question Number Palette (swipe & select, highlights current question)
          LazyRow(
            state = paletteState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .background(Color.Transparent)
              .testTag("test_question_palette")
          ) {
            itemsIndexed(questions, key = { _, q -> q.id }) { idx, q ->
              val isSelected = idx == currentIndex
              val isAnswered = !answers[q.id].isNullOrBlank()
              val isBm = bookmarked[q.id] == true
              val isVisited = visitedIds[q.id] == true
              val pillBg = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isAnswered -> RatingBestGreen.copy(alpha = 0.2f)
                isVisited -> Color(0xFFF59E0B).copy(alpha = 0.14f)
                else -> Color.Transparent
              }
              val pillBorder = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                isBm -> Color(0xFFF59E0B)
                isAnswered -> RatingBestGreen.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
              }
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(pillBg)
                  .border(if (isSelected) 2.dp else 1.dp, pillBorder, RoundedCornerShape(12.dp))
                  .clickable { currentIndex = idx },
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "${idx + 1}",
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                )
                if (isBm) {
                  Box(
                    modifier = Modifier
                      .size(7.dp)
                      .align(Alignment.TopEnd)
                      .padding(top = 4.dp, end = 4.dp)
                      .clip(CircleShape)
                      .background(Color(0xFFF59E0B))
                  )
                }
              }
            }
          }

          // 3. Question Stage (swipe left/right to navigate questions)
          var dragAccumX by remember { mutableFloatStateOf(0f) }
          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .pointerInput(currentIndex, questions.size) {
                detectHorizontalDragGestures(
                  onDragStart = { dragAccumX = 0f },
                  onDragEnd = {
                    if (dragAccumX < -75f && currentIndex < questions.lastIndex) {
                      currentIndex++
                    } else if (dragAccumX > 75f && currentIndex > 0) {
                      currentIndex--
                    }
                    dragAccumX = 0f
                  },
                  onDragCancel = { dragAccumX = 0f },
                  onHorizontalDrag = { _, dragAmount -> dragAccumX += dragAmount }
                )
              }
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            // Question Header + Bookmark button
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "Question ${currentIndex + 1} of ${questions.size}",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                  ) {
                    Text(
                      text = currentQ.chapterName,
                      fontSize = 11.sp,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                  }
                  if (currentQ.isWrong()) {
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = Color(0xFFEF4444).copy(alpha = 0.16f)
                    ) {
                      Text(
                        text = currentQ.wrongProgressLabel(),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFCA5A5),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                      )
                    }
                  }
                }
              }

              val isBm = bookmarked[currentQ.id] == true
              IconButton(
                onClick = {
                  val next = !isBm
                  bookmarked[currentQ.id] = next
                  onToggleQuestionBookmark(currentQ.copy(isBookmarked = next))
                },
                modifier = Modifier.testTag("test_bookmark_btn")
              ) {
                Icon(
                  if (isBm) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                  contentDescription = if (isBm) "Remove bookmark" else "Bookmark question",
                  tint = if (isBm) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            // Question Stem
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = Color.Transparent),
              elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Text(
                  text = currentQ.questionText,
                  fontSize = 15.sp,
                  lineHeight = 22.sp,
                  color = MaterialTheme.colorScheme.onSurface
                )

                // Whole-page toggle for Table / Diagram / Match / Assertion-Reason questions
                val canToggleFullPage = currentQ.hasWholePageOption()
                val isWholePage = canToggleFullPage && showWholePageMap[currentQ.id] == true
                if (canToggleFullPage) {
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    FilterChip(
                      selected = !isWholePage,
                      onClick = {
                        if (isWholePage) {
                          showWholePageMap[currentQ.id] = false
                          onToggleQuestionWholePage(currentQ.copy(showWholePage = false))
                        }
                      },
                      label = { Text("Cropped", fontSize = 11.5.sp) },
                      shape = RoundedCornerShape(8.dp),
                      colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                      ),
                      border = FilterChipDefaults.filterChipBorder(
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                      ),
                      modifier = Modifier.testTag("test_view_cropped_chip")
                    )
                    FilterChip(
                      selected = isWholePage,
                      onClick = {
                        if (!isWholePage) {
                          showWholePageMap[currentQ.id] = true
                          onToggleQuestionWholePage(currentQ.copy(showWholePage = true))
                        }
                      },
                      label = { Text("Full Page", fontSize = 11.5.sp) },
                      shape = RoundedCornerShape(8.dp),
                      colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Transparent,
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                      ),
                      border = FilterChipDefaults.filterChipBorder(
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                      ),
                      modifier = Modifier.testTag("test_view_fullpage_chip")
                    )
                  }
                }

                // Extracted diagram/table or full page image (aspect-preserving, no distortion)
                val displayVisualPath = if (isWholePage && !currentQ.sourcePagePath.isNullOrBlank()) {
                  currentQ.sourcePagePath
                } else {
                  currentQ.diagramPath
                }
                val visualMaxH = if (isWholePage) 420.dp else 300.dp
                if (!displayVisualPath.isNullOrBlank() && File(displayVisualPath).exists()) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 80.dp, max = visualMaxH)
                      .clip(RoundedCornerShape(10.dp))
                      .background(Color.White)
                      .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                      .clickable { zoomDiagramPath = displayVisualPath }
                  ) {
                    AsyncImage(
                      model = File(displayVisualPath),
                      contentDescription = if (isWholePage) "Question ${currentIndex + 1} full page" else "Question ${currentIndex + 1} diagram or table",
                      contentScale = ContentScale.Fit,
                      modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp, max = visualMaxH)
                        .padding(6.dp)
                    )
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = Color.Black.copy(alpha = 0.65f),
                      modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(if (isWholePage) " Full Page • Zoom" else " Tap to zoom", fontSize = 10.sp, color = Color.White)
                      }
                    }
                  }
                }
              }
            }

            // 4. Four Options (A, B, C, D)
            val chosen = answers[currentQ.id]
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("A", "B", "C", "D").forEach { letter ->
                val optText = currentQ.optionText(letter)
                val isSelected = chosen == letter
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable {
                      if (isSelected) answers.remove(currentQ.id) else answers[currentQ.id] = letter
                    }
                    .testTag("test_option_$letter"),
                  shape = RoundedCornerShape(12.dp),
                  elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                  colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    } else {
                      Color.Transparent
                    }
                  ),
                  border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                  )
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Box(
                      modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                          if (isSelected) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = letter,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                      )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                      text = optText,
                      fontSize = 14.sp,
                      lineHeight = 20.sp,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.weight(1f)
                    )
                  }
                }
              }
            }

            if (currentQ.isUnmapped()) {
              Text(
                "Answer key not mapped yet for this question — you can map it anytime in Chapter Manager or Result Review.",
                fontSize = 11.5.sp,
                color = Color(0xFFF59E0B)
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
          }

          // Bottom Navigation Bar
          Surface(
            tonalElevation = 0.dp,
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedButton(
                onClick = { if (currentIndex > 0) currentIndex-- },
                enabled = currentIndex > 0,
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
              ) {
                Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" Prev")
              }
              TextButton(
                onClick = { answers.remove(currentQ.id) },
                enabled = answers.containsKey(currentQ.id),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
              ) {
                Text("Clear")
              }
              Button(
                onClick = {
                  if (currentIndex < questions.lastIndex) currentIndex++ else isPausedDialogVisible = true
                },
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
              ) {
                Text(if (currentIndex < questions.lastIndex) "Next " else "Submit ")
                Icon(
                  if (currentIndex < questions.lastIndex) Icons.Default.ArrowForward else Icons.Default.CheckCircle,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TestResultContent(
  result: McqTestFinishResult,
  questions: List<McqQuestion>,
  onMapQuestionAnswer: (McqQuestion, String?) -> Unit,
  onDone: () -> Unit
) {
  val a = result.attempt
  val qMap = remember(questions) { questions.associateBy { it.id } }

  Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.linearGradient(
                  listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    Color.Transparent
                  )
                )
              )
              .padding(20.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Test Completed", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = "${a.score} / ${a.maxScore} Marks",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("test_result_score")
              )
              Text(
                text = "+4 Correct • −1 Wrong • 0 Skipped  |  ${a.accuracyPercent()}% Accuracy",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              val secPerQ = if (a.totalQuestions > 0) a.durationSeconds / a.totalQuestions else 0L
              Text(
                text = "Time Taken: ${formatTestTimer(a.durationSeconds)}  (${secPerQ}s / Q)",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          ResultStatTile("Correct", a.correctCount, RatingBestGreen, Modifier.weight(1f))
          ResultStatTile("Wrong", a.wrongCount, RatingWorstBlack, Modifier.weight(1f))
          ResultStatTile("Skipped", a.skippedCount, Color(0xFFF59E0B), Modifier.weight(1f))
          ResultStatTile("Saved", a.bookmarkedCount, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }
      }

      if (result.graduatedCount > 0 || result.advancedStreakCount > 0) {
        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = RatingBestGreen.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, RatingBestGreen.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              if (result.graduatedCount > 0) {
                Text(
                  "🎉 ${result.graduatedCount} question(s) graduated from Wrong to Correct after 2 spaced attempts (≥7 days)!",
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = RatingBestGreen
                )
              }
              if (result.advancedStreakCount > 0) {
                Text(
                  "✓ ${result.advancedStreakCount} wrong question(s) reached 1/2 spaced streak — retry again after 7 days to clear!",
                  fontSize = 12.sp,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
            }
          }
        }
      }

      item {
        Text(
          "Answer Review (${result.snapshots.size})",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      itemsIndexed(result.snapshots) { idx, snap ->
        val q = qMap[snap.questionId]
        val accent = when (snap.resultType) {
          "CORRECT" -> RatingBestGreen
          "WRONG" -> RatingWorstBlack
          "UNMAPPED" -> Color(0xFF8B5CF6)
          else -> Color(0xFFF59E0B)
        }
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                "Q${idx + 1} • ${snap.chapterName}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = when {
                  snap.scoreDelta > 0 -> "+${snap.scoreDelta}"
                  snap.scoreDelta < 0 -> "${snap.scoreDelta}"
                  else -> "0"
                },
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = accent
              )
            }
            Text(snap.questionPreview, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(
              text = "Your Pick: ${snap.selectedOption ?: "Skipped"}  •  Key: ${snap.correctOption ?: "Unmapped"}",
              fontSize = 11.5.sp,
              color = accent,
              fontWeight = FontWeight.SemiBold
            )
            if (snap.correctOption.isNullOrBlank() && q != null) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Map Key:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf("A", "B", "C", "D").forEach { letter ->
                  FilterChip(
                    selected = false,
                    onClick = { onMapQuestionAnswer(q, letter) },
                    label = { Text(letter, fontSize = 11.sp) },
                    shape = RoundedCornerShape(8.dp),
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color.Transparent),
                    border = FilterChipDefaults.filterChipBorder(borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                  )
                }
              }
            }
          }
        }
      }
      item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    Button(
      onClick = onDone,
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp)
        .height(48.dp)
        .testTag("test_result_done_btn")
    ) {
      Text("Back to Questions", fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun ResultStatTile(
  label: String,
  count: Int,
  color: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = color.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = "$count",
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace,
        color = color
      )
      Text(label, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurface)
    }
  }
}
