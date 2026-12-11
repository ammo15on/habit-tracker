package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HabitTask
import com.example.data.model.NoteEntity
import com.example.util.DeletedSubfolderRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun subfolderKey(subject: String, subfolderName: String): String =
  "${subject.trim().lowercase()}::${subfolderName.trim().lowercase()}"

internal fun formatDeletedDate(timestamp: Long): String {
  if (timestamp <= 0L) return "Unknown date"
  return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(timestamp))
}

@Composable
internal fun RecycleBinView(
  deletedNotes: List<NoteEntity>,
  deletedHabits: List<HabitTask>,
  deletedSubfolders: List<DeletedSubfolderRecord>,
  onRecoverNotes: (List<NoteEntity>) -> Unit,
  onDeleteNotesForever: (List<NoteEntity>) -> Unit,
  onRecoverHabits: (List<HabitTask>) -> Unit,
  onDeleteHabitsForever: (List<HabitTask>) -> Unit,
  onRecoverSubfolders: (List<DeletedSubfolderRecord>) -> Unit,
  onDeleteSubfoldersForever: (List<DeletedSubfolderRecord>) -> Unit
) {
  var selectedNoteIds by remember(deletedNotes) { mutableStateOf(emptySet<Long>()) }
  var selectedHabitIds by remember(deletedHabits) { mutableStateOf(emptySet<Long>()) }
  var selectedSubfolderKeys by remember(deletedSubfolders) { mutableStateOf(emptySet<String>()) }
  var showPermanentDeleteConfirm by remember { mutableStateOf(false) }

  val totalCount = deletedNotes.size + deletedHabits.size + deletedSubfolders.size
  val selectedCount = selectedNoteIds.size + selectedHabitIds.size + selectedSubfolderKeys.size
  val allSelected = totalCount > 0 && selectedCount == totalCount

  Column(modifier = Modifier.fillMaxSize()) {
    // Top Selection Bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (selectedCount > 0) "$selectedCount selected" else "$totalCount deleted item${if (totalCount == 1) "" else "s"}",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
      )
      if (totalCount > 0) {
        OutlinedButton(
          onClick = {
            if (allSelected) {
              selectedNoteIds = emptySet()
              selectedHabitIds = emptySet()
              selectedSubfolderKeys = emptySet()
            } else {
              selectedNoteIds = deletedNotes.map { it.id }.toSet()
              selectedHabitIds = deletedHabits.map { it.id }.toSet()
              selectedSubfolderKeys = deletedSubfolders.map { subfolderKey(it.subject, it.subfolderName) }.toSet()
            }
          },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("recycle_bin_select_all_btn")
        ) {
          Icon(
            imageVector = if (allSelected) Icons.Default.CheckBox else Icons.Default.SelectAll,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (allSelected) "Clear Selection" else "Select All", fontSize = 12.sp)
        }
      }
    }

    if (totalCount == 0) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        EmptyNotesCard(
          title = "Recycle Bin is empty",
          subtitle = "Deleted notes, habits, and subfolders appear here with the date deleted so you can recover or permanently remove them."
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (deletedSubfolders.isNotEmpty()) {
          item {
            Text(
              text = "Deleted Subfolders (${deletedSubfolders.size})",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary
            )
          }
          items(deletedSubfolders, key = { "rec_sub_${subfolderKey(it.subject, it.subfolderName)}" }) { rec ->
            val key = subfolderKey(rec.subject, rec.subfolderName)
            val isChecked = selectedSubfolderKeys.contains(key)
            RecycleBinItemCard(
              title = rec.subfolderName,
              subtitle = "Subfolder in ${rec.subject}",
              deletedAt = rec.deletedAt,
              badge = "Subfolder",
              badgeColor = Color(0xFF0EA5E9),
              isSelected = isChecked,
              onToggleSelect = {
                selectedSubfolderKeys = if (isChecked) selectedSubfolderKeys - key else selectedSubfolderKeys + key
              },
              onRecover = { onRecoverSubfolders(listOf(rec)) },
              onDeleteForever = { onDeleteSubfoldersForever(listOf(rec)) }
            )
          }
        }

        if (deletedNotes.isNotEmpty()) {
          item {
            Text(
              text = "Deleted Notes (${deletedNotes.size})",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary
            )
          }
          items(deletedNotes, key = { "rec_note_${it.id}" }) { note ->
            val isChecked = selectedNoteIds.contains(note.id)
            val folderLoc = when {
              note.subject.isBlank() -> "Normal Notes"
              note.chapterName.isBlank() -> note.subject
              else -> "${note.subject} › ${note.chapterName}"
            }
            RecycleBinItemCard(
              title = note.title.ifBlank { "Untitled Note" },
              subtitle = folderLoc + (note.content.lineSequence().firstOrNull { it.isNotBlank() }?.let { " • $it" } ?: ""),
              deletedAt = note.deletedAt,
              badge = "Note",
              badgeColor = Color(0xFF8B5CF6),
              isSelected = isChecked,
              onToggleSelect = {
                selectedNoteIds = if (isChecked) selectedNoteIds - note.id else selectedNoteIds + note.id
              },
              onRecover = { onRecoverNotes(listOf(note)) },
              onDeleteForever = { onDeleteNotesForever(listOf(note)) }
            )
          }
        }

        if (deletedHabits.isNotEmpty()) {
          item {
            Text(
              text = "Deleted Habits (${deletedHabits.size})",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary
            )
          }
          items(deletedHabits, key = { "rec_habit_${it.id}" }) { habit ->
            val isChecked = selectedHabitIds.contains(habit.id)
            val scheduleInfo = when {
              habit.targetDate != null -> "Date: ${habit.targetDate}"
              habit.isDefault -> "Daily Habit"
              habit.repeatDaysMask != 0 -> "Repeating Habit"
              else -> "Habit Task"
            }
            RecycleBinItemCard(
              title = habit.name,
              subtitle = scheduleInfo + if (habit.targetTimeMinutes > 0) " • Target ${habit.targetTimeMinutes}m" else "",
              deletedAt = habit.deletedAt,
              badge = "Habit",
              badgeColor = Color(0xFF10B981),
              isSelected = isChecked,
              onToggleSelect = {
                selectedHabitIds = if (isChecked) selectedHabitIds - habit.id else selectedHabitIds + habit.id
              },
              onRecover = { onRecoverHabits(listOf(habit)) },
              onDeleteForever = { onDeleteHabitsForever(listOf(habit)) }
            )
          }
        }
      }

      // Bottom Selection Action Bar
      Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = {
              val notesToRecover = deletedNotes.filter { selectedNoteIds.contains(it.id) }
              val habitsToRecover = deletedHabits.filter { selectedHabitIds.contains(it.id) }
              val subsToRecover = deletedSubfolders.filter { selectedSubfolderKeys.contains(subfolderKey(it.subject, it.subfolderName)) }
              if (notesToRecover.isNotEmpty()) onRecoverNotes(notesToRecover)
              if (habitsToRecover.isNotEmpty()) onRecoverHabits(habitsToRecover)
              if (subsToRecover.isNotEmpty()) onRecoverSubfolders(subsToRecover)
              selectedNoteIds = emptySet()
              selectedHabitIds = emptySet()
              selectedSubfolderKeys = emptySet()
            },
            enabled = selectedCount > 0,
            modifier = Modifier
              .weight(1f)
              .testTag("recycle_bin_recover_btn"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Recover ($selectedCount)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }

          Button(
            onClick = { showPermanentDeleteConfirm = true },
            enabled = selectedCount > 0,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = Color.White
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("recycle_bin_delete_btn"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete ($selectedCount)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }
      }
    }
  }

  if (showPermanentDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showPermanentDeleteConfirm = false },
      title = { Text("Delete Permanently?", fontWeight = FontWeight.Bold) },
      text = {
        Text("Permanently delete $selectedCount selected item${if (selectedCount == 1) "" else "s"}? This action cannot be undone.")
      },
      confirmButton = {
        Button(
          onClick = {
            val notesToDelete = deletedNotes.filter { selectedNoteIds.contains(it.id) }
            val habitsToDelete = deletedHabits.filter { selectedHabitIds.contains(it.id) }
            val subsToDelete = deletedSubfolders.filter { selectedSubfolderKeys.contains(subfolderKey(it.subject, it.subfolderName)) }
            if (notesToDelete.isNotEmpty()) onDeleteNotesForever(notesToDelete)
            if (habitsToDelete.isNotEmpty()) onDeleteHabitsForever(habitsToDelete)
            if (subsToDelete.isNotEmpty()) onDeleteSubfoldersForever(subsToDelete)
            selectedNoteIds = emptySet()
            selectedHabitIds = emptySet()
            selectedSubfolderKeys = emptySet()
            showPermanentDeleteConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
          Text("Delete Forever")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPermanentDeleteConfirm = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun RecycleBinItemCard(
  title: String,
  subtitle: String,
  deletedAt: Long,
  badge: String,
  badgeColor: Color,
  isSelected: Boolean,
  onToggleSelect: () -> Unit,
  onRecover: () -> Unit,
  onDeleteForever: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onToggleSelect() },
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent
    ),
    border = BorderStroke(
      1.dp,
      if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Checkbox(
        checked = isSelected,
        onCheckedChange = { onToggleSelect() }
      )
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(badgeColor.copy(alpha = 0.16f))
              .padding(horizontal = 6.dp, vertical = 1.dp)
          ) {
            Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = badgeColor)
          }
          Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        if (subtitle.isNotBlank()) {
          Text(
            text = subtitle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Text(
          text = "Deleted on ${formatDeletedDate(deletedAt)}",
          fontSize = 11.sp,
          color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
          fontWeight = FontWeight.Medium
        )
      }
      IconButton(onClick = onRecover) {
        Icon(
          imageVector = Icons.Default.RestoreFromTrash,
          contentDescription = "Recover",
          tint = Color(0xFF10B981),
          modifier = Modifier.size(20.dp)
        )
      }
      IconButton(onClick = onDeleteForever) {
        Icon(
          imageVector = Icons.Default.DeleteForever,
          contentDescription = "Delete Permanently",
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(20.dp)
        )
      }
    }
  }
}

