package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.McqQuestion
import com.example.data.model.McqTestAttempt
import com.example.data.model.McqTimerMode
import com.example.data.model.NeetChapter
import com.example.data.model.PausedMcqSession
import com.example.ui.components.NeetMcqChapterEditorDialog
import com.example.ui.components.NeetMcqImportDialog
import com.example.ui.components.NeetMcqTestScreen
import com.example.ui.components.McqTestFinishResult
import com.example.ui.theme.RatingBestGreen
import com.example.ui.theme.RatingWorstBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SkippedAmber = Color(0xFFF59E0B)
private val UnmappedViolet = Color(0xFF8B5CF6)

private enum class SummaryBucket(val title: String) {
  WRONG("Wrong"),
  SKIPPED("Skipped"),
  CORRECT("Correct"),
  BOOKMARKED("Bookmarked")
}

@Composable
private fun SummaryBucket.accentColor(): Color = when (this) {
  SummaryBucket.WRONG -> RatingWorstBlack
  SummaryBucket.SKIPPED -> SkippedAmber
  SummaryBucket.CORRECT -> RatingBestGreen
  SummaryBucket.BOOKMARKED -> MaterialTheme.colorScheme.primary
}

private data class ActiveTestLaunch(
  val questions: List<McqQuestion>,
  val chapterSummary: String,
  val timerMode: McqTimerMode,
  val countdownTotalSeconds: Long,
  val resumeSession: PausedMcqSession? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeetQuestionsView(
  chapters: List<NeetChapter>,
  questions: List<McqQuestion>,
  attempts: List<McqTestAttempt>,
  pausedSession: PausedMcqSession?,
  onImportQuestions: (List<McqQuestion>) -> Unit,
  onSaveQuestion: (McqQuestion) -> Unit,
  onDeleteQuestion: (McqQuestion) -> Unit,
  onDeleteQuestions: (List<McqQuestion>) -> Unit = { list -> list.forEach(onDeleteQuestion) },
  onSavePausedSession: (PausedMcqSession?) -> Unit,
  onCompleteTest: (McqTestFinishResult) -> Unit,
  onDeleteAttempt: (Long) -> Unit
) {
  var showStartTestDialog by remember { mutableStateOf(false) }
  var importInitialMode by remember { mutableStateOf<String?>(null) }
  var selectedChapterForEdit by remember { mutableStateOf<NeetChapter?>(null) }
  var selectedBucketModal by remember { mutableStateOf<SummaryBucket?>(null) }
  var activeTest by remember { mutableStateOf<ActiveTestLaunch?>(null) }

  var isSummaryExpanded by remember { mutableStateOf(true) }
  var isAttemptsExpanded by remember { mutableStateOf(true) }
  var chapterSubjectFilter by remember { mutableStateOf("All") }
  var chapterSearch by remember { mutableStateOf("") }

  // Counts
  val wrongQuestions = remember(questions) { questions.filter { it.isWrong() } }
  val skippedQuestions = remember(questions) { questions.filter { it.isSkipped() } }
  val correctQuestions = remember(questions) { questions.filter { it.isCorrect() } }
  val bookmarkedQuestions = remember(questions) { questions.filter { it.isBookmarked } }

  // Full-screen Test Interface
  activeTest?.let { launch ->
    NeetMcqTestScreen(
      questions = launch.questions,
      chapterSummary = launch.chapterSummary,
      timerMode = launch.timerMode,
      countdownTotalSeconds = launch.countdownTotalSeconds,
      initialSession = launch.resumeSession,
      onPauseAndExit = { session ->
        onSavePausedSession(session)
        activeTest = null
      },
      onFinishTest = { result ->
        onSavePausedSession(null)
        onCompleteTest(result)
      },
      onToggleQuestionBookmark = { updated -> onSaveQuestion(updated) },
      onMapQuestionAnswer = { q, ans -> onSaveQuestion(q.copy(correctOption = ans)) },
      onCloseAfterResult = { activeTest = null }
    )
  }

  // Start Test Configuration Dialog
  if (showStartTestDialog) {
    StartTestSetupDialog(
      chapters = chapters,
      questions = questions,
      onStartNow = { selectedQs, summary, mode, countdownSecs ->
        showStartTestDialog = false
        onSavePausedSession(null)
        activeTest = ActiveTestLaunch(
          questions = selectedQs,
          chapterSummary = summary,
          timerMode = mode,
          countdownTotalSeconds = countdownSecs
        )
      },
      onDismiss = { showStartTestDialog = false }
    )
  }

  // Upload Question File & Review Dialog
  importInitialMode?.let { mode ->
    NeetMcqImportDialog(
      chapters = chapters,
      initialMode = mode,
      onImportConfirmed = { imported ->
        onImportQuestions(imported)
        importInitialMode = null
      },
      onDismiss = { importInitialMode = null }
    )
  }

  // Chapter Question Bank Manager
  selectedChapterForEdit?.let { ch ->
    val chQs = remember(questions, ch) {
      questions.filter {
        (it.chapterId != 0L && it.chapterId == ch.id) ||
          it.chapterName.equals(ch.name, ignoreCase = true)
      }
    }
    NeetMcqChapterEditorDialog(
      chapter = ch,
      allChapters = chapters,
      chapterQuestions = chQs,
      onSaveQuestion = onSaveQuestion,
      onDeleteQuestion = onDeleteQuestion,
      onDeleteQuestions = onDeleteQuestions,
      onDismiss = { selectedChapterForEdit = null }
    )
  }

  // Summary Bucket Inspector Dialog (Wrong / Skipped / Correct / Bookmarked)
  selectedBucketModal?.let { bucket ->
    val list = when (bucket) {
      SummaryBucket.WRONG -> wrongQuestions
      SummaryBucket.SKIPPED -> skippedQuestions
      SummaryBucket.CORRECT -> correctQuestions
      SummaryBucket.BOOKMARKED -> bookmarkedQuestions
    }
    StatusBucketDialog(
      bucket = bucket,
      questions = list,
      onRetryBucket = {
        if (list.isNotEmpty()) {
          selectedBucketModal = null
          activeTest = ActiveTestLaunch(
            questions = list,
            chapterSummary = "${bucket.title} Practice",
            timerMode = McqTimerMode.COUNT_UP,
            countdownTotalSeconds = (list.size * 60L)
          )
        }
      },
      onDismiss = { selectedBucketModal = null }
    )
  }

  val filteredChapters = remember(chapters, chapterSubjectFilter, chapterSearch) {
    chapters.filter { ch ->
      (chapterSubjectFilter == "All" || ch.subject.equals(chapterSubjectFilter, ignoreCase = true)) &&
        (chapterSearch.isBlank() || ch.name.contains(chapterSearch, ignoreCase = true))
    }
  }

  val questionsByChapterName = remember(questions) {
    questions.groupBy { it.chapterName.lowercase(Locale.US) }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("neet_questions_list"),
    contentPadding = PaddingValues(bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // ------------------------------------------------------------------------
    // 1. START TEST (TOP OF PAGE)
    // ------------------------------------------------------------------------
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                  Color.Transparent
                )
              )
            )
            .padding(16.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "NEET MCQ Test",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  "${questions.size} questions • +4 Correct • −1 Wrong • 0 Skip",
                  fontSize = 11.5.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Button(
                onClick = { showStartTestDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("start_neet_test_btn")
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Start Test", fontWeight = FontWeight.Bold)
              }
            }

            if (pausedSession != null) {
              val resumedQs = pausedSession.questionIds.mapNotNull { id -> questions.firstOrNull { it.id == id } }
              if (resumedQs.isNotEmpty()) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      activeTest = ActiveTestLaunch(
                        questions = resumedQs,
                        chapterSummary = pausedSession.chapterSummary,
                        timerMode = pausedSession.timerMode,
                        countdownTotalSeconds = pausedSession.countdownTotalSeconds,
                        resumeSession = pausedSession
                      )
                    }
                    .testTag("resume_paused_test_btn")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(
                      "Resume paused test: ${pausedSession.chapterSummary} (${pausedSession.answers.size}/${resumedQs.size})",
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f)
                    )
                    Text(
                      "Resume →",
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // ------------------------------------------------------------------------
    // 2. TEST SUMMARY (BELOW START TEST)
    // ------------------------------------------------------------------------
    item {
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
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { isSummaryExpanded = !isSummaryExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Test Summary",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                "Wrong stays until 2 right tries ≥ 7 days apart",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Icon(
              if (isSummaryExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
              contentDescription = "Toggle summary",
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            SummaryCountTile(SummaryBucket.WRONG, wrongQuestions.size, Icons.Default.ErrorOutline, Modifier.weight(1f)) {
              selectedBucketModal = SummaryBucket.WRONG
            }
            SummaryCountTile(SummaryBucket.SKIPPED, skippedQuestions.size, Icons.Default.RemoveCircleOutline, Modifier.weight(1f)) {
              selectedBucketModal = SummaryBucket.SKIPPED
            }
            SummaryCountTile(SummaryBucket.CORRECT, correctQuestions.size, Icons.Default.CheckCircle, Modifier.weight(1f)) {
              selectedBucketModal = SummaryBucket.CORRECT
            }
            SummaryCountTile(SummaryBucket.BOOKMARKED, bookmarkedQuestions.size, Icons.Default.Bookmark, Modifier.weight(1f)) {
              selectedBucketModal = SummaryBucket.BOOKMARKED
            }
          }

          AnimatedVisibility(visible = isSummaryExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              val chaptersWithQs = remember(questions) {
                questions.groupBy { it.chapterName }
                  .entries
                  .sortedByDescending { it.value.count { q -> q.isWrong() } }
              }
              if (chaptersWithQs.isNotEmpty()) {
                Text(
                  "Chapter-Wise Breakdown",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                chaptersWithQs.take(8).forEach { (chName, list) ->
                  val w = list.count { it.isWrong() }
                  val s = list.count { it.isSkipped() }
                  val c = list.count { it.isCorrect() }
                  val b = list.count { it.isBookmarked }
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Text(
                        chName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                      )
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniBadge("W:$w", RatingWorstBlack)
                        MiniBadge("S:$s", SkippedAmber)
                        MiniBadge("C:$c", RatingBestGreen)
                        MiniBadge("B:$b", MaterialTheme.colorScheme.primary)
                      }
                    }
                  }
                }
              }

              // Previous attempts log
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { isAttemptsExpanded = !isAttemptsExpanded }
                  .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    "Previous Attempts (${attempts.size})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }
                Icon(
                  if (isAttemptsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                  contentDescription = "Toggle attempts",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              if (isAttemptsExpanded) {
                if (attempts.isEmpty()) {
                  Text(
                    "No attempts yet. Start a test above to record scores, timing, and accuracy!",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                } else {
                  attempts.take(6).forEach { att ->
                    AttemptHistoryRow(att = att, onDelete = { onDeleteAttempt(att.id) })
                  }
                }
              }
            }
          }
        }
      }
    }

    // ------------------------------------------------------------------------
    // 3. UPLOAD QUESTION FILE (BELOW TEST SUMMARY)
    // ------------------------------------------------------------------------
    item {
      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                "Upload Question File",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                "Offline OCR • Auto chapter split • Smart diagram crop",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedButton(
              onClick = { importInitialMode = "PDF" },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.primary
              ),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("upload_mcq_pdf_btn")
            ) {
              Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("PDF", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            OutlinedButton(
              onClick = { importInitialMode = "IMAGE" },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.primary
              ),
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("upload_mcq_image_btn")
            ) {
              Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Image(s)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
          }
        }
      }
    }

    // ------------------------------------------------------------------------
    // 4. CHAPTERS LIST (BELOW UPLOAD QUESTION FILE)
    // ------------------------------------------------------------------------
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Chapters Question Bank (${chapters.size})",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
          value = chapterSearch,
          onValueChange = { chapterSearch = it },
          placeholder = { Text("Search chapter...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
          trailingIcon = {
            if (chapterSearch.isNotBlank()) {
              IconButton(onClick = { chapterSearch = "" }) {
                Icon(Icons.Default.Close, contentDescription = "Clear search")
              }
            }
          },
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("All", "Botany", "Zoology", "Physics", "Chemistry").forEach { subj ->
            FilterChip(
              selected = chapterSubjectFilter == subj,
              onClick = { chapterSubjectFilter = subj },
              label = { Text(subj, fontSize = 11.5.sp) },
              shape = RoundedCornerShape(8.dp),
              colors = FilterChipDefaults.filterChipColors(
                containerColor = Color.Transparent,
                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                selectedLabelColor = MaterialTheme.colorScheme.primary
              ),
              border = FilterChipDefaults.filterChipBorder(
                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
              )
            )
          }
        }
      }
    }

    items(filteredChapters, key = { it.id }) { chapter ->
      val list = questionsByChapterName[chapter.name.lowercase(Locale.US)].orEmpty()
      val w = list.count { it.isWrong() }
      val s = list.count { it.isSkipped() }
      val c = list.count { it.isCorrect() }
      val b = list.count { it.isBookmarked }
      val unmapped = list.count { it.isUnmapped() }
      val subjectColor = when (chapter.subject.lowercase(Locale.US)) {
        "botany" -> RatingBestGreen
        "zoology" -> Color(0xFFD97706)
        "physics" -> Color(0xFF2563EB)
        "chemistry" -> Color(0xFF7C3AED)
        else -> MaterialTheme.colorScheme.primary
      }

      Card(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { selectedChapterForEdit = chapter },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              chapter.name,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.5.sp,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              MiniBadge(chapter.subject, subjectColor)
              Text(
                "${list.size} Qs",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically)
              )
              if (w > 0) MiniBadge("W:$w", RatingWorstBlack)
              if (s > 0) MiniBadge("S:$s", SkippedAmber)
              if (c > 0) MiniBadge("C:$c", RatingBestGreen)
              if (b > 0) MiniBadge("B:$b", MaterialTheme.colorScheme.primary)
              if (unmapped > 0) MiniBadge("Key:$unmapped", UnmappedViolet)
            }
          }
          Icon(
            Icons.Default.ChevronRight,
            contentDescription = "Manage ${chapter.name} questions",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
private fun SummaryCountTile(
  bucket: SummaryBucket,
  count: Int,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val accent = bucket.accentColor()
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag("summary_bucket_${bucket.name.lowercase()}"),
    color = accent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    shape = RoundedCornerShape(12.dp)
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
      Text(
        "$count",
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace,
        color = accent
      )
      Text(
        bucket.title,
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun MiniBadge(text: String, color: Color) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = color.copy(alpha = 0.15f)
  ) {
    Text(
      text = text,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      color = color,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
    )
  }
}

@Composable
private fun AttemptHistoryRow(
  att: McqTestAttempt,
  onDelete: () -> Unit
) {
  val dateStr = remember(att.timestamp) {
    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(att.timestamp))
  }
  val mins = att.durationSeconds / 60L
  val secs = att.durationSeconds % 60L
  val timeStr = String.format(Locale.US, "%dm %02ds", mins, secs)

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          "$dateStr • ${att.chapterSummary}",
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(
            "${att.score}/${att.maxScore} marks",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary
          )
          Text("• $timeStr", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text("• ${att.accuracyPercent()}%", fontSize = 11.sp, color = RatingBestGreen)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          MiniBadge("C:${att.correctCount}", RatingBestGreen)
          MiniBadge("W:${att.wrongCount}", RatingWorstBlack)
          MiniBadge("S:${att.skippedCount}", SkippedAmber)
          MiniBadge("B:${att.bookmarkedCount}", MaterialTheme.colorScheme.primary)
        }
      }
      IconButton(onClick = onDelete) {
        Icon(Icons.Default.Delete, contentDescription = "Delete attempt", tint = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun StatusBucketDialog(
  bucket: SummaryBucket,
  questions: List<McqQuestion>,
  onRetryBucket: () -> Unit,
  onDismiss: () -> Unit
) {
  val accent = bucket.accentColor()
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurface,
    title = { Text("${bucket.title} Questions (${questions.size})", fontWeight = FontWeight.Bold) },
    text = {
      if (questions.isEmpty()) {
        Text("No questions in ${bucket.title.lowercase()} yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          questions.take(25).forEach { q ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = accent.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  q.chapterName,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = accent
                )
                Text(q.questionText, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (bucket == SummaryBucket.WRONG) {
                  Text(q.wrongProgressLabel(), fontSize = 10.5.sp, color = RatingWorstBlack.copy(alpha = 0.9f))
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onRetryBucket,
        enabled = questions.isNotEmpty(),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        )
      ) {
        Text("Practice ${bucket.title}")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartTestSetupDialog(
  chapters: List<NeetChapter>,
  questions: List<McqQuestion>,
  onStartNow: (List<McqQuestion>, String, McqTimerMode, Long) -> Unit,
  onDismiss: () -> Unit
) {
  var selectedChapterNames by remember { mutableStateOf<Set<String>>(emptySet()) }
  var scopeMode by remember { mutableStateOf("ALL") } // ALL, WRONG, SKIPPED, BOOKMARKED
  var timerMode by remember { mutableStateOf(McqTimerMode.COUNT_UP) }
  var customMinutesText by remember { mutableStateOf("") }

  val qCountByChapter = remember(questions) {
    questions.groupingBy { it.chapterName.lowercase(Locale.US) }.eachCount()
  }

  val availableChapters = remember(chapters, qCountByChapter) {
    chapters.filter { (qCountByChapter[it.name.lowercase(Locale.US)] ?: 0) > 0 }
  }

  val candidateQuestions = remember(questions, selectedChapterNames, scopeMode) {
    val byChapter = if (selectedChapterNames.isEmpty()) questions
    else questions.filter { it.chapterName in selectedChapterNames }
    when (scopeMode) {
      "WRONG" -> byChapter.filter { it.isWrong() }
      "SKIPPED" -> byChapter.filter { it.isSkipped() }
      "BOOKMARKED" -> byChapter.filter { it.isBookmarked }
      else -> byChapter
    }
  }

  val defaultMinutes = remember(candidateQuestions.size) { candidateQuestions.size.coerceAtLeast(1) }

  val chipColors = FilterChipDefaults.filterChipColors(
    containerColor = Color.Transparent,
    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
    selectedLabelColor = MaterialTheme.colorScheme.primary
  )
  val chipBorder = FilterChipDefaults.filterChipBorder(
    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurface,
    title = { Text("Configure Test", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text("Question Pool", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          listOf("ALL" to "All", "WRONG" to "Wrong", "SKIPPED" to "Skipped", "BOOKMARKED" to "Saved").forEach { (k, label) ->
            FilterChip(
              selected = scopeMode == k,
              onClick = { scopeMode = k },
              label = { Text(label) },
              shape = RoundedCornerShape(8.dp),
              colors = chipColors,
              border = chipBorder
            )
          }
        }

        // Timer mode choice
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Timer Mode", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = timerMode == McqTimerMode.COUNT_UP,
            onClick = { timerMode = McqTimerMode.COUNT_UP },
            label = { Text("Count-Up") },
            shape = RoundedCornerShape(8.dp),
            colors = chipColors,
            border = chipBorder
          )
          FilterChip(
            selected = timerMode == McqTimerMode.COUNTDOWN,
            onClick = { timerMode = McqTimerMode.COUNTDOWN },
            label = { Text("Countdown") },
            shape = RoundedCornerShape(8.dp),
            colors = chipColors,
            border = chipBorder
          )
        }
        if (timerMode == McqTimerMode.COUNTDOWN) {
          OutlinedTextField(
            value = customMinutesText,
            onValueChange = { v -> customMinutesText = v.filter { it.isDigit() } },
            label = { Text("Minutes (default ${defaultMinutes}m = 1m/Q)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Select Chapters", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          TextButton(onClick = {
            selectedChapterNames = if (selectedChapterNames.size == availableChapters.size) {
              emptySet()
            } else {
              availableChapters.map { it.name }.toSet()
            }
          }) {
            Text(if (selectedChapterNames.size == availableChapters.size && availableChapters.isNotEmpty()) "Clear" else "Select All")
          }
        }

        if (availableChapters.isEmpty()) {
          Text(
            "No questions uploaded yet. Upload a PDF or image first, or add a question inside any chapter.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          availableChapters.forEach { ch ->
            val cnt = qCountByChapter[ch.name.lowercase(Locale.US)] ?: 0
            val checked = ch.name in selectedChapterNames
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                  selectedChapterNames = if (checked) selectedChapterNames - ch.name else selectedChapterNames + ch.name
                }
                .padding(vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = {
                  selectedChapterNames = if (it) selectedChapterNames + ch.name else selectedChapterNames - ch.name
                },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
              )
              Text(
                "${ch.name} ($cnt)",
                fontSize = 12.5.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val summary = when {
            selectedChapterNames.isEmpty() && scopeMode == "ALL" -> "All Chapters"
            selectedChapterNames.isEmpty() -> "${scopeMode.lowercase().replaceFirstChar { it.uppercase() }} Questions"
            selectedChapterNames.size == 1 -> selectedChapterNames.first()
            else -> "${selectedChapterNames.size} Chapters"
          }
          val mins = customMinutesText.toLongOrNull()?.coerceAtLeast(1L) ?: defaultMinutes.toLong()
          onStartNow(candidateQuestions, summary, timerMode, mins * 60L)
        },
        enabled = candidateQuestions.isNotEmpty(),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = Modifier.testTag("start_test_now_btn")
      ) {
        Text("Start Now (${candidateQuestions.size})")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
