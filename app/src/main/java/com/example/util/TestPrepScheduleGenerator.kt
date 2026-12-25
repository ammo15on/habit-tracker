package com.example.util

import com.example.data.model.HabitTask
import com.example.data.model.NeetChapter
import com.example.data.model.NeetTestScore
import com.example.data.model.NoteEntity
import com.example.ui.SubjectTimeBreakdown
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class GeneratedStudyBlock(
  val date: String,
  val startMinutes: Int, // 0..1439
  val durationMinutes: Int,
  val title: String,
  val chapterName: String,
  val subject: String,
  val priority: WeightagePriority,
  val avgMarks: Int,
  val reason: String
)

data class GeneratedPrepPlan(
  val testName: String,
  val startDate: String,
  val testDate: String,
  val window: WeightageWindow,
  val daysCount: Int,
  val blocks: List<GeneratedStudyBlock>,
  val highPriorityCount: Int,
  val mediumPriorityCount: Int,
  val coverageCount: Int,
  val totalSyllabusChapters: Int,
  val coveredSyllabusChapters: Int,
  val unscheduledOverflowCount: Int
)

/**
 * Offline Multi-Source Test Preparation Schedule Generator.
 * Analyzes NEET historical weightage (5Y/10Y/15Y), chapter mastery flags (PYQ/A&R/Exercise/NCERT),
 * Notes coverage, Mock test weak subjects, Subject time logs, AND existing daily tasks
 * to arrange actionable study blocks in open 24-hour slots until test day arrives.
 */
object TestPrepScheduleGenerator {

  private const val MINUTES_PER_DAY = 24 * 60

  private data class ChapterNeedProfile(
    val weightage: ChapterWeightage,
    val priority: WeightagePriority,
    val avgMarks: Int,
    val compositeScore: Int,
    val isCompleted: Boolean,
    val isPyqDone: Boolean,
    val isExerciseDone: Boolean,
    val isArDone: Boolean,
    val ncertReads: Int,
    val noteCount: Int,
    val reasonSummary: String
  )

  private data class CandidateTask(
    val title: String,
    val chapterName: String,
    val subject: String,
    val priority: WeightagePriority,
    val avgMarks: Int,
    val durationMinutes: Int,
    val sortWeight: Int,
    val reason: String,
    val preferLateDay: Boolean = false
  )

  private fun daysBetweenInclusive(startIso: String, endIso: String): List<String> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val start = try { sdf.parse(startIso) } catch (_: Exception) { null } ?: return listOf(startIso)
    val end = try { sdf.parse(endIso) } catch (_: Exception) { null } ?: return listOf(startIso)
    if (end.before(start)) return listOf(startIso)

