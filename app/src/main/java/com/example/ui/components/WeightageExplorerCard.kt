package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.util.ChapterWeightage
import com.example.util.NeetWeightageKnowledge
import com.example.util.WeightagePriority
import com.example.util.WeightageTrend
import com.example.util.WeightageWindow
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeightageExplorerCard(
  selectedWindow: WeightageWindow,
  onWindowSelected: (WeightageWindow) -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedSubject by remember { mutableStateOf("All") }
  var expandedChapterKey by remember { mutableStateOf<String?>(null) }
  var showAllChapters by remember { mutableStateOf(false) }

  val chapters = remember(selectedSubject, selectedWindow) {
    NeetWeightageKnowledge.forSubject(selectedSubject, selectedWindow)
  }
  val displayed = remember(chapters, showAllChapters) {
    if (showAllChapters) chapters else chapters.take(8)
  }
  val estimatedMarks = remember(selectedSubject, selectedWindow) {
    NeetWeightageKnowledge.totalEstimatedMarks(selectedSubject, selectedWindow)
  }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Analytics,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Historical Weightage Pattern",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "${selectedWindow.yearsLabel} • ~${estimatedMarks} marks across ${chapters.size} chapters",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      // 5Y / 10Y / 15Y Window Switcher
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        WeightageWindow.values().forEach { win ->
          val active = win == selectedWindow
          Box(
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 40.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
              .clickable { onWindowSelected(win) }
              .testTag("weightage_window_${win.shortLabel.lowercase(Locale.ROOT)}"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = win.label,
              fontSize = 11.5.sp,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1
            )
          }
        }
      }

      // Subject Filter Chips
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        listOf("All", "Physics", "Chemistry", "Botany", "Zoology").forEach { subj ->
          FilterChip(
            selected = selectedSubject == subj,
            onClick = {
              selectedSubject = subj
              showAllChapters = false
            },
            label = { Text(subj, fontSize = 11.sp) },
            shape = RoundedCornerShape(8.dp)
          )
        }
      }

      // Expandable Chapter Rows with Topic-Wise Breakdown
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        displayed.forEach { ch ->
          val key = "${ch.subject}:${ch.chapterName}"
          val expanded = expandedChapterKey == key
          WeightageChapterRow(
            chapter = ch,
            window = selectedWindow,
            expanded = expanded,
            onClick = {
              expandedChapterKey = if (expanded) null else key
            }
          )
        }
      }

      if (chapters.size > 8) {
        TextButton(
          onClick = { showAllChapters = !showAllChapters },
          modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
          Text(
            text = if (showAllChapters) "Show Top 8 Chapters" else "Show All ${chapters.size} Chapters",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
          )
        }
      }
    }
  }
}

@Composable
private fun WeightageChapterRow(
  chapter: ChapterWeightage,
  window: WeightageWindow,
  expanded: Boolean,
  onClick: () -> Unit
) {
  val priority = chapter.priority(window)
  val badgeColor = Color(priority.badgeHex)
  val trend = chapter.trend()
  val trendColor = when (trend) {
    WeightageTrend.RISING -> Color(0xFF059669)
    WeightageTrend.DECLINING -> Color(0xFFD97706)
    WeightageTrend.STEADY -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (expanded) 0.42f else 0.24f))
      .border(
        width = 1.dp,
        color = if (expanded) badgeColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
        shape = RoundedCornerShape(10.dp)
      )
      .clickable { onClick() }
      .padding(horizontal = 10.dp, vertical = 8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = chapter.chapterName,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = chapter.subject,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "• ${String.format(Locale.getDefault(), "%.1f", chapter.avgQuestions(window))} Qs (~${chapter.avgMarks(window)}m)",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "${trend.arrow} ${trend.label}",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = trendColor
          )
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      Surface(
        shape = RoundedCornerShape(6.dp),
        color = badgeColor.copy(alpha = 0.14f)
      ) {
        Text(
          text = when (priority) {
            WeightagePriority.HIGH -> "High"
            WeightagePriority.MEDIUM -> "Med"
            WeightagePriority.LOW -> "Cover"
          },
          fontSize = 9.5.sp,
          fontWeight = FontWeight.Bold,
          color = badgeColor,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
      }

      Icon(
        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
        contentDescription = if (expanded) "Collapse topics" else "Expand topics",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp)
      )
    }

    AnimatedVisibility(visible = expanded) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        // 5Y / 10Y / 15Y comparison line
        Text(
          text = "Avg Qs comparison — 5Y: ${String.format(Locale.getDefault(), "%.1f", chapter.avgQuestions5Y)}  |  10Y: ${String.format(Locale.getDefault(), "%.1f", chapter.avgQuestions10Y)}  |  15Y: ${String.format(Locale.getDefault(), "%.1f", chapter.avgQuestions15Y)}",
          fontSize = 10.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        chapter.topics.forEach { topic ->
          val pct = topic.shareFor(window)
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = topic.topicName,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
              )
              Text(
                text = "$pct%",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor
              )
            }
            LinearProgressIndicator(
              progress = (pct / 100f).coerceIn(0f, 1f),
              modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
              color = badgeColor,
              trackColor = badgeColor.copy(alpha = 0.14f)
            )
            Text(
              text = topic.tip,
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}
