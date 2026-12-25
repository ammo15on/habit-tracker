package com.example.ui.components

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.HabitTask
import com.example.data.model.NeetChapter
import com.example.data.model.NeetTestScore
import com.example.data.model.NoteEntity
import com.example.ui.SubjectTimeBreakdown
import com.example.util.ChapterWeightage
import com.example.util.DateUtils
import com.example.util.GeneratedPrepPlan
import com.example.util.NeetWeightageKnowledge
import com.example.util.OfflineScheduleOcrParser
import com.example.util.ParsedTestScheduleDraft
import com.example.util.TestPrepScheduleGenerator
import com.example.util.WeightageWindow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

enum class ScheduleInputMode { IMAGE, PDF, TEXT }
private enum class GeneratorStep(val index: Int, val label: String) {
  INPUT(0, "Import"),
  REVIEW(1, "Syllabus"),
  PREVIEW(2, "Schedule")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestPrepScheduleDialog(
  initialMode: ScheduleInputMode?,
  initialWindow: WeightageWindow,
  userChapters: List<NeetChapter>,
  allNotes: List<NoteEntity>,
  testScores: List<NeetTestScore>,
  subjectTimes: List<SubjectTimeBreakdown>,
  existingTasks: List<HabitTask>,
  onApplyPlan: (GeneratedPrepPlan) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val today = remember { DateUtils.today() }

  var step by remember { mutableStateOf(GeneratorStep.INPUT) }
  var rawText by remember { mutableStateOf("") }
  var isScanning by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  var parsedDrafts by remember { mutableStateOf<List<ParsedTestScheduleDraft>>(emptyList()) }
  var selectedDraftIndex by remember { mutableIntStateOf(0) }

  var testName by remember { mutableStateOf("NEET Major Test") }
  var testDate by remember { mutableStateOf(OfflineScheduleOcrParser.addDays(today, 14)) }
  var selectedWindow by remember { mutableStateOf(initialWindow) }
  var selectedChapters by remember { mutableStateOf<Set<ChapterWeightage>>(emptySet()) }
  var chapterSearch by remember { mutableStateOf("") }
  var studyHoursPreset by remember { mutableIntStateOf(1) } // 0: 05:00-21:30, 1: 06:00-22:30, 2: 08:00-23:30

  var generatedPlan by remember { mutableStateOf<GeneratedPrepPlan?>(null) }

  fun proceedToReviewFromText(text: String) {
    val drafts = OfflineScheduleOcrParser.parseScheduleDrafts(text, today)
    parsedDrafts = drafts
    selectedDraftIndex = 0
    val first = drafts.firstOrNull()
    if (first != null) {
      testName = first.testName
      testDate = if (first.testDate >= today) first.testDate else OfflineScheduleOcrParser.addDays(today, 14)
      selectedChapters = first.matchedChapters.toSet()
    }
    step = GeneratorStep.REVIEW
  }

  val imagePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      isScanning = true
      errorMessage = null
      statusMessage = "Running on-device OCR on image..."
      scope.launch {
        val result = OfflineScheduleOcrParser.extractTextFromImageUri(context, uri)
        isScanning = false
        statusMessage = null
        result.onSuccess { text ->
          rawText = text
          proceedToReviewFromText(text)
        }.onFailure { exc ->
          errorMessage = exc.message ?: "Could not read text from image."
        }
      }
    }
  }

  val pdfPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      isScanning = true
      errorMessage = null
      statusMessage = "Reading PDF pages offline with OCR..."
      scope.launch {
        val result = OfflineScheduleOcrParser.extractTextFromPdfUri(context, uri)
        isScanning = false
        statusMessage = null
        result.onSuccess { text ->
          rawText = text
          proceedToReviewFromText(text)
        }.onFailure { exc ->
          errorMessage = exc.message ?: "Could not extract text from PDF."
        }
      }
    }
  }

  var hasLaunchedInitialMode by remember { mutableStateOf(false) }
  LaunchedEffect(initialMode) {
    if (!hasLaunchedInitialMode && initialMode != null) {
      hasLaunchedInitialMode = true
      when (initialMode) {
        ScheduleInputMode.IMAGE -> {
          try {
            imagePicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          } catch (_: Exception) {}
        }
        ScheduleInputMode.PDF -> {
          try {
            pdfPicker.launch(arrayOf("application/pdf"))
          } catch (_: Exception) {}
        }
        ScheduleInputMode.TEXT -> Unit
      }
    }
  }

  val (studyStartMin, studyEndMin) = when (studyHoursPreset) {
    0 -> (5 * 60) to (21 * 60 + 30)
    2 -> (8 * 60) to (23 * 60 + 30)
    else -> (6 * 60) to (22 * 60 + 30)
  }

  fun openDatePicker() {
    val parts = testDate.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
    DatePickerDialog(context, { _, year, month, day ->
      testDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
    }, y, m, d).show()
  }

  val primary = MaterialTheme.colorScheme.primary
  val tertiary = MaterialTheme.colorScheme.tertiary
  val secondary = MaterialTheme.colorScheme.secondary

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .heightIn(max = 700.dp)
        .testTag("test_prep_schedule_dialog"),
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // ── AESTHETIC GRADIENT HEADER + STEPPER ─────────────────────────
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.linearGradient(
                colors = listOf(
                  primary.copy(alpha = 0.14f),
                  tertiary.copy(alpha = 0.08f),
                  MaterialTheme.colorScheme.surface
                ),
                start = Offset(0f, 0f),
                end = Offset(800f, 360f)
              )
            )
            .padding(start = 18.dp, end = 8.dp, top = 16.dp, bottom = 12.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(primary, tertiary))),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                  Text(
                    text = "Test Prep Planner",
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.ExtraBold,
                      letterSpacing = (-0.2).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(
                      Icons.Default.Lock,
                      contentDescription = null,
                      tint = primary,
                      modifier = Modifier.size(11.dp)
                    )
                    Text(
                      text = "Private on-device scheduling • ${selectedWindow.shortLabel} weights",
                      fontSize = 10.5.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
              IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close generator")
              }
            }

            // Connected 3-Step Visual Stepper
            StepProgressBar(
              currentStep = step,
              modifier = Modifier.padding(end = 10.dp)
            )
          }
        }

        Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

        // ── ANIMATED STEP BODY ──────────────────────────────────────────
        AnimatedContent(
          targetState = step,
          transitionSpec = {
            val forward = targetState.index >= initialState.index
            if (forward) {
              (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(200))) togetherWith
                (slideOutHorizontally(tween(200)) { -it / 5 } + fadeOut(tween(150)))
            } else {
              (slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                (slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(150)))
            }
          },
          modifier = Modifier
            .weight(1f, fill = false)
            .fillMaxWidth(),
          label = "scheduleGeneratorStep"
        ) { activeStep ->
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 14.dp)
          ) {
            when (activeStep) {
              // ── STEP 1: INPUT ──────────────────────────────────────────
              GeneratorStep.INPUT -> {
                LazyColumn(
                  modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  item {
                    Text(
                      text = "Drop in a photo, PDF, or syllabus text. We detect test dates and NEET chapters offline and map them into your open 24h slots.",
                      style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }

                  item {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      ImportDropCard(
                        title = "Scan Photo",
                        subtitle = "Gallery or shot",
                        icon = Icons.Default.Image,
                        accent = primary,
                        enabled = !isScanning,
                        onClick = {
                          imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                          )
                        },
                        modifier = Modifier
                          .weight(1f)
                          .testTag("gen_pick_image")
                      )
                      ImportDropCard(
                        title = "Import PDF",
                        subtitle = "Up to 6 pages",
                        icon = Icons.Default.Description,
                        accent = tertiary,
                        enabled = !isScanning,
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier
                          .weight(1f)
                          .testTag("gen_pick_pdf")
                      )
                    }
                  }

                  if (isScanning) {
                    item {
                      Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = primary.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                      ) {
                        Row(
                          modifier = Modifier.padding(14.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                          CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.4.dp,
                            color = primary
                          )
                          Text(
                            text = statusMessage ?: "Scanning offline...",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = primary
                          )
                        }
                      }
                    }
                  }

                  if (!errorMessage.isNullOrBlank()) {
                    item {
                      Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                      ) {
                        Text(
                          text = errorMessage.orEmpty(),
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.error,
                          modifier = Modifier.padding(12.dp)
                        )
                      }
                    }
                  }

                  item {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Divider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                      )
                      Text(
                        text = "OR PASTE SYLLABUS TEXT",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                      )
                      Divider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                      )
                    }
                  }

                  item {
                    OutlinedTextField(
                      value = rawText,
                      onValueChange = { rawText = it },
                      placeholder = {
                        Text(
                          "Major Test 4 - 12 Jan 2027\nPhysics: Current Electricity, Ray Optics\nChemistry: Chemical Bonding, Electrochemistry\nBiology: Molecular Basis of Inheritance, Biomolecules",
                          fontSize = 11.5.sp,
                          lineHeight = 16.sp,
                          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                      },
                      minLines = 5,
                      maxLines = 8,
                      colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                      ),
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gen_text_input"),
                      shape = RoundedCornerShape(16.dp)
                    )
                  }

                  item {
                    Surface(
                      onClick = {
                        rawText = "Part Test 1 - ${OfflineScheduleOcrParser.addDays(today, 10)}\nPhysics: Current Electricity, Semiconductor Electronics, Magnetism and Matter\nChemistry: Chemical Bonding, Coordination Compounds, Redox Reactions\nBotany: Molecular Basis of Inheritance, The Living World\nZoology: Biotechnology: Principles and Processes, Biomolecules"
                      },
                      shape = RoundedCornerShape(50),
                      color = secondary.copy(alpha = 0.12f),
                      border = BorderStroke(1.dp, secondary.copy(alpha = 0.25f))
                    ) {
                      Row(
                        modifier = Modifier
                          .defaultMinSize(minHeight = 40.dp)
                          .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                      ) {
                        Icon(
                          Icons.Default.EditNote,
                          contentDescription = null,
                          tint = secondary,
                          modifier = Modifier.size(16.dp)
                        )
                        Text(
                          "Try sample syllabus",
                          fontSize = 11.5.sp,
                          fontWeight = FontWeight.SemiBold,
                          color = secondary
                        )
                      }
                    }
                  }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                  ) {
                    Text("Cancel")
                  }
                  Button(
                    onClick = { proceedToReviewFromText(rawText) },
                    enabled = rawText.isNotBlank() && !isScanning,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 18.dp),
                    modifier = Modifier
                      .weight(1f)
                      .defaultMinSize(minHeight = 48.dp)
                      .testTag("gen_parse_continue")
                  ) {
                    Text("Analyze Syllabus", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                      Icons.Default.ArrowForward,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }

              // ── STEP 2: REVIEW & CONFIGURE ─────────────────────────────
              GeneratorStep.REVIEW -> {
                val filteredCatalog = remember(chapterSearch, selectedWindow) {
                  val q = chapterSearch.trim().lowercase(Locale.ROOT)
                  if (q.isBlank()) {
                    NeetWeightageKnowledge.ALL_CHAPTERS.sortedByDescending { it.avgQuestions(selectedWindow) }
                  } else {
                    NeetWeightageKnowledge.ALL_CHAPTERS.filter {
                      it.chapterName.lowercase(Locale.ROOT).contains(q) ||
                        it.subject.lowercase(Locale.ROOT).contains(q)
                    }
                  }
                }

                LazyColumn(
                  modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  if (parsedDrafts.size > 1) {
                    item {
                      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                          text = "DETECTED ${parsedDrafts.size} TESTS",
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold,
                          letterSpacing = 0.7.sp,
                          color = primary
                        )
                        FlowRow(
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                          parsedDrafts.forEachIndexed { idx, draft ->
                            val selected = idx == selectedDraftIndex
                            Surface(
                              onClick = {
                                selectedDraftIndex = idx
                                testName = draft.testName
                                testDate = if (draft.testDate >= today) draft.testDate else OfflineScheduleOcrParser.addDays(today, 14)
                                selectedChapters = draft.matchedChapters.toSet()
                              },
                              shape = RoundedCornerShape(50),
                              color = if (selected) primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                              Text(
                                text = "${draft.testName.take(16)} • ${draft.testDate.takeLast(5)}",
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                              )
                            }
                          }
                        }
                      }
                    }
                  }

                  // Elevated config card grouping event name, date, weightage window, study hours
                  item {
                    Surface(
                      shape = RoundedCornerShape(18.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                      ) {
                        OutlinedTextField(
                          value = testName,
                          onValueChange = { testName = it },
                          label = { Text("Event / Test Name") },
                          singleLine = true,
                          colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                          ),
                          modifier = Modifier.fillMaxWidth(),
                          shape = RoundedCornerShape(12.dp)
                        )

                        // Test Date picker row
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                          Text(
                            text = "TEST DATE",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                          )
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                          ) {
                            Surface(
                              onClick = { openDatePicker() },
                              shape = RoundedCornerShape(12.dp),
                              color = MaterialTheme.colorScheme.surface,
                              border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                              modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                            ) {
                              Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                              ) {
                                Icon(
                                  Icons.Default.CalendarMonth,
                                  contentDescription = null,
                                  tint = primary,
                                  modifier = Modifier.size(16.dp)
                                )
                                Text(
                                  text = DateUtils.formatShortDate(testDate),
                                  fontSize = 12.sp,
                                  fontWeight = FontWeight.Bold,
                                  color = MaterialTheme.colorScheme.onSurface
                                )
                              }
                            }
                            listOf(7 to "+7d", 14 to "+14d", 30 to "+30d").forEach { (days, lbl) ->
                              val selected = testDate == OfflineScheduleOcrParser.addDays(today, days)
                              Surface(
                                onClick = { testDate = OfflineScheduleOcrParser.addDays(today, days) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                  1.dp,
                                  if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                              ) {
                                Box(
                                  modifier = Modifier.padding(horizontal = 10.dp),
                                  contentAlignment = Alignment.Center
                                ) {
                                  Text(
                                    lbl,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                  )
                                }
                              }
                            }
                          }
                        }

                        // Weightage Window segmented pill bar
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                          Text(
                            text = "HISTORICAL WEIGHTAGE WINDOW",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                          )
                          Row(
                            modifier = Modifier
                              .fillMaxWidth()
                              .clip(RoundedCornerShape(12.dp))
                              .background(MaterialTheme.colorScheme.surface)
                              .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                              .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                          ) {
                            WeightageWindow.values().forEach { w ->
                              val selected = selectedWindow == w
                              Box(
                                modifier = Modifier
                                  .weight(1f)
                                  .defaultMinSize(minHeight = 36.dp)
                                  .clip(RoundedCornerShape(9.dp))
                                  .background(if (selected) primary else Color.Transparent)
                                  .clickable { selectedWindow = w },
                                contentAlignment = Alignment.Center
                              ) {
                                Text(
                                  w.shortLabel,
                                  fontSize = 11.5.sp,
                                  fontWeight = FontWeight.Bold,
                                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                              }
                            }
                          }
                        }

                        // Daily Open-Slot Preset cards
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                          Text(
                            text = "DAILY 24H OPEN-SLOT WINDOW",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                          )
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                          ) {
                            listOf(
                              Triple(0, "Early Bird", "05:00–21:30"),
                              Triple(1, "Balanced", "06:00–22:30"),
                              Triple(2, "Night Owl", "08:00–23:30")
                            ).forEach { (id, title, hours) ->
                              val selected = studyHoursPreset == id
                              Surface(
                                onClick = { studyHoursPreset = id },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                  1.dp,
                                  if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.weight(1f)
                              ) {
                                Column(
                                  modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                  horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                  Text(
                                    title,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) primary else MaterialTheme.colorScheme.onSurface
                                  )
                                  Text(
                                    hours,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                  )
                                }
                              }
                            }
                          }
                        }
                      }
                    }
                  }

                  // Subtle open-slot preservation callout
                  item {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tertiary.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = tertiary,
                        modifier = Modifier.size(15.dp)
                      )
                      Text(
                        text = "Existing tasks stay untouched; new blocks fill only open slots.",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }

                  // Syllabus section header + search
                  item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                          Text(
                            text = "Syllabus Chapters",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                          )
                          Surface(
                            shape = RoundedCornerShape(50),
                            color = primary.copy(alpha = 0.14f)
                          ) {
                            Text(
                              text = "${selectedChapters.size}",
                              fontSize = 10.5.sp,
                              fontWeight = FontWeight.ExtraBold,
                              color = primary,
                              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                          }
                        }
                        if (selectedChapters.isNotEmpty()) {
                          TextButton(onClick = { selectedChapters = emptySet() }) {
                            Text("Clear all", fontSize = 11.5.sp)
                          }
                        }
                      }
                      OutlinedTextField(
                        value = chapterSearch,
                        onValueChange = { chapterSearch = it },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp)) },
                        placeholder = { Text("Search Physics, Chemistry, Biology...", fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                          focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                      )
                    }
                  }

                  // Aesthetic chapter cards with colored left priority rail
                  items(filteredCatalog, key = { "${it.subject}:${it.chapterName}" }) { ch ->
                    val isSelected = selectedChapters.contains(ch)
                    val pr = ch.priority(selectedWindow)
                    val pColor = Color(pr.badgeHex)
                    Surface(
                      onClick = {
                        selectedChapters = if (isSelected) selectedChapters - ch else selectedChapters + ch
                      },
                      shape = RoundedCornerShape(14.dp),
                      color = if (isSelected) pColor.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
                      border = BorderStroke(
                        1.dp,
                        if (isSelected) pColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                      ),
                      modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                    ) {
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Box(
                          modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                            .background(if (isSelected) pColor else pColor.copy(alpha = 0.35f))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                          modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                          verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                          Text(
                            ch.chapterName,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                          ) {
                            Text(
                              ch.subject,
                              fontSize = 10.sp,
                              color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("•", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            Text(
                              "~${ch.avgMarks(selectedWindow)} marks",
                              fontSize = 10.sp,
                              fontWeight = FontWeight.SemiBold,
                              color = pColor
                            )
                            Surface(
                              shape = RoundedCornerShape(4.dp),
                              color = pColor.copy(alpha = 0.14f)
                            ) {
                              Text(
                                pr.label,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = pColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                              )
                            }
                          }
                        }
                        Box(
                          modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) pColor else Color.Transparent)
                            .border(
                              1.5.dp,
                              if (isSelected) pColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                              CircleShape
                            ),
                          contentAlignment = Alignment.Center
                        ) {
                          if (isSelected) {
                            Icon(
                              Icons.Default.Check,
                              contentDescription = "Selected",
                              tint = Color.White,
                              modifier = Modifier.size(13.dp)
                            )
                          }
                        }
                      }
                    }
                  }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  TextButton(
                    onClick = { step = GeneratorStep.INPUT },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                  ) {
                    Text("Back")
                  }
                  Button(
                    onClick = {
                      val plan = TestPrepScheduleGenerator.generatePlan(
                        testName = testName.trim(),
                        startDate = today,
                        testDate = testDate,
                        syllabusChapters = selectedChapters.toList(),
                        window = selectedWindow,
                        userChapters = userChapters,
                        allNotes = allNotes,
                        testScores = testScores,
                        subjectTimes = subjectTimes,
                        existingTasks = existingTasks,
                        studyStartMinutes = studyStartMin,
                        studyEndMinutes = studyEndMin
                      )
                      generatedPlan = plan
                      step = GeneratorStep.PREVIEW
                    },
                    enabled = selectedChapters.isNotEmpty() && testName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 18.dp),
                    modifier = Modifier
                      .weight(1f)
                      .defaultMinSize(minHeight = 48.dp)
                      .testTag("gen_build_plan")
                  ) {
                    Text("Generate 24h Plan", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                      Icons.Default.ArrowForward,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }

              // ── STEP 3: PREVIEW & APPLY ────────────────────────────────
              GeneratorStep.PREVIEW -> {
                val plan = generatedPlan
                if (plan != null) {
                  val groupedByDate = remember(plan) { plan.blocks.groupBy { it.date } }
                  LazyColumn(
                    modifier = Modifier
                      .weight(1f, fill = false)
                      .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    // Dashboard KPI Metric Strip
                    item {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        PreviewMetricChip("Days", "${plan.daysCount}", primary, Modifier.weight(1f))
                        PreviewMetricChip("Tasks", "${plan.blocks.size}", tertiary, Modifier.weight(1f))
                        PreviewMetricChip("High", "${plan.highPriorityCount}", Color(0xFFDC2626), Modifier.weight(1f))
                        PreviewMetricChip("Covered", "${plan.coveredSyllabusChapters}/${plan.totalSyllabusChapters}", Color(0xFF059669), Modifier.weight(1f))
                      }
                    }

                    if (plan.unscheduledOverflowCount > 0) {
                      item {
                        Surface(
                          shape = RoundedCornerShape(12.dp),
                          color = Color(0xFFD97706).copy(alpha = 0.11f),
                          border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.35f)),
                          modifier = Modifier.fillMaxWidth()
                        ) {
                          Text(
                            text = "${plan.unscheduledOverflowCount} extra revision block(s) didn't fit inside your chosen window. You can widen the date or drag blocks on the 24h timeline.",
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp,
                            color = Color(0xFFB45309),
                            modifier = Modifier.padding(10.dp)
                          )
                        }
                      }
                    }

                    groupedByDate.forEach { (date, blocks) ->
                      item(key = "hdr_$date") {
                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                          ) {
                            Box(
                              modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(primary)
                            )
                            Text(
                              text = DateUtils.formatFullDate(date),
                              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                              color = MaterialTheme.colorScheme.onSurface
                            )
                          }
                          Surface(
                            shape = RoundedCornerShape(50),
                            color = primary.copy(alpha = 0.11f)
                          ) {
                            Text(
                              text = "${blocks.size} blocks",
                              fontSize = 9.5.sp,
                              fontWeight = FontWeight.Bold,
                              color = primary,
                              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                          }
                        }
                      }
                      items(blocks, key = { "${it.date}_${it.startMinutes}_${it.title}" }) { b ->
                        val pColor = Color(b.priority.badgeHex)
                        Surface(
                          shape = RoundedCornerShape(14.dp),
                          color = MaterialTheme.colorScheme.surface,
                          tonalElevation = 1.dp,
                          border = BorderStroke(1.dp, pColor.copy(alpha = 0.25f)),
                          modifier = Modifier.fillMaxWidth()
                        ) {
                          Row(
                            modifier = Modifier
                              .fillMaxWidth()
                              .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                          ) {
                            Box(
                              modifier = Modifier
                                .width(5.dp)
                                .height(56.dp)
                                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                .background(pColor)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                              modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 10.dp),
                              verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                              Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                              ) {
                                Surface(
                                  shape = RoundedCornerShape(6.dp),
                                  color = pColor.copy(alpha = 0.12f)
                                ) {
                                  Text(
                                    text = "${TestPrepScheduleGenerator.formatMinutesShort(b.startMinutes)} – ${TestPrepScheduleGenerator.formatMinutesShort(b.startMinutes + b.durationMinutes)}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = pColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                  )
                                }
                                Text(
                                  text = b.priority.label.uppercase(Locale.ROOT),
                                  fontSize = 8.5.sp,
                                  fontWeight = FontWeight.ExtraBold,
                                  letterSpacing = 0.5.sp,
                                  color = pColor
                                )
                              }
                              Text(
                                text = b.title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                  fontWeight = FontWeight.Bold,
                                  fontSize = 12.5.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                              )
                              Text(
                                text = b.reason,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                              )
                            }
                          }
                        }
                      }
                    }
                  }

                  Spacer(modifier = Modifier.height(14.dp))

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    TextButton(
                      onClick = { step = GeneratorStep.REVIEW },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                      Text("Edit")
                    }
                    Button(
                      onClick = {
                        onApplyPlan(plan)
                        onDismiss()
                      },
                      shape = RoundedCornerShape(14.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = primary),
                      contentPadding = PaddingValues(vertical = 13.dp, horizontal = 18.dp),
                      modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("gen_apply_plan")
                    ) {
                      Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Save Event & Tasks", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StepProgressBar(
  currentStep: GeneratorStep,
  modifier: Modifier = Modifier
) {
  val primary = MaterialTheme.colorScheme.primary
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically
  ) {
    GeneratorStep.values().forEachIndexed { idx, s ->
      val isCompleted = s.index < currentStep.index
      val isActive = s.index == currentStep.index
      val dotBg by animateColorAsState(
        targetValue = when {
          isActive || isCompleted -> primary
          else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(220),
        label = "stepDotBg_${s.name}"
      )
      val textColor = when {
        isActive -> primary
        isCompleted -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
      ) {
        Box(
          modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(dotBg),
          contentAlignment = Alignment.Center
        ) {
          if (isCompleted) {
            Icon(
              Icons.Default.Check,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(12.dp)
            )
          } else {
            Text(
              text = "${s.index + 1}",
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Text(
          text = s.label,
          fontSize = 11.sp,
          fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
          color = textColor
        )
      }
      if (idx < GeneratorStep.values().lastIndex) {
        Box(
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = 8.dp)
            .height(2.dp)
            .clip(CircleShape)
            .background(
              if (s.index < currentStep.index) primary.copy(alpha = 0.75f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        )
      }
    }
  }
}

@Composable
private fun ImportDropCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(18.dp),
    color = accent.copy(alpha = 0.08f),
    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.28f)),
    modifier = modifier.defaultMinSize(minHeight = 96.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accent,
          modifier = Modifier.size(21.dp)
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = title,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = subtitle,
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun PreviewMetricChip(
  label: String,
  value: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = color.copy(alpha = 0.09f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.22f))
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Box(
          modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
        )
        Text(
          text = label.uppercase(Locale.ROOT),
          fontSize = 8.5.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.4.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Text(
        text = value,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold,
        color = color
      )
    }
  }
}
