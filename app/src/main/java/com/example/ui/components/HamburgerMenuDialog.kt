package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TaskAlt
import androidx.core.content.FileProvider
import com.example.util.GoogleTasksSyncManager
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.example.data.model.HabitTaskLog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.HabitTask
import com.example.data.model.TaskPreset
import com.example.ui.HabitViewModel
import com.example.ui.theme.HexColorPalette
import com.example.util.AppGoal
import com.example.util.DateUtils

enum class HamburgerPage {
  MAIN_MENU,
  THEME,
  GOAL,
  TASKS,
  PRESETS,
  DATA,
  CALENDAR_SYNC,
  VOICE_SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HamburgerMenuDialog(
  viewModel: HabitViewModel,
  onDismiss: () -> Unit
) {
  var currentPage by remember { mutableStateOf(HamburgerPage.MAIN_MENU) }
  val currentBgImageUri by viewModel.selectedBackgroundImageUri.collectAsStateWithLifecycle()
  val currentUiOpacity by viewModel.selectedUiOpacity.collectAsStateWithLifecycle()

  BackHandler(enabled = true) {
    if (currentPage != HamburgerPage.MAIN_MENU) {
      currentPage = HamburgerPage.MAIN_MENU
    } else {
      onDismiss()
    }
  }

  Surface(
    modifier = Modifier
      .fillMaxSize()
      .testTag("hamburger_full_screen_dialog"),
    color = MaterialTheme.colorScheme.background
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (!currentBgImageUri.isNullOrBlank()) {
        AsyncImage(
          model = currentBgImageUri,
          contentDescription = null,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090B10).copy(alpha = currentUiOpacity.coerceIn(0.2f, 0.95f)))
        )
      }

