package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import com.example.data.model.McqStatus
import com.example.data.model.NeetChapter
import com.example.ui.theme.RatingBestGreen
import com.example.ui.theme.RatingWorstBlack
import com.example.util.McqDiagramStorage
import java.io.File

private enum class ChapterFilter(val label: String) {
  ALL("All"),
  WRONG("Wrong"),
  SKIPPED("Skipped"),
  CORRECT("Correct"),
  BOOKMARKED("Bookmarked"),
  UNMAPPED("Unmapped")
}

/**
 * Shared searchable chapter picker dialog reused by Chapter Editor (Move / Move All / Edit)
 * and Import Review (Manual Segregation / Change All / Per-question chapter change).
 */
@Composable
fun SearchableChapterPickerDialog(
  title: String,
  chapters: List<NeetChapter>,
  selectedChapterId: Long? = null,
  onSelect: (NeetChapter) -> Unit,
  onDismiss: () -> Unit
) {
  var query by remember { mutableStateOf("") }
  var subjectFilter by remember { mutableStateOf("All") }

  val subjects = remember(chapters) {
    listOf("All") + chapters.map { it.subject }.distinct()
  }

  val filtered = remember(chapters, query, subjectFilter) {
    val q = query.trim().lowercase()
    chapters.filter { ch ->
      (subjectFilter == "All" || ch.subject.equals(subjectFilter, ignoreCase = true)) &&
        (q.isEmpty() || ch.name.lowercase().contains(q) || ch.subject.lowercase().contains(q))
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .heightIn(max = 580.dp)
        .padding(vertical = 16.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f)
          )
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("chapter_picker_close_btn")) {
            Icon(Icons.Default.Close, contentDescription = "Close chapter picker")
          }
        }

        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search chapter (e.g. Cell, Genetics...)") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_picker_search_input")
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          subjects.forEach { subj ->
            FilterChip(
              selected = subjectFilter == subj,
              onClick = { subjectFilter = subj },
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

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          items(filtered, key = { it.id }) { ch ->
            val isSelected = selectedChapterId != null && ch.id == selectedChapterId
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
              border = BorderStroke(
                1.dp,
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
              ),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onSelect(ch) }
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = ch.name,
                    fontSize = 13.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = ch.subject,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                if (isSelected) {
                  Text(
                    text = "Current",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }
          if (filtered.isEmpty()) {
            item {
              Text(
                text = "No chapters match \"$query\".",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 18.dp)
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeetMcqChapterEditorDialog(
  chapter: NeetChapter,
  allChapters: List<NeetChapter>,
  chapterQuestions: List<McqQuestion>,
  onSaveQuestion: (McqQuestion) -> Unit,
  onDeleteQuestion: (McqQuestion) -> Unit,
  onDeleteQuestions: (List<McqQuestion>) -> Unit = { list -> list.forEach(onDeleteQuestion) },
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  var filter by remember { mutableStateOf(ChapterFilter.ALL) }
  var editingQuestion by remember { mutableStateOf<McqQuestion?>(null) }
  var showAddManual by remember { mutableStateOf(false) }
  var diagramZoomPath by remember { mutableStateOf<String?>(null) }
  var moveTargetQuestion by remember { mutableStateOf<McqQuestion?>(null) }
  var showMoveAllPicker by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  var isSelectionMode by remember { mutableStateOf(false) }
  var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
  var showBulkDeleteConfirm by remember { mutableStateOf(false) }

  var pendingDiagramQuestion by remember { mutableStateOf<McqQuestion?>(null) }
  var cropSourcePath by remember { mutableStateOf<String?>(null) }
  var cropTargetQuestion by remember { mutableStateOf<McqQuestion?>(null) }

  val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    val target = pendingDiagramQuestion
    pendingDiagramQuestion = null
    if (uri != null && target != null) {
      val path = McqDiagramStorage.copyUriToInternal(context, uri)
      if (path != null) {
        cropTargetQuestion = target
        cropSourcePath = path
      }
    }
  }

  val filtered = remember(chapterQuestions, filter) {
    when (filter) {
      ChapterFilter.ALL -> chapterQuestions
      ChapterFilter.WRONG -> chapterQuestions.filter { it.isWrong() }
      ChapterFilter.SKIPPED -> chapterQuestions.filter { it.isSkipped() }
      ChapterFilter.CORRECT -> chapterQuestions.filter { it.isCorrect() }
      ChapterFilter.BOOKMARKED -> chapterQuestions.filter { it.isBookmarked }
      ChapterFilter.UNMAPPED -> chapterQuestions.filter { it.isUnmapped() }
    }
  }

  moveTargetQuestion?.let { q ->
    SearchableChapterPickerDialog(
      title = "Move Question to Chapter",
      chapters = allChapters,
      selectedChapterId = q.chapterId,
      onSelect = { target ->
        if (target.id != q.chapterId) {
          onSaveQuestion(
            q.copy(
              chapterId = target.id,
              chapterName = target.name,
              subject = target.subject
            )
          )
          statusMessage = "Moved question (with answer & diagram) to ${target.name}."
        }
        moveTargetQuestion = null
      },
      onDismiss = { moveTargetQuestion = null }
    )
  }

  if (showMoveAllPicker) {
    val label = if (filter == ChapterFilter.ALL) "all ${filtered.size}" else "${filtered.size} ${filter.label.lowercase()}"
    SearchableChapterPickerDialog(
      title = "Move $label question(s)",
      chapters = allChapters,
      selectedChapterId = chapter.id,
      onSelect = { target ->
        if (target.id != chapter.id) {
          val movingCount = filtered.size
          filtered.forEach { q ->
            onSaveQuestion(
              q.copy(
                chapterId = target.id,
                chapterName = target.name,
                subject = target.subject
              )
            )
          }
          statusMessage = "Moved $movingCount question(s) (with answers & diagrams) to ${target.name}."
        }
        showMoveAllPicker = false
      },
      onDismiss = { showMoveAllPicker = false }
    )
  }

  cropTargetQuestion?.let { q ->
    val src = cropSourcePath
    if (!src.isNullOrBlank()) {
      NeetDiagramCropDialog(
        sourceImagePath = src,
        initialLeft = 0.04f,
        initialTop = 0.04f,
        initialRight = 0.96f,
        initialBottom = 0.96f,
        onCropped = { croppedPath ->
          McqDiagramStorage.deleteFileQuietly(q.diagramPath)
          onSaveQuestion(q.copy(diagramPath = croppedPath))
          cropTargetQuestion = null
          cropSourcePath = null
        },
        onDismiss = {
          cropTargetQuestion = null
          cropSourcePath = null
        }
      )
    }
  }

  diagramZoomPath?.let { path ->
    NeetDiagramZoomDialog(diagramPath = path, onDismiss = { diagramZoomPath = null })
  }

  editingQuestion?.let { q ->
    EditSingleMcqDialog(
      initial = q,
      chapters = allChapters,
      onSave = { updated ->
        onSaveQuestion(updated)
        if (updated.chapterId != q.chapterId) {
          statusMessage = "Moved question to ${updated.chapterName}."
        }
        editingQuestion = null
      },
      onDismiss = { editingQuestion = null }
    )
  }

  if (showAddManual) {
    EditSingleMcqDialog(
      initial = McqQuestion(
        chapterId = chapter.id,
        chapterName = chapter.name,
        subject = chapter.subject,
        questionText = "",
        optionA = "",
        optionB = "",
        optionC = "",
        optionD = "",
        correctOption = null
      ),
      chapters = allChapters,
      onSave = { created ->
        onSaveQuestion(created)
        showAddManual = false
      },
      onDismiss = { showAddManual = false }
    )
  }

  if (showBulkDeleteConfirm) {
    val toDelete = filtered.filter { it.id in selectedIds }
    AlertDialog(
      onDismissRequest = { showBulkDeleteConfirm = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Delete ${toDelete.size} Question(s)?", fontWeight = FontWeight.Bold) },
      text = {
        Text("This permanently removes the selected questions from ${chapter.name}. Shared page images used by other questions are kept safely.")
      },
      confirmButton = {
        Button(
          onClick = {
            if (toDelete.isNotEmpty()) {
              onDeleteQuestions(toDelete)
              statusMessage = "Deleted ${toDelete.size} question(s) from ${chapter.name}."
            }
            selectedIds = emptySet()
            isSelectionMode = false
            showBulkDeleteConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("chapter_confirm_bulk_delete_btn")
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Cancel") }
      }
    )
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
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              chapter.name,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              "${chapter.subject} • ${chapterQuestions.size} questions synced with Test Mode",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          if (filtered.isNotEmpty()) {
            IconButton(
              onClick = {
                isSelectionMode = !isSelectionMode
                if (!isSelectionMode) selectedIds = emptySet()
              },
              modifier = Modifier.testTag("chapter_select_mode_btn")
            ) {
              Icon(
                if (isSelectionMode) Icons.Default.CheckBox else Icons.Default.Checklist,
                contentDescription = if (isSelectionMode) "Exit selection mode" else "Select questions to delete",
                tint = MaterialTheme.colorScheme.primary
              )
            }
          }
          if (filtered.isNotEmpty() && !isSelectionMode) {
            IconButton(
              onClick = { showMoveAllPicker = true },
              modifier = Modifier.testTag("chapter_move_all_btn")
            ) {
              Icon(
                Icons.Default.DriveFileMove,
                contentDescription = "Move all questions to another chapter",
                tint = MaterialTheme.colorScheme.primary
              )
            }
          }
          if (!isSelectionMode) {
            IconButton(onClick = { showAddManual = true }, modifier = Modifier.testTag("chapter_add_mcq_btn")) {
              Icon(Icons.Default.Add, contentDescription = "Add manual question")
            }
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("chapter_editor_close_btn")) {
            Icon(Icons.Default.Close, contentDescription = "Close chapter manager")
          }
        }

        statusMessage?.let { msg ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
            color = RatingBestGreen.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, RatingBestGreen.copy(alpha = 0.4f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = msg,
                fontSize = 12.sp,
                color = RatingBestGreen,
                modifier = Modifier.weight(1f)
              )
              IconButton(
                onClick = { statusMessage = null },
                modifier = Modifier.size(48.dp)
              ) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss message", tint = RatingBestGreen, modifier = Modifier.size(16.dp))
              }
            }
          }
        }

        // Filter row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          ChapterFilter.values().forEach { f ->
            val count = when (f) {
              ChapterFilter.ALL -> chapterQuestions.size
              ChapterFilter.WRONG -> chapterQuestions.count { it.isWrong() }
              ChapterFilter.SKIPPED -> chapterQuestions.count { it.isSkipped() }
              ChapterFilter.CORRECT -> chapterQuestions.count { it.isCorrect() }
              ChapterFilter.BOOKMARKED -> chapterQuestions.count { it.isBookmarked }
              ChapterFilter.UNMAPPED -> chapterQuestions.count { it.isUnmapped() }
            }
            FilterChip(
              selected = filter == f,
              onClick = {
                filter = f
                selectedIds = emptySet()
              },
              label = { Text("${f.label} ($count)", fontSize = 11.5.sp) },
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

        if (isSelectionMode && filtered.isNotEmpty()) {
          val allSelected = filtered.all { it.id in selectedIds }
          val selectedCount = filtered.count { it.id in selectedIds }
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              TextButton(
                onClick = {
                  selectedIds = if (allSelected) emptySet() else filtered.map { it.id }.toSet()
                },
                modifier = Modifier.testTag("chapter_select_all_btn")
              ) {
                Text(if (allSelected) "Clear All" else "Select All (${filtered.size})", fontWeight = FontWeight.Bold)
              }
              Text(
                "$selectedCount selected",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Button(
                onClick = { showBulkDeleteConfirm = true },
                enabled = selectedCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                  .heightIn(min = 40.dp)
                  .testTag("chapter_bulk_delete_btn")
              ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" Delete ($selectedCount)", fontSize = 12.sp)
              }
            }
          }
        }

        if (filtered.isEmpty()) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(24.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                "No questions in this view yet.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              OutlinedButton(onClick = { showAddManual = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(" Add Question")
              }
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            itemsIndexed(filtered, key = { _, q -> q.id }) { idx, q ->
              val statusColor = when (q.statusEnum()) {
                McqStatus.CORRECT -> RatingBestGreen
                McqStatus.WRONG -> RatingWorstBlack
                McqStatus.SKIPPED -> Color(0xFFF59E0B)
                McqStatus.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
              }
              val isChecked = q.id in selectedIds
              val displayPath = q.displayVisualPath()
              val canToggleWholePage = q.hasWholePageOption()
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                  containerColor = if (isSelectionMode && isChecked) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                  } else Color.Transparent
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(
                  1.dp,
                  if (isSelectionMode && isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                  else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = if (isSelectionMode) {
                  Modifier.clickable {
                    selectedIds = if (isChecked) selectedIds - q.id else selectedIds + q.id
                  }
                } else Modifier
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      if (isSelectionMode) {
                        Checkbox(
                          checked = isChecked,
                          onCheckedChange = { checked ->
                            selectedIds = if (checked) selectedIds + q.id else selectedIds - q.id
                          },
                          modifier = Modifier.testTag("chapter_select_q_${q.id}")
                        )
                      }
                      Text(
                        "Q${idx + 1}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                      )
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.14f)
                      ) {
                        Text(
                          text = if (q.isWrong()) q.wrongProgressLabel() else q.statusEnum().name,
                          fontSize = 10.5.sp,
                          fontWeight = FontWeight.Bold,
                          color = statusColor,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                      }
                    }
                    if (!isSelectionMode) {
                      Row {
                        IconButton(
                          onClick = { moveTargetQuestion = q },
                          modifier = Modifier.testTag("chapter_move_q_btn_${q.id}")
                        ) {
                          Icon(
                            Icons.Default.DriveFileMove,
                            contentDescription = "Move question to another chapter",
                            tint = MaterialTheme.colorScheme.primary
                          )
                        }
                        IconButton(onClick = { onSaveQuestion(q.copy(isBookmarked = !q.isBookmarked)) }) {
                          Icon(
                            if (q.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Toggle bookmark",
                            tint = if (q.isBookmarked) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                          )
                        }
                        IconButton(onClick = { editingQuestion = q }) {
                          Icon(Icons.Default.Edit, contentDescription = "Edit question")
                        }
                        IconButton(onClick = { onDeleteQuestion(q) }) {
                          Icon(Icons.Default.Delete, contentDescription = "Delete question", tint = RatingWorstBlack)
                        }
                      }
                    }
                  }

                  Text(q.questionText, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)

                  if (canToggleWholePage) {
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      FilterChip(
                        selected = !q.showWholePage,
                        onClick = { if (q.showWholePage) onSaveQuestion(q.copy(showWholePage = false)) },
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
                        modifier = Modifier.testTag("chapter_view_cropped_${q.id}")
                      )
                      FilterChip(
                        selected = q.showWholePage,
                        onClick = { if (!q.showWholePage) onSaveQuestion(q.copy(showWholePage = true)) },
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
                        modifier = Modifier.testTag("chapter_view_fullpage_${q.id}")
                      )
                    }
                  }

                  if (!displayPath.isNullOrBlank()) {
                    AsyncImage(
                      model = File(displayPath),
                      contentDescription = if (q.showWholePage && canToggleWholePage) "Full page question image" else "Question diagram or table",
                      contentScale = ContentScale.Fit,
                      modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 70.dp, max = if (q.showWholePage && canToggleWholePage) 340.dp else 210.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .clickable { diagramZoomPath = displayPath }
                    )
                  }

                  FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                      pendingDiagramQuestion = q
                      imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    }) {
                      Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                      Text(if (q.diagramPath != null) " Replace" else " Add Diagram", fontSize = 12.sp)
                    }
                    if (!q.diagramPath.isNullOrBlank()) {
                      TextButton(onClick = {
                        cropTargetQuestion = q
                        cropSourcePath = q.diagramPath
                      }) {
                        Icon(Icons.Default.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Crop", fontSize = 12.sp)
                      }
                      TextButton(onClick = {
                        McqDiagramStorage.deleteFileQuietly(q.diagramPath)
                        onSaveQuestion(q.copy(diagramPath = null))
                      }) {
                        Text("Remove", fontSize = 12.sp, color = Color(0xFFEF4444))
                      }
                    }
                    TextButton(onClick = { moveTargetQuestion = q }) {
                      Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                      Text(" Move Chapter", fontSize = 12.sp)
                    }
                  }

                  // Inline answer mapping pills
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Text(
                      "Answer:",
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = if (q.isUnmapped()) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      listOf("A", "B", "C", "D").forEach { letter ->
                        val isKey = q.correctOption.equals(letter, ignoreCase = true)
                        FilterChip(
                          selected = isKey,
                          onClick = { onSaveQuestion(q.copy(correctOption = if (isKey) null else letter)) },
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
            item { Spacer(modifier = Modifier.height(16.dp)) }
          }
        }
      }
    }
  }
}