    val cal = Calendar.getInstance()
    cal.time = start
    val list = mutableListOf<String>()
    var guard = 0
    while (!cal.time.after(end) && guard < 120) {
      list.add(sdf.format(cal.time))
      cal.add(Calendar.DAY_OF_YEAR, 1)
      guard++
    }
    return list.ifEmpty { listOf(startIso) }
  }

  private fun dayOfWeekIdx(isoDate: String): Int {
    return try {
      DateUtils.getDayOfWeekIndex(isoDate)
    } catch (_: Exception) {
      0
    }
  }

  private fun busyIntervalsForDate(existingTasks: List<HabitTask>, date: String): List<Pair<Int, Int>> {
    val dow = dayOfWeekIdx(date)
    return existingTasks
      .filter { !it.isDeleted && !it.isArchived && it.isScheduledFor(date, dow) && it.scheduledStartMinutes != null }
      .map { task ->
        val s = (task.scheduledStartMinutes ?: 0).coerceIn(0, MINUTES_PER_DAY - 1)
        val dur = task.targetTimeMinutes.let { if (it > 0) it else 45 }.coerceIn(15, 720)
        s to (s + dur).coerceAtMost(MINUTES_PER_DAY)
      }
      .sortedBy { it.first }
  }

  private fun findOpenSlot(
    busy: MutableList<Pair<Int, Int>>,
    dayStartMin: Int,
    dayEndMin: Int,
    durationMin: Int,
    gapMin: Int = 10
  ): Int? {
    val sorted = busy.sortedBy { it.first }
    var cursor = dayStartMin.coerceIn(0, MINUTES_PER_DAY - durationMin)
    val endLimit = dayEndMin.coerceIn(cursor + 15, MINUTES_PER_DAY)

    for ((bs, be) in sorted) {
      if (be <= cursor) continue
      if (bs >= cursor + durationMin) {
        // Fits before this busy block
        busy.add(cursor to (cursor + durationMin))
        return cursor
      }
      // Advance past busy block plus a small breathing gap
      cursor = (be + gapMin).coerceAtLeast(cursor)
      if (cursor + durationMin > endLimit) return null
    }
    return if (cursor + durationMin <= endLimit) {
      busy.add(cursor to (cursor + durationMin))
      cursor
    } else null
  }

  fun generatePlan(
    testName: String,
    startDate: String,
    testDate: String,
    syllabusChapters: List<ChapterWeightage>,
    window: WeightageWindow,
    userChapters: List<NeetChapter>,
    allNotes: List<NoteEntity>,
    testScores: List<NeetTestScore>,
    subjectTimes: List<SubjectTimeBreakdown>,
    existingTasks: List<HabitTask>,
    studyStartMinutes: Int = 6 * 60, // 06:00 AM
    studyEndMinutes: Int = 22 * 60 + 30 // 10:30 PM
  ): GeneratedPrepPlan {
    val allDates = daysBetweenInclusive(startDate, testDate)
    // Prep up to the day BEFORE test day when there are >= 2 days, otherwise use today
    val prepDates = if (allDates.size > 1) allDates.dropLast(1) else allDates

    val latestScore = testScores.maxByOrNull { it.date }
    val weakSubject = if (latestScore != null) {
      listOf(
        "Physics" to latestScore.physicsScore,
        "Chemistry" to latestScore.chemistryScore,
        "Botany" to latestScore.botanyScore,
        "Zoology" to latestScore.zoologyScore
      ).minByOrNull { it.second }?.first
    } else {
      subjectTimes.filter { it.name != "Habits & Tasks" }.minByOrNull { it.seconds }?.name
    }

    val activeNotes = allNotes.filter { !it.isDeleted }
    val chaptersToCover = syllabusChapters.distinctBy { "${it.subject}:${it.chapterName}" }

    val profiles = chaptersToCover.map { w ->
      val matchedUser = userChapters.firstOrNull {
        it.name.equals(w.chapterName, ignoreCase = true) ||
          NeetWeightageKnowledge.matchChapter(it.name, it.subject)?.chapterName == w.chapterName
      }
      val notesCount = activeNotes.count { n ->
        (matchedUser != null && n.chapterId == matchedUser.id) ||
          n.chapterName.equals(w.chapterName, ignoreCase = true) ||
          n.title.contains(w.chapterName, ignoreCase = true)
      }
      val isCompleted = matchedUser?.isCompleted ?: false
      val isPyq = matchedUser?.isPyqDone ?: false
      val isEx = matchedUser?.isExerciseDone ?: false
      val isAr = matchedUser?.isArDone ?: false
      val ncert = matchedUser?.ncertReadCount ?: 0

      val priority = w.priority(window)
      val marks = w.avgMarks(window)

      var score = (marks * 5)
      val reasons = mutableListOf<String>()
      reasons.add("~${marks}m/${window.shortLabel}")
      if (w.trend() == WeightageTrend.RISING) {
        score += 12
        reasons.add("Rising ↑")
      }
      if (!isCompleted) {
        score += 28
        reasons.add("Incomplete")
      }
      if (!isPyq) {
        score += 18
        reasons.add("PYQs left")
      }
      if (!isAr) score += 10
      if (ncert == 0) {
        score += 12
        reasons.add("0 NCERT")
      }
      if (notesCount == 0) {
        score += 8
        reasons.add("No notes")
      } else {
        reasons.add("$notesCount note(s)")
      }
      if (weakSubject != null && w.subject.equals(weakSubject, ignoreCase = true)) {
        score += 16
        reasons.add("Weak mock subj.")
      }

      ChapterNeedProfile(
        weightage = w,
        priority = priority,
        avgMarks = marks,
        compositeScore = score,
        isCompleted = isCompleted,
        isPyqDone = isPyq,
        isExerciseDone = isEx,
        isArDone = isAr,
        ncertReads = ncert,
        noteCount = notesCount,
        reasonSummary = reasons.joinToString(" • ")
      )
    }.sortedByDescending { it.compositeScore }

    // Build concrete, actionable tasks per chapter:
    // High-priority gets multi-phase mastery blocks; Medium gets balanced blocks;
    // Low-weightage ALWAYS gets guaranteed Coverage blocks so zero chapters are skipped.
    val taskQueue = mutableListOf<CandidateTask>()

    for (p in profiles) {
      val chName = p.weightage.chapterName
      val topTopic = p.weightage.topics.maxByOrNull { it.shareFor(window) }?.topicName ?: "Core Concepts"
      val tag = when (p.priority) {
        WeightagePriority.HIGH -> "[High]"
        WeightagePriority.MEDIUM -> "[Medium]"
        WeightagePriority.LOW -> "[Coverage]"
      }

      when (p.priority) {
        WeightagePriority.HIGH -> {
          val coreTitle = if (!p.isCompleted) {
            "$tag Learn + Notes: $chName ($topTopic)"
          } else {
            "$tag Deep Revise: $chName ($topTopic)"
          }
          taskQueue.add(
            CandidateTask(
              title = coreTitle,
              chapterName = chName,
              subject = p.weightage.subject,
              priority = p.priority,
              avgMarks = p.avgMarks,
              durationMinutes = if (!p.isCompleted) 90 else 60,
              sortWeight = p.compositeScore + 40,
              reason = p.reasonSummary
            )
          )
          taskQueue.add(
            CandidateTask(
              title = "$tag Solve 40 PYQs + Errors: $chName",
              chapterName = chName,
              subject = p.weightage.subject,
              priority = p.priority,
              avgMarks = p.avgMarks,
              durationMinutes = 60,
              sortWeight = p.compositeScore + 25,
              reason = "High-yield drill • ${p.reasonSummary}"
            )
          )
          if (!p.isArDone || p.ncertReads < 2) {
            taskQueue.add(
              CandidateTask(
                title = "$tag NCERT Active Recall & A&R: $chName",
                chapterName = chName,
                subject = p.weightage.subject,
                priority = p.priority,
                avgMarks = p.avgMarks,
                durationMinutes = 45,
                sortWeight = p.compositeScore,
                reason = "Lock accuracy • ${p.reasonSummary}",
                preferLateDay = true
              )
            )
          }
        }
        WeightagePriority.MEDIUM -> {
          val coreTitle = if (!p.isCompleted) {
            "$tag Study & Key Formulas: $chName ($topTopic)"
          } else {
            "$tag Revise Summary: $chName ($topTopic)"
          }
          taskQueue.add(
            CandidateTask(
              title = coreTitle,
              chapterName = chName,
              subject = p.weightage.subject,
              priority = p.priority,
              avgMarks = p.avgMarks,
              durationMinutes = if (!p.isCompleted) 60 else 45,
              sortWeight = p.compositeScore + 15,
              reason = p.reasonSummary
            )
          )
          if (!p.isPyqDone || prepDates.size >= 4) {
            taskQueue.add(
              CandidateTask(
                title = "$tag 25 PYQs Practice: $chName",
                chapterName = chName,
                subject = p.weightage.subject,
                priority = p.priority,
                avgMarks = p.avgMarks,
                durationMinutes = 45,
                sortWeight = p.compositeScore,
                reason = "Exam drill • ${p.reasonSummary}"
              )
            )
          }
        }
        WeightagePriority.LOW -> {
          // NEVER ignore low-weightage chapters — guarantee every one gets coverage!
          taskQueue.add(
            CandidateTask(
              title = "$tag Rapid NCERT & 15 PYQs: $chName",
              chapterName = chName,
              subject = p.weightage.subject,
              priority = p.priority,
              avgMarks = p.avgMarks,
              durationMinutes = if (!p.isCompleted) 45 else 35,
              sortWeight = p.compositeScore,
              reason = "Full syllabus coverage • ${p.reasonSummary}"
            )
          )
        }
      }
    }

    // Add final-day consolidation sweep when at least 2 prep days exist
    val finalDate = prepDates.last()
    val consolidationTasks = mutableListOf<CandidateTask>()
    if (prepDates.size >= 2) {
      val topNames = profiles.take(3).joinToString(", ") { it.weightage.chapterName }
      consolidationTasks.add(
        CandidateTask(
          title = "[High] Final Mock / Timed Recall: $testName",
          chapterName = "Full Syllabus",
          subject = "Mixed",
          priority = WeightagePriority.HIGH,
          avgMarks = profiles.sumOf { it.avgMarks },
          durationMinutes = 60,
          sortWeight = 999,
          reason = "Simulate test conditions covering $topNames"
        )
      )
      consolidationTasks.add(
        CandidateTask(
          title = "[Coverage] Formula Sheet & Error Diary Sweep",
          chapterName = "Error Review",
          subject = "Mixed",
          priority = WeightagePriority.LOW,
          avgMarks = 0,
          durationMinutes = 45,
          sortWeight = 998,
          reason = "Final calm review of tricky exceptions & mistakes"
        )
      )
    }

    // Round-robin distribution across prep days, keeping busy existing slots untouched!
    val busyByDate = prepDates.associateWith { busyIntervalsForDate(existingTasks, it).toMutableList() }
    val placedBlocks = mutableListOf<GeneratedStudyBlock>()
    val coveredChapters = mutableSetOf<String>()
    var overflow = 0

    // Guarantee coverage: sort so at least 1 task per chapter goes out early (High first, then Medium, then Low),
    // followed by deeper second/third passes for High & Medium.
    val firstPass = mutableListOf<CandidateTask>()
    val extraPass = mutableListOf<CandidateTask>()
    val seenFirst = mutableSetOf<String>()
    taskQueue.sortedByDescending { it.sortWeight }.forEach { task ->
      if (seenFirst.add(task.chapterName)) {
        firstPass.add(task)
      } else {
        extraPass.add(task)
      }
    }
    val orderedTasks = firstPass + extraPass

    val activeDatesForCore = if (prepDates.size >= 3) prepDates.dropLast(1) else prepDates
    var dayCursor = 0

    for (task in orderedTasks) {
      var placed = false
      // Try starting at round-robin day, then search remaining days to avoid collisions with existing tasks
      for (offset in activeDatesForCore.indices) {
        val d = activeDatesForCore[(dayCursor + offset) % activeDatesForCore.size]
        val busy = busyByDate[d] ?: continue
        val slot = findOpenSlot(busy, studyStartMinutes, studyEndMinutes, task.durationMinutes)
        if (slot != null) {
          placedBlocks.add(
            GeneratedStudyBlock(
              date = d,
              startMinutes = slot,
              durationMinutes = task.durationMinutes,
              title = task.title,
              chapterName = task.chapterName,
              subject = task.subject,
              priority = task.priority,
              avgMarks = task.avgMarks,
              reason = task.reason
            )
          )
          coveredChapters.add(task.chapterName)
          dayCursor = (dayCursor + 1) % activeDatesForCore.size
          placed = true
          break
        }
      }
      // Fallback: try final prep day if core days are full around existing tasks
      if (!placed && finalDate !in activeDatesForCore) {
        val busy = busyByDate[finalDate]
        val slot = busy?.let { findOpenSlot(it, studyStartMinutes, studyEndMinutes, task.durationMinutes) }
        if (slot != null) {
          placedBlocks.add(
            GeneratedStudyBlock(
              date = finalDate,
              startMinutes = slot,
              durationMinutes = task.durationMinutes,
              title = task.title,
              chapterName = task.chapterName,
              subject = task.subject,
              priority = task.priority,
              avgMarks = task.avgMarks,
              reason = task.reason
            )
          )
          coveredChapters.add(task.chapterName)
          placed = true
        }
      }
      if (!placed) overflow++
    }

    // Place final consolidation blocks
    val finalBusy = busyByDate[finalDate]
    if (finalBusy != null) {
      for (ct in consolidationTasks) {
        val slot = findOpenSlot(finalBusy, studyStartMinutes, studyEndMinutes, ct.durationMinutes)
        if (slot != null) {
          placedBlocks.add(
            GeneratedStudyBlock(
              date = finalDate,
              startMinutes = slot,
              durationMinutes = ct.durationMinutes,
              title = ct.title,
              chapterName = ct.chapterName,
              subject = ct.subject,
              priority = ct.priority,
              avgMarks = ct.avgMarks,
              reason = ct.reason
            )
          )
        }
      }
    }

    val sortedBlocks = placedBlocks.sortedWith(compareBy<GeneratedStudyBlock> { it.date }.thenBy { it.startMinutes })
    val syllabusCoveredCount = chaptersToCover.count { it.chapterName in coveredChapters }

    return GeneratedPrepPlan(
      testName = testName.ifBlank { "NEET Prep Test" },
      startDate = startDate,
      testDate = testDate,
      window = window,
      daysCount = prepDates.size,
      blocks = sortedBlocks,
      highPriorityCount = sortedBlocks.count { it.priority == WeightagePriority.HIGH },
      mediumPriorityCount = sortedBlocks.count { it.priority == WeightagePriority.MEDIUM },
      coverageCount = sortedBlocks.count { it.priority == WeightagePriority.LOW },
      totalSyllabusChapters = chaptersToCover.size,
      coveredSyllabusChapters = syllabusCoveredCount,
      unscheduledOverflowCount = overflow
    )
  }

  fun formatMinutesShort(minutes: Int): String {
    val clamped = minutes.coerceIn(0, MINUTES_PER_DAY - 1)
    val h24 = clamped / 60
    val m = clamped % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    return String.format(Locale.getDefault(), "%d:%02d %s", h12, m, amPm)
  }
}