      Crossfade(
        targetState = currentPage,
        label = "HamburgerPageTransition"
      ) { page ->
        when (page) {
          HamburgerPage.MAIN_MENU -> {
            HamburgerMainMenuScreen(
              onNavigate = { currentPage = it },
              onOpenNotes = {
                viewModel.openFullScreenNotes()
                onDismiss()
              },
              onClose = onDismiss
            )
          }
          HamburgerPage.THEME -> {
            ThemeFullScreenPage(
              viewModel = viewModel,
              onBack = { currentPage = HamburgerPage.MAIN_MENU }
            )
          }
          HamburgerPage.GOAL -> {
            GoalFullScreenPage(
              viewModel = viewModel,
              onBack = { currentPage = HamburgerPage.MAIN_MENU }
            )
          }
          HamburgerPage.TASKS -> {
            PastTasksFullScreenPage(
              viewModel = viewModel,
              onBack = { currentPage = HamburgerPage.MAIN_MENU }
            )
          }
          HamburgerPage.PRESETS -> {
            PresetsFullScreenPage(
              viewModel = viewModel,
              onBack = { currentPage = HamburgerPage.MAIN_MENU }
            )
          }
          HamburgerPage.DATA -> {
            DataFullScreenPage(
              viewModel = viewModel,
              onBack = { currentPage = HamburgerPage.MAIN_MENU }
            )
          }
          HamburgerPage.CALENDAR_SYNC -> {
            CalendarSyncFullScreenPage(
              viewModel = viewModel,
              onBack = { currentPage = HamburgerPage.MAIN_MENU }
            )
          }
          HamburgerPage.VOICE_SETTINGS -> {
            VoiceSettingsFullScreenPage(
              viewModel = viewModel,
              onBack = { currentPage = HamburgerPage.MAIN_MENU }
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HamburgerMainMenuScreen(
  onNavigate: (HamburgerPage) -> Unit,
  onOpenNotes: () -> Unit,
  onClose: () -> Unit
) {
  Scaffold(
    topBar = {
      CenterAlignedTopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Settings & Hub", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                "v8.3",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        },
        actions = {
          IconButton(onClick = onClose, modifier = Modifier.testTag("close_hamburger_btn")) {
            Icon(Icons.Default.Close, contentDescription = "Close Menu")
          }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
          containerColor = Color.Transparent
        )
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        HamburgerRowCard(
          icon = Icons.Default.Description,
          title = "Notes & Study Material",
          subtitle = "Subject & chapter folders, lists, images & PDFs",
          onClick = onOpenNotes,
          tag = "nav_notes_btn"
        )
      }
      item {
        HamburgerRowCard(
          icon = Icons.Default.ColorLens,
          title = "Theme & Customization",
          subtitle = "Glass UI, hex colors, background opacity & text scaling",
          onClick = { onNavigate(HamburgerPage.THEME) },
          tag = "nav_theme_btn"
        )
      }
      item {
        HamburgerRowCard(
          icon = Icons.Default.TrackChanges,
          title = "Target & Motivation",
          subtitle = "NEET target score, countdown & daily hours",
          onClick = { onNavigate(HamburgerPage.GOAL) },
          tag = "nav_goal_btn"
        )
      }
      item {
        HamburgerRowCard(
          icon = Icons.Default.History,
          title = "Habits & Task History",
          subtitle = "Review and manage all habit tasks & reminders",
          onClick = { onNavigate(HamburgerPage.TASKS) },
          tag = "nav_tasks_btn"
        )
      }
      item {
        HamburgerRowCard(
          icon = Icons.Default.Bookmark,
          title = "Task Presets",
          subtitle = "Manage quick-add templates for study blocks",
          onClick = { onNavigate(HamburgerPage.PRESETS) },
          tag = "nav_presets_btn"
        )
      }
      item {
        HamburgerRowCard(
          icon = Icons.Default.Settings,
          title = "Data & Database",
          subtitle = "Full ZIP backup (notes, images, PDFs & progress) and restore",
          onClick = { onNavigate(HamburgerPage.DATA) },
          tag = "nav_data_btn"
        )
      }
      item {
        HamburgerRowCard(
          icon = Icons.Default.Sync,
          title = "Calendar & Google Tasks Sync",
          subtitle = "Phone calendar sync, Google Tasks auto-sync & cleanup",
          onClick = { onNavigate(HamburgerPage.CALENDAR_SYNC) },
          tag = "nav_calendar_sync_btn"
        )
      }
      item {
        HamburgerRowCard(
          icon = Icons.Default.Mic,
          title = "Voice Settings & Triggers",
          subtitle = "Wake-word trigger, auto-listen, speech language & confirmation rules",
          onClick = { onNavigate(HamburgerPage.VOICE_SETTINGS) },
          tag = "nav_voice_settings_btn"
        )
      }
    }
  }
}

@Composable
private fun HamburgerRowCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  tag: String
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(tag)
      .clickable { onClick() },
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
      }
      Icon(
        Icons.Default.ArrowForwardIos,
        contentDescription = null,
        modifier = Modifier.size(14.dp),
        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeFullScreenPage(
  viewModel: HabitViewModel,
  onBack: () -> Unit
) {
  val currentHex by viewModel.selectedColorHex.collectAsStateWithLifecycle()
  val currentFontHex by viewModel.selectedFontHex.collectAsStateWithLifecycle()
  val currentBgImageUri by viewModel.selectedBackgroundImageUri.collectAsStateWithLifecycle()
  val currentOpacity by viewModel.selectedUiOpacity.collectAsStateWithLifecycle()
  val currentTextScale by viewModel.selectedTextSizeScale.collectAsStateWithLifecycle()

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri: Uri? ->
    viewModel.setBackgroundImage(uri)
  }

  var customHexInput by remember { mutableStateOf(currentHex) }
  var customFontHexInput by remember { mutableStateOf(currentFontHex) }

  Scaffold(
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text("Theme & Styling", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Primary Accent Color
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Primary Accent Color", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(HexColorPalette.PRESET_COLORS) { hex ->
                val color = HexColorPalette.parseColor(hex)
                val isSelected = hex.equals(currentHex, ignoreCase = true)
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                      width = if (isSelected) 3.dp else 1.dp,
                      color = if (isSelected) Color.White else Color.Transparent,
                      shape = CircleShape
                    )
                    .clickable {
                      viewModel.setCustomColorHex(hex)
                      customHexInput = hex
                    }
                )
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedTextField(
                value = customHexInput,
                onValueChange = { customHexInput = it },
                label = { Text("Custom Hex (e.g. #3B82F6)") },
                modifier = Modifier.weight(1f),
                singleLine = true
              )
              Button(
                onClick = { viewModel.setCustomColorHex(customHexInput) },
                modifier = Modifier.testTag("apply_primary_hex_btn")
              ) {
                Text("Apply")
              }
            }
          }
        }
      }

      // Font / Text Color
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Font Color Scheme", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(HexColorPalette.PRESET_FONT_COLORS) { hex ->
                val color = HexColorPalette.parseColor(hex)
                val isSelected = hex.equals(currentFontHex, ignoreCase = true)
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                      width = if (isSelected) 3.dp else 1.dp,
                      color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                      shape = CircleShape
                    )
                    .clickable {
                      viewModel.setCustomFontColorHex(hex)
                      customFontHexInput = hex
                    }
                )
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedTextField(
                value = customFontHexInput,
                onValueChange = { customFontHexInput = it },
                label = { Text("Custom Font Hex") },
                modifier = Modifier.weight(1f),
                singleLine = true
              )
              Button(onClick = { viewModel.setCustomFontColorHex(customFontHexInput) }) {
                Text("Apply")
              }
            }
          }
        }
      }

      // Background Image & Opacity
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Background Image & Opacity", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = { photoPickerLauncher.launch("image/*") },
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Default.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Select Wallpaper")
              }
              if (!currentBgImageUri.isNullOrBlank()) {
                OutlinedButton(onClick = { viewModel.setBackgroundImage(null) }) {
                  Text("Remove")
                }
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              "Background Overlay Darkness: ${(currentOpacity * 100).toInt()}%",
              fontSize = 13.sp
            )
            Slider(
              value = currentOpacity,
              onValueChange = { viewModel.setUiOpacity(it) },
              valueRange = 0.20f..0.95f
            )
          }
        }
      }

      // Text Size Scaling
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text("Text Size Scale: ${(currentTextScale * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Slider(
              value = currentTextScale,
              onValueChange = { viewModel.setTextSizeScale(it) },
              valueRange = 0.85f..1.30f
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Compact (85%)", fontSize = 11.sp)
              Text("Default (100%)", fontSize = 11.sp)
              Text("Large (130%)", fontSize = 11.sp)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalFullScreenPage(
  viewModel: HabitViewModel,
  onBack: () -> Unit
) {
  val goal by viewModel.appGoal.collectAsStateWithLifecycle()
  var title by remember(goal) { mutableStateOf(goal.title) }
  var examDate by remember(goal) { mutableStateOf(goal.examDate) }
  var dailyHours by remember(goal) { mutableStateOf(goal.dailyStudyHoursTarget.toString()) }
  var quote by remember(goal) { mutableStateOf(goal.motivationQuote) }

  Scaffold(
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text("Target & Goals", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Goal Title") },
          modifier = Modifier.fillMaxWidth()
        )
      }
      item {
        OutlinedTextField(
          value = examDate,
          onValueChange = { examDate = it },
          label = { Text("Exam Target Date (YYYY-MM-DD)") },
          modifier = Modifier.fillMaxWidth()
        )
      }
      item {
        OutlinedTextField(
          value = dailyHours,
          onValueChange = { dailyHours = it },
          label = { Text("Daily Study Hours Target") },
          modifier = Modifier.fillMaxWidth()
        )
      }
      item {
        OutlinedTextField(
          value = quote,
          onValueChange = { quote = it },
          label = { Text("Motivation Mantra") },
          modifier = Modifier.fillMaxWidth(),
          minLines = 2
        )
      }
      item {
        Button(
          onClick = {
            val hours = dailyHours.toIntOrNull() ?: 10
            viewModel.updateGoal(
              AppGoal(
                title = title,
                examDate = examDate,
                dailyStudyHoursTarget = hours,
                motivationQuote = quote
              )
            )
            onBack()
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("save_goal_btn")
        ) {
          Text("Save Goal")
        }
      }
    }
  }
}

private enum class TaskHistoryStatusFilter(val label: String) {
  ALL("All"),
  COMPLETED("Completed"),
  NOT_COMPLETED("Not Completed")
}

private data class HistoryDisplayItem(
  val task: HabitTask,
  val date: String,
  val isCompleted: Boolean,
  val timeSpentSeconds: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PastTasksFullScreenPage(
  viewModel: HabitViewModel,
  onBack: () -> Unit
) {
  val tasks by viewModel.allTasks.collectAsStateWithLifecycle()
  val logs by viewModel.allLogs.collectAsStateWithLifecycle()

  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf(TaskHistoryStatusFilter.ALL) }
  var selectedDateFilter by remember { mutableStateOf<String?>(null) } // null = All Dates

  val today = DateUtils.today()
  val yesterday = DateUtils.yesterday()

  // Collect distinct dates from logs and tasks
  val availableDates = remember(logs, tasks) {
    val dateSet = mutableSetOf(today, yesterday)
    logs.forEach { dateSet.add(it.date) }
    tasks.forEach { task ->
      task.targetDate?.let { dateSet.add(it) }
      task.targetDates?.split(",")?.forEach { d ->
        val trimmed = d.trim()
        if (trimmed.isNotBlank()) dateSet.add(trimmed)
      }
    }
    dateSet.toList().sortedDescending()
  }

  // Build entries across tasks and dates
  val allEntries = remember(tasks, logs, selectedDateFilter) {
    val result = mutableListOf<HistoryDisplayItem>()
    val logsByDateAndTask = logs.associateBy { "${it.taskId}_${it.date}" }

    if (selectedDateFilter != null) {
      val filterDate = selectedDateFilter!!
      val dayOfWeekIdx = DateUtils.getDayOfWeekIndex(filterDate)
      for (task in tasks) {
        val logKey = "${task.id}_$filterDate"
        val log = logsByDateAndTask[logKey]
        val isScheduled = task.isScheduledFor(filterDate, dayOfWeekIdx)
        if (isScheduled || log != null) {
          result.add(
            HistoryDisplayItem(
              task = task,
              date = filterDate,
              isCompleted = log?.isCompleted ?: false,
              timeSpentSeconds = log?.timeSpentSeconds ?: 0L
            )
          )
        }
      }
    } else {
      // All dates: include all recorded logs
      val seenKeys = mutableSetOf<String>()
      for (log in logs) {
        val task = tasks.find { it.id == log.taskId }
        if (task != null) {
          val key = "${task.id}_${log.date}"
          seenKeys.add(key)
          result.add(
            HistoryDisplayItem(
              task = task,
              date = log.date,
              isCompleted = log.isCompleted,
              timeSpentSeconds = log.timeSpentSeconds
            )
          )
        }
      }
      // Add tasks scheduled for today that don't have a log yet
      val todayIdx = DateUtils.getDayOfWeekIndex(today)
      for (task in tasks) {
        val key = "${task.id}_$today"
        if (!seenKeys.contains(key) && task.isScheduledFor(today, todayIdx)) {
          seenKeys.add(key)
          result.add(
            HistoryDisplayItem(
              task = task,
              date = today,
              isCompleted = false,
              timeSpentSeconds = 0L
            )
          )
        }
      }
      // If result is empty, include all tasks
      if (result.isEmpty()) {
        for (task in tasks) {
          result.add(
            HistoryDisplayItem(
              task = task,
              date = task.targetDate ?: today,
              isCompleted = false,
              timeSpentSeconds = 0L
            )
          )
        }
      }
    }
    result.sortedWith(compareByDescending<HistoryDisplayItem> { it.date }.thenBy { it.task.name })
  }

  // Filter by search query and completion status
  val filteredItems = remember(allEntries, searchQuery, statusFilter) {
    allEntries.filter { item ->
      val matchesSearch = if (searchQuery.isBlank()) {
        true
      } else {
        item.task.name.contains(searchQuery, ignoreCase = true) ||
          item.task.noteText.contains(searchQuery, ignoreCase = true)
      }

      val matchesStatus = when (statusFilter) {
        TaskHistoryStatusFilter.ALL -> true
        TaskHistoryStatusFilter.COMPLETED -> item.isCompleted
        TaskHistoryStatusFilter.NOT_COMPLETED -> !item.isCompleted
      }

      matchesSearch && matchesStatus
    }
  }

  Scaffold(
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text("Habit Tasks & History", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("task_history_back_btn")) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
    ) {
      // 1. Search Bar
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp)
          .testTag("history_search_input"),
        placeholder = { Text("Search task name or notes...", fontSize = 14.sp) },
        leadingIcon = {
          Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
        },
        trailingIcon = {
          if (searchQuery.isNotBlank()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Default.Clear, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
      )

      // 2. Status Filter Chips (All, Completed, Not Completed)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        TaskHistoryStatusFilter.values().forEach { filter ->
          val isSelected = statusFilter == filter
          FilterChip(
            selected = isSelected,
            onClick = { statusFilter = filter },
            label = {
              Text(
                when (filter) {
                  TaskHistoryStatusFilter.ALL -> "All Tasks"
                  TaskHistoryStatusFilter.COMPLETED -> "✓ Completed"
                  TaskHistoryStatusFilter.NOT_COMPLETED -> "⏳ Not Completed"
                },
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = when (filter) {
                TaskHistoryStatusFilter.COMPLETED -> Color(0xFF10B981).copy(alpha = 0.25f)
                TaskHistoryStatusFilter.NOT_COMPLETED -> Color(0xFFF59E0B).copy(alpha = 0.25f)
                TaskHistoryStatusFilter.ALL -> MaterialTheme.colorScheme.primaryContainer
              },
              selectedLabelColor = when (filter) {
                TaskHistoryStatusFilter.COMPLETED -> Color(0xFF10B981)
                TaskHistoryStatusFilter.NOT_COMPLETED -> Color(0xFFF59E0B)
                TaskHistoryStatusFilter.ALL -> MaterialTheme.colorScheme.onPrimaryContainer
              }
            ),
            modifier = Modifier.testTag("filter_status_${filter.name.lowercase()}")
          )
        }
      }

      // 3. Date Filter Chips (Scrollable)
      LazyRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        item {
          val isAllSelected = selectedDateFilter == null
          FilterChip(
            selected = isAllSelected,
            onClick = { selectedDateFilter = null },
            label = { Text("All Dates", fontSize = 12.sp, fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Normal) },
            leadingIcon = {
              Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
            },
            modifier = Modifier.testTag("filter_date_all")
          )
        }

        items(availableDates) { date ->
          val isSelected = selectedDateFilter == date
          val label = when (date) {
            today -> "Today"
            yesterday -> "Yesterday"
            else -> date
          }
          FilterChip(
            selected = isSelected,
            onClick = { selectedDateFilter = if (isSelected) null else date },
            label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
            modifier = Modifier.testTag("filter_date_$date")
          )
        }
      }

      // 4. Results Header & Reset Option
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          "Showing ${filteredItems.size} ${if (filteredItems.size == 1) "task" else "tasks"}",
          fontSize = 12.sp,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
          fontWeight = FontWeight.Medium
        )
        if (searchQuery.isNotBlank() || statusFilter != TaskHistoryStatusFilter.ALL || selectedDateFilter != null) {
          TextButton(
            onClick = {
              searchQuery = ""
              statusFilter = TaskHistoryStatusFilter.ALL
              selectedDateFilter = null
            }
          ) {
            Text("Reset Filters", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
          }
        }
      }

      // 5. Tasks List
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (filteredItems.isEmpty()) {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  Icons.Default.FilterList,
                  contentDescription = null,
                  modifier = Modifier.size(44.dp),
                  tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  "No tasks match your filter criteria.",
                  fontWeight = FontWeight.Medium,
                  fontSize = 14.sp,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
              }
            }
          }
        }

        items(filteredItems, key = { "${it.task.id}_${it.date}" }) { item ->
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(
              1.dp,
              if (item.isCompleted) Color(0xFF10B981).copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("history_item_${item.task.id}")
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
            ) {
              // Top row: Date badge & Status chip
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                // Date badge
                val dateLabel = when (item.date) {
                  today -> "Today • ${item.date}"
                  yesterday -> "Yesterday • ${item.date}"
                  else -> item.date
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = dateLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }

                // Completion status badge
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                      if (item.isCompleted) Color(0xFF10B981).copy(alpha = 0.15f)
                      else Color(0xFFF59E0B).copy(alpha = 0.15f)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = if (item.isCompleted) Icons.Default.Check else Icons.Default.Schedule,
                      contentDescription = null,
                      modifier = Modifier.size(12.dp),
                      tint = if (item.isCompleted) Color(0xFF10B981) else Color(0xFFF59E0B)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = if (item.isCompleted) "Completed" else "Not Completed",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (item.isCompleted) Color(0xFF10B981) else Color(0xFFF59E0B)
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              // Task Title
              Text(
                text = item.task.name,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
              )

              // Metrics: Target vs Logged
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                val loggedMins = item.timeSpentSeconds / 60
                val targetMins = item.task.targetTimeMinutes
                Text(
                  text = "⏱ Logged: ${loggedMins}m" + if (targetMins > 0) " / Target: ${targetMins}m" else "",
                  fontSize = 12.sp,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                if (!item.task.reminderTime.isNullOrBlank()) {
                  Text(
                    text = "⏰ Alarm: ${item.task.reminderTime}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }

              // Notes
              if (item.task.noteText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "📝 ${item.task.noteText}",
                  fontSize = 12.sp,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                  maxLines = 2
                )
              }

              // Actions Row
              Spacer(modifier = Modifier.height(10.dp))
              Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
              Spacer(modifier = Modifier.height(8.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                // Toggle completion for this specific date
                OutlinedButton(
                  onClick = {
                    viewModel.toggleTaskCompleteForDate(item.task.id, item.date)
                  },
                  shape = RoundedCornerShape(8.dp),
                  colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (item.isCompleted) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                  )
                ) {
                  Icon(
                    imageVector = if (item.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (item.isCompleted) "Completed ✓" else "Mark Done",
                    fontSize = 12.sp
                  )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  // Move to Next Day
                  IconButton(
                    onClick = { viewModel.moveTaskToNextDay(item.task.id) },
                    modifier = Modifier.testTag("move_task_next_day_${item.task.id}")
                  ) {
                    Icon(
                      Icons.Default.ArrowForwardIos,
                      contentDescription = "Move to Next Day",
                      modifier = Modifier.size(16.dp),
                      tint = MaterialTheme.colorScheme.primary
                    )
                  }

                  // Delete task
                  IconButton(
                    onClick = { viewModel.deleteTask(item.task.id) },
                    modifier = Modifier.testTag("delete_task_${item.task.id}")
                  ) {
                    Icon(
                      Icons.Default.Delete,
                      contentDescription = "Delete Task",
                      tint = Color(0xFFEF4444)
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetsFullScreenPage(
  viewModel: HabitViewModel,
  onBack: () -> Unit
) {
  val presets by viewModel.allTaskPresets.collectAsStateWithLifecycle()
  var newPresetName by remember { mutableStateOf("") }
  var targetMinutes by remember { mutableStateOf("60") }

  Scaffold(
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text("Task Presets", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Add New Preset Template", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            OutlinedTextField(
              value = newPresetName,
              onValueChange = { newPresetName = it },
              label = { Text("Preset Title (e.g. Inorganic NCERT)") },
              modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
              value = targetMinutes,
              onValueChange = { targetMinutes = it },
              label = { Text("Target Minutes") },
              modifier = Modifier.fillMaxWidth()
            )
            Button(
              onClick = {
                if (newPresetName.isNotBlank()) {
                  val mins = targetMinutes.toIntOrNull() ?: 60
                  viewModel.addPreset(newPresetName.trim(), mins)
                  newPresetName = ""
                }
              },
              modifier = Modifier.fillMaxWidth()
            ) {
              Text("Save Preset")
            }
          }
        }
      }

      items(presets, key = { it.id }) { preset ->
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(preset.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
              if (preset.targetTimeMinutes > 0) {
                Text("${preset.targetTimeMinutes} mins", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
              }
            }
            IconButton(onClick = { viewModel.deletePreset(preset.id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444))
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DataFullScreenPage(
  viewModel: HabitViewModel,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  val clipboardManager = remember {
    context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
  }

  var statusMessage by remember { mutableStateOf<String?>(null) }
  var isSuccess by remember { mutableStateOf(true) }
  var isProcessing by remember { mutableStateOf(false) }
  var showPasteInput by remember { mutableStateOf(false) }
  var manualJsonText by remember { mutableStateOf("") }

  val tasks by viewModel.allTasks.collectAsStateWithLifecycle()
  val logs by viewModel.allLogs.collectAsStateWithLifecycle()
  val scores by viewModel.allNeetScores.collectAsStateWithLifecycle()
  val presets by viewModel.allTaskPresets.collectAsStateWithLifecycle()
  val events by viewModel.allPlanEvents.collectAsStateWithLifecycle()
  val notes by viewModel.allNotes.collectAsStateWithLifecycle()
  val chapters by viewModel.allNeetChapters.collectAsStateWithLifecycle()
  val totalMediaFiles = remember(notes) { notes.sumOf { it.getAttachments().size } }

  val exportZipLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/zip")
  ) { uri: Uri? ->
    if (uri != null) {
      coroutineScope.launch {
        isProcessing = true
        try {
          viewModel.exportFullBackupZipToUri(context, uri)
          statusMessage = "Full backup (.zip) with notes, images, PDFs, tasks & progress saved! ✓"
          isSuccess = true
        } catch (e: Exception) {
          statusMessage = "Failed to save backup: ${e.message}"
          isSuccess = false
        } finally {
          isProcessing = false
        }
      }
    }
  }

  val importFileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      coroutineScope.launch {
        isProcessing = true
        try {
          val result = viewModel.importBackupFromUri(context, uri)
          statusMessage = "Restored ${result.totalRecordsCount} records & ${result.mediaRestoredCount} media files (images/PDFs)! ✓"
          isSuccess = true
        } catch (e: Exception) {
          statusMessage = "Failed to import backup: ${e.message}"
          isSuccess = false
        } finally {
          isProcessing = false
        }
      }
    }
  }

  Scaffold(
    topBar = {
      CenterAlignedTopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Data & Database", fontWeight = FontWeight.Bold)
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Status message banner
      item {
        statusMessage?.let { msg ->
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSuccess) Color(0xFF10B981).copy(alpha = 0.15f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
            ),
            border = BorderStroke(1.dp, if (isSuccess) Color(0xFF10B981) else MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (isSuccess) Color(0xFF10B981) else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = if (isSuccess) Color(0xFF10B981) else MaterialTheme.colorScheme.error
              )
            }
          }
        }
      }

      // Live Database Stats
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Database Summary", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              StatPill(label = "Habits", count = tasks.size)
              StatPill(label = "Logs", count = logs.size)
              StatPill(label = "Notes", count = notes.size)
              StatPill(label = "Media", count = totalMediaFiles)
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              StatPill(label = "Chapters", count = chapters.size)
              StatPill(label = "Scores", count = scores.size)
              StatPill(label = "Events", count = events.size)
              StatPill(label = "Presets", count = presets.size)
            }
          }
        }
      }

      // Auto-Sync Calendar Setting Card
      item {
        val autoSyncEnabled by viewModel.autoCalendarSyncEnabled.collectAsStateWithLifecycle()
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Auto-Sync with Calendar",
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Automatically sync scheduled tasks/events to your device calendar in the background.",
                  fontSize = 11.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            androidx.compose.material3.Switch(
              checked = autoSyncEnabled,
              onCheckedChange = { viewModel.setAutoCalendarSyncEnabled(it) },
              colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
              )
            )
          }
        }
      }

      // Export Backup Card
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.FileUpload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Export Backup", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(
              "Export everything — notes with images & PDFs, tasks, progress logs, NEET chapters & scores, presets, AI chats & preferences — into a single backup archive.",
              fontSize = 12.sp,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            Button(
              onClick = {
                exportZipLauncher.launch("Habit_Tracker_Full_Backup_${DateUtils.today()}.zip")
              },
              enabled = !isProcessing,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("export_full_zip_btn"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save Full Backup (.zip)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = {
                  coroutineScope.launch {
                    isProcessing = true
                    try {
                      val zipFile = viewModel.exportFullBackupZipToCacheFile(context)
                      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
                      val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Habit Tracker Full Backup")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                      }
                      context.startActivity(Intent.createChooser(sendIntent, "Share Full Backup (.zip)"))
                      statusMessage = "Full ZIP backup ready to share! ✓"
                      isSuccess = true
                    } catch (e: Exception) {
                      statusMessage = "Export failed: ${e.message}"
                      isSuccess = false
                    } finally {
                      isProcessing = false
                    }
                  }
                },
                enabled = !isProcessing,
                modifier = Modifier
                  .weight(1f)
                  .testTag("export_share_btn"),
                shape = RoundedCornerShape(10.dp)
              ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share .zip", fontSize = 12.sp)
              }

              OutlinedButton(
                onClick = {
                  coroutineScope.launch {
                    try {
                      val json = viewModel.exportDataToJson()
                      val clip = ClipData.newPlainText("Habit_Tracker_Backup", json)
                      clipboardManager?.setPrimaryClip(clip)
                      statusMessage = "Backup JSON copied to clipboard! ✓"
                      isSuccess = true
                    } catch (e: Exception) {
                      statusMessage = "Copy failed: ${e.message}"
                      isSuccess = false
                    }
                  }
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("export_copy_btn"),
                shape = RoundedCornerShape(10.dp)
              ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy JSON", fontSize = 12.sp)
              }
            }
          }
        }
      }

      // Import Backup & Restore Card
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
          border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f))
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.FileDownload,
                contentDescription = null,
                tint = Color(0xFF10B981),
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Import & Restore Data", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(
              "Restore everything — notes, images, PDFs, tasks, logs, NEET chapters, scores & preferences — from a .zip backup, .json file, or clipboard.",
              fontSize = 12.sp,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = {
                  importFileLauncher.launch(arrayOf("application/zip", "application/json", "*/*"))
                },
                enabled = !isProcessing,
                modifier = Modifier
                  .weight(1f)
                  .testTag("import_file_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                shape = RoundedCornerShape(10.dp)
              ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import .zip / .json", fontSize = 12.sp, color = Color.White)
              }

              OutlinedButton(
                onClick = {
                  coroutineScope.launch {
                    isProcessing = true
                    try {
                      val clipData = clipboardManager?.primaryClip
                      val clipText = if (clipData != null && clipData.itemCount > 0) {
                        clipData.getItemAt(0).text?.toString() ?: ""
                      } else ""

                      if (clipText.isNotBlank()) {
                        val count = viewModel.importDataFromJson(clipText)
                        statusMessage = "Successfully restored $count records from clipboard! ✓"
                        isSuccess = true
                      } else {
                        statusMessage = "Clipboard is empty! Copy your JSON backup first."
                        isSuccess = false
                      }
                    } catch (e: Exception) {
                      statusMessage = "Import failed: ${e.message}"
                      isSuccess = false
                    } finally {
                      isProcessing = false
                    }
                  }
                },
                enabled = !isProcessing,
                modifier = Modifier
                  .weight(1f)
                  .testTag("import_paste_btn"),
                shape = RoundedCornerShape(10.dp)
              ) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Paste JSON", fontSize = 12.sp)
              }
            }

            // Expandable raw JSON paste input
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { showPasteInput = !showPasteInput }
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = if (showPasteInput) "▲ Hide manual text input" else "▼ Or paste raw JSON text manually",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
              )
            }

            if (showPasteInput) {
              OutlinedTextField(
                value = manualJsonText,
                onValueChange = { manualJsonText = it },
                label = { Text("Paste Backup JSON Text") },
                placeholder = { Text("{\"tasks\": [...], \"logs\": [...]}") },
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 90.dp, max = 150.dp)
                  .testTag("manual_json_input"),
                shape = RoundedCornerShape(10.dp)
              )
              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = {
                  if (manualJsonText.isNotBlank()) {
                    coroutineScope.launch {
                      isProcessing = true
                      try {
                        val count = viewModel.importDataFromJson(manualJsonText)
                        statusMessage = "Successfully imported $count records! ✓"
                        isSuccess = true
                        manualJsonText = ""
                        showPasteInput = false
                      } catch (e: Exception) {
                        statusMessage = "Invalid JSON: ${e.message}"
                        isSuccess = false
                      } finally {
                        isProcessing = false
                      }
                    }
                  }
                },
                enabled = manualJsonText.isNotBlank() && !isProcessing,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("import_manual_text_btn"),
                shape = RoundedCornerShape(10.dp)
              ) {
                Text("Import Pasted JSON")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatPill(label: String, count: Int) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
      .padding(horizontal = 8.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = count.toString(),
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.primary
      )
      Text(
        text = label,
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
      )
    }
  }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarSyncFullScreenPage(
  viewModel: HabitViewModel,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  var statusMessage by remember { mutableStateOf("Manage two-way sync between your app tasks and device phone calendar. Imported phone events are kept separate from AI Task Allocations.") }
  var isProcessing by remember { mutableStateOf(false) }
  val userTasksCount by viewModel.userTasksCount.collectAsStateWithLifecycle()
  val importedCalendarCount by viewModel.importedCalendarTasksCount.collectAsStateWithLifecycle()

  val importedGoogleTasksCount by viewModel.importedGoogleTasksCount.collectAsStateWithLifecycle()
  val autoGoogleTasksSync by viewModel.autoGoogleTasksSyncEnabled.collectAsStateWithLifecycle()
  val lastGoogleTasksSyncAt by viewModel.lastGoogleTasksSyncAt.collectAsStateWithLifecycle()
  var connectedGoogleEmail by remember { mutableStateOf(GoogleTasksSyncManager.getConnectedEmail(context)) }
  var googleStatusMessage by remember { mutableStateOf("Connect with Google to import your open Google Tasks into Tracker. Imported tasks stay separate from Phone Calendar and AI Task Allocations.") }
  var isGoogleBusy by remember { mutableStateOf(false) }

  val lastSyncLabel = remember(lastGoogleTasksSyncAt) {
    if (lastGoogleTasksSyncAt > 0L) {
      val fmt = java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault())
      "Last synced: ${fmt.format(java.util.Date(lastGoogleTasksSyncAt))}"
    } else {
      "Not synced yet"
    }
  }

  val googleSignInLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    val signInRes = GoogleTasksSyncManager.handleSignInResult(result.data)
    signInRes.onSuccess { account ->
      connectedGoogleEmail = account.email
      if (autoGoogleTasksSync) {
        isGoogleBusy = true
        googleStatusMessage = "Connected as ${account.email ?: "Google user"}. Auto-syncing tasks..."
        viewModel.importGoogleTasks { res ->
          res.onSuccess { count ->
            googleStatusMessage = "Connected & synced $count new Google Task(s) to Tracker."
          }.onFailure { err ->
            googleStatusMessage = err.message ?: "Connected, but initial auto-sync failed."
          }
          isGoogleBusy = false
        }
      } else {
        googleStatusMessage = "Connected as ${account.email ?: "Google user"}. Tap Import or enable Auto-Sync."
      }
    }.onFailure { err ->
      googleStatusMessage = err.message ?: "Google Sign-In cancelled or failed."
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            "Calendar & Tasks Sync",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("calendar_sync_back_btn")) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(16.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(10.dp))
            Text("Two-Way Calendar Integration", fontWeight = FontWeight.Bold, fontSize = 16.sp)
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(statusMessage, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ) {
              Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text("User Tasks", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                Text("$userTasksCount", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
              }
            }
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
            ) {
              Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text("Imported Events", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                Text("$importedCalendarCount", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
              }
            }
          }
        }
      }

      // 1. Export User Tasks to Phone Calendar
      Button(
        onClick = {
          isProcessing = true
          viewModel.syncAllTasksToCalendar { count ->
            statusMessage = "Exported $count user-created tasks to phone calendar."
            isProcessing = false
          }
        },
        enabled = !isProcessing,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("sync_all_to_calendar_btn"),
        shape = RoundedCornerShape(14.dp)
      ) {
        Icon(Icons.Default.FileUpload, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Export User Tasks to Phone Calendar")
      }

      // 2. Import Phone Calendar Events to App
      Button(
        onClick = {
          isProcessing = true
          viewModel.importCalendarEvents { count ->
            statusMessage = "Imported $count new phone calendar events into your schedule. They are excluded from AI Task Allocations."
            isProcessing = false
          }
        },
        enabled = !isProcessing,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("import_calendar_to_app_btn"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
      ) {
        Icon(Icons.Default.FileDownload, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Import Phone Calendar Events to App")
      }

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Cleanup Controls",
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
        modifier = Modifier.padding(horizontal = 4.dp)
      )

      // 3. Remove Exported Events from Phone Calendar
      OutlinedButton(
        onClick = {
          isProcessing = true
          viewModel.removeAllExportedCalendarEvents { count ->
            statusMessage = "Removed $count exported app events from your phone calendar."
            isProcessing = false
          }
        },
        enabled = !isProcessing,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("remove_exported_calendar_btn"),
        shape = RoundedCornerShape(14.dp)
      ) {
        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Remove Exported Events from Phone Calendar", color = MaterialTheme.colorScheme.error)
      }

      // 4. Remove Imported Calendar Tasks from App
      OutlinedButton(
        onClick = {
          isProcessing = true
          viewModel.removeAllImportedCalendarTasks { count ->
            statusMessage = "Removed $count imported phone calendar tasks from Tracker, Planner & Analytics."
            isProcessing = false
          }
        },
        enabled = !isProcessing,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("remove_imported_calendar_btn"),
        shape = RoundedCornerShape(14.dp)
      ) {
        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Remove Imported Calendar Tasks from App", color = MaterialTheme.colorScheme.error)
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Google Tasks Official OAuth Sync Section
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Default.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(10.dp))
              Text("Google Tasks Sync", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ) {
              Text(
                text = "$importedGoogleTasksCount imported",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }

          Text(
            text = googleStatusMessage,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
          )

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  val next = !autoGoogleTasksSync
                  viewModel.setAutoGoogleTasksSyncEnabled(next)
                  googleStatusMessage = if (next) {
                    if (!connectedGoogleEmail.isNullOrBlank()) {
                      "Auto-sync enabled. Syncing Google Tasks with Tracker..."
                    } else {
                      "Auto-sync enabled. Connect your Google account to start syncing."
                    }
                  } else {
                    "Auto-sync paused. You can still import manually anytime."
                  }
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = "Auto-Sync with Tracker",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }
                Text(
                  text = "Imports new Google Tasks on app open & every 10 min • $lastSyncLabel",
                  fontSize = 11.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Switch(
                checked = autoGoogleTasksSync,
                onCheckedChange = { enabled ->
                  viewModel.setAutoGoogleTasksSyncEnabled(enabled)
                  googleStatusMessage = if (enabled) {
                    if (!connectedGoogleEmail.isNullOrBlank()) {
                      "Auto-sync enabled. Syncing Google Tasks with Tracker..."
                    } else {
                      "Auto-sync enabled. Connect your Google account to start syncing."
                    }
                  } else {
                    "Auto-sync paused. You can still import manually anytime."
                  }
                },
                modifier = Modifier.testTag("google_tasks_autosync_switch")
              )
            }
          }

          if (!connectedGoogleEmail.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                  text = connectedGoogleEmail ?: "",
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  modifier = Modifier.weight(1f)
                )
              }
            }
          }

          if (connectedGoogleEmail.isNullOrBlank()) {
            Button(
              onClick = { googleSignInLauncher.launch(GoogleTasksSyncManager.getSignInIntent(context)) },
              enabled = !isGoogleBusy,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("google_tasks_connect_btn"),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Default.AccountCircle, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Connect Google Account")
            }
          } else {
            OutlinedButton(
              onClick = {
                isGoogleBusy = true
                viewModel.disconnectGoogleTasks {
                  connectedGoogleEmail = null
                  googleStatusMessage = "Disconnected Google account. Imported tasks remain until removed."
                  isGoogleBusy = false
                }
              },
              enabled = !isGoogleBusy,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("google_tasks_disconnect_btn"),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Default.LinkOff, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Disconnect Google Account")
            }
          }

          Button(
            onClick = {
              isGoogleBusy = true
              viewModel.importGoogleTasks { result ->
                result.onSuccess { count ->
                  googleStatusMessage = if (count > 0) {
                    "Imported $count new Google Task(s). Excluded from AI Task Allocations."
                  } else {
                    "All open Google Tasks are already imported."
                  }
                }.onFailure { err ->
                  googleStatusMessage = err.message ?: "Could not import Google Tasks."
                }
                isGoogleBusy = false
              }
            },
            enabled = !isGoogleBusy && !connectedGoogleEmail.isNullOrBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("google_tasks_import_btn"),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(Icons.Default.FileDownload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Import Google Tasks to App")
          }

          OutlinedButton(
            onClick = {
              isGoogleBusy = true
              viewModel.removeAllImportedGoogleTasks { count ->
                googleStatusMessage = "Removed $count imported Google Task(s) from Tracker, Planner & Analytics."
                isGoogleBusy = false
              }
            },
            enabled = !isGoogleBusy && importedGoogleTasksCount > 0,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("google_tasks_remove_btn"),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Remove Imported Google Tasks from App", color = MaterialTheme.colorScheme.error)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceSettingsFullScreenPage(
  viewModel: HabitViewModel,
  onBack: () -> Unit
) {
  val wakeWordEnabled by viewModel.isWakeWordEnabled.collectAsStateWithLifecycle()
  val autoListenEnabled by viewModel.isAutoListenEnabled.collectAsStateWithLifecycle()
  val confirmDeletion by viewModel.requireConfirmationForDeletion.collectAsStateWithLifecycle()

  Scaffold(
    topBar = {
      CenterAlignedTopAppBar(
        title = { Text("Voice Settings & Triggers", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(16.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Trigger & Listening Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Wake-Word Detection", fontWeight = FontWeight.SemiBold)
              Text("Enable background hands-free activation trigger", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(
              checked = wakeWordEnabled,
              onCheckedChange = { viewModel.setWakeWordEnabled(it) }
            )
          }

          Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Auto-Listen on Startup", fontWeight = FontWeight.SemiBold)
              Text("Automatically open voice assistant listening prompt when tracker opens", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(
              checked = autoListenEnabled,
              onCheckedChange = { viewModel.setAutoListenEnabled(it) }
            )
          }

          Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Confirm Before Destructive Actions", fontWeight = FontWeight.SemiBold)
              Text("Ask for confirmation before deleting tasks or chapters by voice", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(
              checked = confirmDeletion,
              onCheckedChange = { viewModel.setRequireConfirmationForDeletion(it) }
            )
          }
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Supported Voice Commands Guide", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text("• Create Task: \"Create a task for today named Physics\" or \"Create task on 3 January named Chemistry\"", style = MaterialTheme.typography.bodySmall)
          Text("• Task Timers: \"Start timer for Physics\", \"Pause timer\", \"Resume timer\", \"Stop timer\"", style = MaterialTheme.typography.bodySmall)
          Text("• Mark Study Activity: \"Mark chapter completed for Cell\", \"Mark pyq done for Kinematics\", \"Mark exercise done for Optics\", \"Mark assertion reason done for Genetics\"", style = MaterialTheme.typography.bodySmall)
          Text("• Create Notes: \"Create a note in Morphology to remember floral formula\"", style = MaterialTheme.typography.bodySmall)
          Text("• Delete & Smart Stats: \"Delete task Physics\" (prompts confirmation), \"Check today's progress\" (reports chapters, PYQ, A&R, exercise & task counts), \"View pending tasks\", \"Check study time\"", style = MaterialTheme.typography.bodySmall)
        }
      }
    }
  }
}