@Composable
private fun EditSingleMcqDialog(
  initial: McqQuestion,
  chapters: List<NeetChapter>,
  onSave: (McqQuestion) -> Unit,
  onDismiss: () -> Unit
) {
  var text by remember { mutableStateOf(initial.questionText) }
  var optA by remember { mutableStateOf(initial.optionA) }
  var optB by remember { mutableStateOf(initial.optionB) }
  var optC by remember { mutableStateOf(initial.optionC) }
  var optD by remember { mutableStateOf(initial.optionD) }
  var correct by remember { mutableStateOf(initial.correctOption) }
  var chapterId by remember { mutableStateOf(initial.chapterId) }
  var chapterName by remember { mutableStateOf(initial.chapterName) }
  var subject by remember { mutableStateOf(initial.subject) }
  var showChPicker by remember { mutableStateOf(false) }

  if (showChPicker) {
    SearchableChapterPickerDialog(
      title = "Select Chapter",
      chapters = chapters,
      selectedChapterId = chapterId,
      onSelect = { ch ->
        chapterId = ch.id
        chapterName = ch.name
        subject = ch.subject
        showChPicker = false
      },
      onDismiss = { showChPicker = false }
    )
  }

  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurface,
    title = { Text(if (initial.id == 0L) "Add Question" else "Edit Question", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = { showChPicker = true },
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("$subject: $chapterName ▾", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Question") }, minLines = 2, shape = RoundedCornerShape(12.dp), colors = fieldColors)
        OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, shape = RoundedCornerShape(12.dp), colors = fieldColors)
        OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, shape = RoundedCornerShape(12.dp), colors = fieldColors)
        OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, shape = RoundedCornerShape(12.dp), colors = fieldColors)
        OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, shape = RoundedCornerShape(12.dp), colors = fieldColors)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Text("Key:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          listOf("A", "B", "C", "D").forEach { l ->
            FilterChip(
              selected = correct.equals(l, ignoreCase = true),
              onClick = { correct = if (correct.equals(l, ignoreCase = true)) null else l },
              label = { Text(l) },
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
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            initial.copy(
              chapterId = chapterId,
              chapterName = chapterName,
              subject = subject,
              questionText = text.trim(),
              optionA = optA.trim().ifBlank { "Option A" },
              optionB = optB.trim().ifBlank { "Option B" },
              optionC = optC.trim().ifBlank { "Option C" },
              optionD = optD.trim().ifBlank { "Option D" },
              correctOption = correct?.uppercase()
            )
          )
        },
        enabled = text.isNotBlank()
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