@Composable
internal fun LongPressActionDialog(
  title: String,
  subtitle: String,
  onRename: () -> Unit,
  onMove: () -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onRename() }
            .testTag("action_rename")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Text("Rename", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
          }
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onMove() }
            .testTag("action_move")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = Color(0xFF0EA5E9))
            Spacer(modifier = Modifier.width(12.dp))
            Text("Move", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
          }
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onDelete() }
            .testTag("action_delete")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.width(12.dp))
            Text("Delete (Move to Recycle Bin)", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.error)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@Composable
internal fun RenameItemDialog(
  dialogTitle: String,
  label: String,
  initialValue: String,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit
) {
  var value by remember(initialValue) { mutableStateOf(initialValue) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
    text = {
      OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmed = value.trim()
          if (trimmed.isNotBlank()) onConfirm(trimmed)
        },
        enabled = value.isNotBlank()
      ) { Text("Rename") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

@Composable
internal fun MoveToSubjectDialog(
  title: String,
  currentSubject: String,
  availableSubjects: List<String>,
  onSelectSubject: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val choices = availableSubjects.filter { !it.equals(currentSubject, ignoreCase = true) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (choices.isEmpty()) {
          Text("Create another subject folder first to move items into it.", fontSize = 13.sp)
        } else {
          choices.forEach { target ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .clickable { onSelectSubject(target) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Text(target, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
