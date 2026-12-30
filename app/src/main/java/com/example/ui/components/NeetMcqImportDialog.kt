package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.McqQuestion
import com.example.data.model.NeetChapter
import com.example.ui.theme.RatingBestGreen
import com.example.ui.theme.RatingWorstBlack
import com.example.util.ExtractedMcqDraft
import com.example.util.McqDiagramStorage
import com.example.util.OfflineMcqParser
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeetMcqImportDialog(
  chapters: List<NeetChapter>,
  initialMode: String = "", // "PDF", "IMAGE", or ""
  onImportConfirmed: (List<McqQuestion>) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var answerKeyText by remember { mutableStateOf("") }
  var isManualChapterMode by remember { mutableStateOf(false) }
  var selectedManualChapter by remember { mutableStateOf<NeetChapter?>(null) }
  var showManualChapterPicker by remember { mutableStateOf(false) }

  var isProcessing by remember { mutableStateOf(false) }
  var progressFrac by remember { mutableFloatStateOf(0f) }
  var progressLabel by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  var drafts by remember { mutableStateOf<List<ExtractedMcqDraft>>(emptyList()) }
  var didRunExtraction by remember { mutableStateOf(false) }
  var extractionStats by remember { mutableStateOf("") }
  var detectedDocChapter by remember { mutableStateOf<String?>(null) }

  var draftForChapterChange by remember { mutableStateOf<ExtractedMcqDraft?>(null) }
  var showChangeAllChapterPicker by remember { mutableStateOf(false) }

  var cropTargetDraft by remember { mutableStateOf<ExtractedMcqDraft?>(null) }
  var cropSourcePath by remember { mutableStateOf<String?>(null) }
  var diagramReplaceDraftId by remember { mutableStateOf<String?>(null) }
  var zoomPath by remember { mutableStateOf<String?>(null) }

  val activeManualChapter = if (isManualChapterMode) selectedManualChapter else null
  val canStartExtraction = !isProcessing && (!isManualChapterMode || selectedManualChapter != null)

  val chapterBreakdown = remember(drafts) {
    drafts.groupingBy { it.chapterName }.eachCount().entries.sortedByDescending { it.value }
  }

  fun formatStats(importedSize: Int, answersMapped: Int, diagramsDetected: Int, tablesDetected: Int): String {
    val parts = mutableListOf("$importedSize Qs", "$answersMapped mapped")
    if (diagramsDetected > 0) parts.add("$diagramsDetected diagram${if (diagramsDetected == 1) "" else "s"}")
    if (tablesDetected > 0) parts.add("$tablesDetected table${if (tablesDetected == 1) "" else "s"}")
    return parts.joinToString(" • ")
  }

  val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isProcessing = true
        errorMsg = null
        progressLabel = "Opening PDF..."
        progressFrac = 0.05f
        val res = OfflineMcqParser.extractFromPdfUri(
          context = context,
          pdfUri = uri,
          chapters = chapters,
          externalAnswerKeyText = answerKeyText,
          manualChapter = activeManualChapter,
          onProgress = { cur, total, label ->
            progressFrac = if (total > 0) cur.toFloat() / total.toFloat() else 0.5f
            progressLabel = label
          }
        )
        isProcessing = false
        didRunExtraction = true
        res.onSuccess { imported ->
          drafts = imported.drafts
          detectedDocChapter = imported.detectedDocumentChapter
          extractionStats = formatStats(
            imported.drafts.size,
            imported.answersMapped,
            imported.diagramsDetected,
            imported.tablesDetected
          )
          if (imported.drafts.isEmpty()) {
            errorMsg = "No numbered MCQs detected. Check that questions look like '1.' or 'Q.1' with a./b./c./d. or (A)/(B)/(C)/(D) options."
          }
        }.onFailure { err ->
          errorMsg = err.message ?: "Failed to read PDF."
        }
      }
    }
  }

  val imagePicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)
  ) { uris: List<Uri> ->
    if (uris.isNotEmpty()) {
      scope.launch {
        isProcessing = true
        errorMsg = null
        progressLabel = "Preparing ${uris.size} image(s)..."
        progressFrac = 0.1f
        val res = OfflineMcqParser.extractFromImageUris(
          context = context,
          uris = uris,
          chapters = chapters,
          externalAnswerKeyText = answerKeyText,
          manualChapter = activeManualChapter,
          onProgress = { cur, total, label ->
            progressFrac = if (total > 0) cur.toFloat() / total.toFloat() else 0.5f
            progressLabel = label
          }
        )
        isProcessing = false
        didRunExtraction = true
        res.onSuccess { imported ->
          drafts = imported.drafts
          detectedDocChapter = imported.detectedDocumentChapter
          extractionStats = formatStats(
            imported.drafts.size,
            imported.answersMapped,
            imported.diagramsDetected,
            imported.tablesDetected
          )
          if (imported.drafts.isEmpty()) {
            errorMsg = "No readable MCQs detected in the selected images."
          }
        }.onFailure { err ->
          errorMsg = err.message ?: "Failed to scan images."
        }
      }
    }
  }

  val answerKeyPdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) {
      scope.launch {
        isProcessing = true
        progressLabel = "Reading answer key PDF..."
        val res = OfflineMcqParser.extractAnswerKeyFromDocument(context, uri, isPdf = true)
        isProcessing = false
        res.onSuccess { keyMap ->
          if (keyMap.isNotEmpty()) {
            answerKeyText = keyMap.toSortedMap().entries.joinToString(", ") { "${it.key}-${it.value}" }
            if (drafts.isNotEmpty()) {
              drafts = drafts.map { d -> keyMap[d.questionNumber]?.let { d.copy(correctOption = it) } ?: d }
            }
          } else {
            errorMsg = "Could not find answer pairs in that PDF."
          }
        }.onFailure { errorMsg = it.message ?: "Answer key import failed." }
      }
    }
  }

  val answerKeyImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      scope.launch {
        isProcessing = true
        progressLabel = "Reading answer key image..."
        val res = OfflineMcqParser.extractAnswerKeyFromDocument(context, uri, isPdf = false)
        isProcessing = false
        res.onSuccess { keyMap ->
          if (keyMap.isNotEmpty()) {
            answerKeyText = keyMap.toSortedMap().entries.joinToString(", ") { "${it.key}-${it.value}" }
            if (drafts.isNotEmpty()) {
              drafts = drafts.map { d -> keyMap[d.questionNumber]?.let { d.copy(correctOption = it) } ?: d }
            }
          } else {
            errorMsg = "Could not find answer pairs in that image."
          }
        }.onFailure { errorMsg = it.message ?: "Answer key scan failed." }
      }
    }
  }

  val replaceDiagramPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    val targetId = diagramReplaceDraftId
    diagramReplaceDraftId = null
    if (uri != null && targetId != null) {
      val path = McqDiagramStorage.copyUriToInternal(context, uri)
      if (path != null) {
        val target = drafts.firstOrNull { it.tempId == targetId }
        if (target != null) {
          cropTargetDraft = target.copy(
            suggestedCropLeft = 0.04f,
            suggestedCropTop = 0.04f,
            suggestedCropRight = 0.96f,
            suggestedCropBottom = 0.96f
          )
          cropSourcePath = path
        }
      }
    }
  }

  if (showManualChapterPicker) {
    SearchableChapterPickerDialog(
      title = "Select Target Chapter",
      chapters = chapters,
      selectedChapterId = selectedManualChapter?.id,
      onSelect = { ch ->
        selectedManualChapter = ch
        isManualChapterMode = true
        showManualChapterPicker = false
      },
      onDismiss = { showManualChapterPicker = false }
    )
  }

  if (showChangeAllChapterPicker) {
    SearchableChapterPickerDialog(
      title = "Assign All ${drafts.size} Questions to Chapter",
      chapters = chapters,
      selectedChapterId = drafts.firstOrNull()?.chapterId,
      onSelect = { ch ->
        drafts = drafts.map {
          it.copy(
            chapterId = ch.id,
            chapterName = ch.name,
            subject = ch.subject,
            chapterMatchSource = "MANUAL"
          )
        }
        detectedDocChapter = ch.name
        showChangeAllChapterPicker = false
      },
      onDismiss = { showChangeAllChapterPicker = false }
    )
  }

  draftForChapterChange?.let { target ->
    SearchableChapterPickerDialog(
      title = "Move Q${target.questionNumber} to Chapter",
      chapters = chapters,
      selectedChapterId = target.chapterId,
      onSelect = { ch ->
        drafts = drafts.map {
          if (it.tempId == target.tempId) it.copy(
            chapterId = ch.id,
            chapterName = ch.name,
            subject = ch.subject,
            chapterMatchSource = "MANUAL"
          ) else it
        }
        draftForChapterChange = null
      },
      onDismiss = { draftForChapterChange = null }
    )
  }

  cropTargetDraft?.let { target ->
    val src = cropSourcePath
    if (!src.isNullOrBlank()) {
      NeetDiagramCropDialog(
        sourceImagePath = src,
        initialLeft = target.suggestedCropLeft,
        initialTop = target.suggestedCropTop,
        initialRight = target.suggestedCropRight,
        initialBottom = target.suggestedCropBottom,
        onCropped = { croppedPath ->
          drafts = drafts.map { if (it.tempId == target.tempId) it.copy(diagramPath = croppedPath) else it }
          cropTargetDraft = null
          cropSourcePath = null
        },
        onDismiss = {
          cropTargetDraft = null
          cropSourcePath = null
        }
      )
    }
  }

  zoomPath?.let { path ->
    NeetDiagramZoomDialog(diagramPath = path, onDismiss = { zoomPath = null })
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      color = MaterialTheme.colorScheme.background
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (didRunExtraction && drafts.isNotEmpty()) "Review Extracted MCQs" else "Upload Question File",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = if (extractionStats.isNotBlank()) extractionStats else "Offline OCR • Column-accurate crop • Chapter segregation",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("mcq_import_close_btn")) {
            Icon(Icons.Default.Close, contentDescription = "Close import dialog")
          }
        }

        if (isProcessing) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            LinearProgressIndicator(
              progress = progressFrac.coerceIn(0.05f, 1f),
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
            )
            Text(progressLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
          }
        }

        errorMsg?.let { msg ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFEF4444).copy(alpha = 0.14f)
          ) {
            Text(
              text = msg,
              color = Color(0xFFFCA5A5),
              fontSize = 12.sp,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        if (!didRunExtraction || drafts.isEmpty()) {
          // Step 1: Choose Chapter Segregation + Pick PDF/Images + Optional Answer Key
          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            // Chapter Segregation Mode Card
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = Color.Transparent),
              elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    "Chapter Segregation",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                  )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  FilterChip(
                    selected = !isManualChapterMode,
                    onClick = { isManualChapterMode = false },
                    leadingIcon = {
                      Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Auto-Detect Chapters") },
                    shape = RoundedCornerShape(10.dp),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = Color.Transparent,
                      selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                      selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                      selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.testTag("mcq_mode_auto_chip")
                  )
                  FilterChip(
                    selected = isManualChapterMode,
                    onClick = {
                      isManualChapterMode = true
                      if (selectedManualChapter == null) showManualChapterPicker = true
                    },
                    label = { Text("Select Chapter Manually") },
                    shape = RoundedCornerShape(10.dp),
                    colors = FilterChipDefaults.filterChipColors(
                      containerColor = Color.Transparent,
                      selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                      selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                      borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                      selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.testTag("mcq_mode_manual_chip")
                  )
                }
                if (isManualChapterMode) {
                  OutlinedButton(
                    onClick = { showManualChapterPicker = true },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .testTag("mcq_select_manual_chapter_btn")
                  ) {
                    Text(
                      text = selectedManualChapter?.let { "${it.subject}: ${it.name} ▾" } ?: "Tap to choose chapter ▾",
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                } else {
                  Text(
                    "Automatically locks single-chapter PDFs by their title header and segregates mixed papers per question.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              ImportSourceTile(
                icon = Icons.Default.PictureAsPdf,
                title = "Import PDF",
                subtitle = "Question paper + key",
                accent = MaterialTheme.colorScheme.primary,
                enabled = canStartExtraction,
                modifier = Modifier
                  .weight(1f)
                  .testTag("mcq_pick_pdf_btn"),
                onClick = { pdfPicker.launch(arrayOf("application/pdf")) }
              )
              ImportSourceTile(
                icon = Icons.Default.Image,
                title = "Import Images",
                subtitle = "Up to 15 photos",
                accent = MaterialTheme.colorScheme.primary,
                enabled = canStartExtraction,
                modifier = Modifier
                  .weight(1f)
                  .testTag("mcq_pick_images_btn"),
                onClick = {
                  imagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
              )
            }

            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = Color.Transparent),
              elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    "Optional Answer Key",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                  )
                }
                Text(
                  "Attach a separate answer key or paste pairs like \"1-A, 2-C, 3-B\". Keys inside the PDF (including multi-column Answer Key tables) are mapped automatically.",
                  fontSize = 11.5.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = { answerKeyPdfPicker.launch(arrayOf("application/pdf")) },
                    enabled = !isProcessing,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Key PDF", fontSize = 12.sp)
                  }
                  OutlinedButton(
                    onClick = {
                      answerKeyImgPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    enabled = !isProcessing,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Key Image", fontSize = 12.sp)
                  }
                }
                OutlinedTextField(
                  value = answerKeyText,
                  onValueChange = { answerKeyText = it },
                  label = { Text("Paste answer key (e.g. 1-A, 2-C, 3-D)") },
                  minLines = 2,
                  maxLines = 4,
                  shape = RoundedCornerShape(12.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mcq_answer_key_input")
                )
              }
            }

            if (isManualChapterMode && selectedManualChapter == null) {
              Text(
                "Please select a target chapter above before importing.",
                fontSize = 12.sp,
                color = Color(0xFFF59E0B)
              )
            } else if (initialMode == "PDF") {
              Text(
                "Tap \"Import PDF\" above to select your question paper PDF.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
              )
            } else if (initialMode == "IMAGE") {
              Text(
                "Tap \"Import Images\" above to select your question photos or screenshots.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        } else {
          // Step 2: Review Segregation Summary + Extracted Drafts
          val unmappedCount = drafts.count { it.correctOption.isNullOrBlank() }

          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 4.dp)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isManualChapterMode && selectedManualChapter != null) {
                      "Manual target: ${selectedManualChapter!!.name}"
                    } else if (!detectedDocChapter.isNullOrBlank()) {
                      "Segregated to: $detectedDocChapter"
                    } else {
                      "Segregated across ${chapterBreakdown.size} chapter${if (chapterBreakdown.size == 1) "" else "s"}"
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${drafts.size} ready • $unmappedCount unmapped",
                    fontSize = 11.5.sp,
                    color = if (unmappedCount > 0) Color(0xFFF59E0B) else RatingBestGreen,
                    fontWeight = FontWeight.SemiBold
                  )
                }
                TextButton(
                  onClick = { showChangeAllChapterPicker = true },
                  modifier = Modifier.testTag("mcq_change_all_chapter_btn")
                ) {
                  Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                  Text(" Change All", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                chapterBreakdown.forEach { (chName, count) ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                  ) {
                    Text(
                      text = "$chName: $count",
                      fontSize = 11.sp,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                  }
                }
              }
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.End
          ) {
            TextButton(onClick = {
              didRunExtraction = false
              drafts = emptyList()
              detectedDocChapter = null
              extractionStats = ""
            }) {
              Text("Scan Again")
            }
          }

          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            items(drafts, key = { it.tempId }) { draft ->
              ExtractedDraftCard(
                draft = draft,
                onChangeChapter = { draftForChapterChange = draft },
                onSelectAnswer = { ans ->
                  drafts = drafts.map { if (it.tempId == draft.tempId) it.copy(correctOption = ans) else it }
                },
                onRecropDiagram = {
                  val src = draft.sourcePagePath ?: draft.diagramPath
                  if (!src.isNullOrBlank()) {
                    cropTargetDraft = draft
                    cropSourcePath = src
                  } else {
                    diagramReplaceDraftId = draft.tempId
                    replaceDiagramPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                },
                onReplaceDiagram = {
                  diagramReplaceDraftId = draft.tempId
                  replaceDiagramPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                onRemoveDiagram = {
                  McqDiagramStorage.deleteFileQuietly(draft.diagramPath)
                  drafts = drafts.map { if (it.tempId == draft.tempId) it.copy(diagramPath = null, visualKind = "NONE") else it }
                },
                onZoomDiagram = { path -> zoomPath = path },
                onToggleWholePage = {
                  drafts = drafts.map {
                    if (it.tempId == draft.tempId) it.copy(showWholePage = !it.showWholePage) else it
                  }
                },
                onDelete = {
                  McqDiagramStorage.deleteFileQuietly(draft.diagramPath)
                  drafts = drafts.filterNot { it.tempId == draft.tempId }
                }
              )
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
          }

          Surface(
            tonalElevation = 0.dp,
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Button(
              onClick = {
                val questions = drafts.map { d ->
                  McqQuestion(
                    chapterId = d.chapterId,
                    chapterName = d.chapterName,
                    subject = d.subject,
                    questionText = d.questionText.trim(),
                    optionA = d.optionA.trim(),
                    optionB = d.optionB.trim(),
                    optionC = d.optionC.trim(),
                    optionD = d.optionD.trim(),
                    correctOption = d.correctOption?.uppercase(),
                    diagramPath = d.diagramPath,
                    sourcePagePath = d.sourcePagePath,
                    showWholePage = d.showWholePage
                  )
                }
                onImportConfirmed(questions)
              },
              enabled = drafts.isNotEmpty(),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .height(48.dp)
                .testTag("mcq_confirm_import_btn")
            ) {
              Icon(Icons.Default.Check, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Import ${drafts.size} Questions", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ImportSourceTile(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  enabled: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val alpha = if (enabled) 1f else 0.45f
  Card(
    modifier = modifier.clickable(enabled = enabled, onClick = onClick),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.1f * alpha)),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.38f * alpha)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Icon(icon, contentDescription = null, tint = accent.copy(alpha = alpha), modifier = Modifier.size(28.dp))
      Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
      Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtractedDraftCard(
  draft: ExtractedMcqDraft,
  onSelectAnswer: (String?) -> Unit,
  onChangeChapter: () -> Unit,
  onRecropDiagram: () -> Unit,
  onReplaceDiagram: () -> Unit,
  onRemoveDiagram: () -> Unit,
  onZoomDiagram: (String) -> Unit,
  onToggleWholePage: () -> Unit,
  onDelete: () -> Unit
) {
  val visualLabel = when (draft.visualKind.uppercase()) {
    "DIAGRAM" -> "Diagram"
    "TABLE" -> "Table"
    "AR" -> "A/R"
    else -> "Text Q"
  }
  val visualColor = when (draft.visualKind.uppercase()) {
    "DIAGRAM" -> MaterialTheme.colorScheme.primary
    "TABLE" -> Color(0xFF38BDF8)
    "AR" -> Color(0xFFA78BFA)
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }
  val canToggleWholePage = draft.hasWholePageOption && !draft.sourcePagePath.isNullOrBlank()
  val activeImagePath = if (draft.showWholePage && canToggleWholePage) draft.sourcePagePath else draft.diagramPath

  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    border = BorderStroke(
      1.dp,
      if (draft.correctOption.isNullOrBlank()) Color(0xFFF59E0B).copy(alpha = 0.5f)
      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.weight(1f)
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clickable { onChangeChapter() }
          ) {
            Text(
              text = "Q${draft.questionNumber} • ${draft.chapterName} ▾",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = visualColor.copy(alpha = 0.14f)
          ) {
            Text(
              text = visualLabel,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = visualColor,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
            )
          }
        }
        IconButton(onClick = onDelete) {
          Icon(Icons.Default.Delete, contentDescription = "Remove question", tint = RatingWorstBlack)
        }
      }

      Text(draft.questionText, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)

      if (canToggleWholePage) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FilterChip(
            selected = !draft.showWholePage,
            onClick = { if (draft.showWholePage) onToggleWholePage() },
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
            modifier = Modifier.testTag("draft_view_cropped_${draft.questionNumber}")
          )
          FilterChip(
            selected = draft.showWholePage,
            onClick = { if (!draft.showWholePage) onToggleWholePage() },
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
            modifier = Modifier.testTag("draft_view_fullpage_${draft.questionNumber}")
          )
        }
      }

      if (!activeImagePath.isNullOrBlank()) {
        AsyncImage(
          model = File(activeImagePath),
          contentDescription = if (draft.showWholePage) "Full page for question ${draft.questionNumber}" else "Extracted $visualLabel for question ${draft.questionNumber}",
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp, max = if (draft.showWholePage) 320.dp else 185.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .clickable { onZoomDiagram(activeImagePath) }
        )
      }

      FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onRecropDiagram) {
          Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
          Text(if (draft.diagramPath != null) " Recrop" else " Crop Question", fontSize = 12.sp)
        }
        TextButton(onClick = onReplaceDiagram) {
          Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
          Text(" Image", fontSize = 12.sp)
        }
        if (draft.diagramPath != null) {
          TextButton(onClick = onRemoveDiagram) {
            Text("Remove", fontSize = 12.sp, color = Color(0xFFEF4444))
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("A) ${draft.optionA}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        Text("B) ${draft.optionB}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        Text("C) ${draft.optionC}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        Text("D) ${draft.optionD}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          "Answer:",
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (draft.correctOption.isNullOrBlank()) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("A", "B", "C", "D").forEach { letter ->
            val selected = draft.correctOption.equals(letter, ignoreCase = true)
            FilterChip(
              selected = selected,
              onClick = { onSelectAnswer(if (selected) null else letter) },
              label = { Text(letter, fontWeight = FontWeight.Bold) },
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
  }
}
