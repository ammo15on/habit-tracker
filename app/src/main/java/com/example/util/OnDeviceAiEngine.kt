package com.example.util

import com.example.data.model.NeetChapter
import com.example.data.model.NeetTestScore
import com.example.data.model.RatingType
import com.example.ui.DaySummary
import com.example.ui.SubjectTimeBreakdown
import com.example.ui.TaskSubjectAttribution
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class AiPresetQuestion(
  val id: String,
  val category: String,
  val title: String,
  val subtitle: String,
  val accentColorHex: Long,
  val isDynamicHighlight: Boolean = false
)

data class AiAnalysisSection(
  val heading: String,
  val bullets: List<String>
)

data class AiAnalysisReport(
  val questionId: String,
  val title: String,
  val badge: String,
  val accentColorHex: Long,
  val headlineMetrics: List<Pair<String, String>>,
  val sections: List<AiAnalysisSection>,
  val summaryLine: String
)

/**
 * Enhanced On-Device Intelligence Engine.
 * Runs fully offline using weighted readiness scoring, linear regression trend fitting,
 * chapter priority ranking, time balance vs. NEET mark weightage, and consistency correlation.
 */
object OnDeviceAiEngine {

  const val Q_READINESS_AUDIT = "readiness_audit"
  const val Q_TIME_BALANCE = "time_balance"
  const val Q_MOCK_TREND = "mock_trend"
  const val Q_WEAK_CHAPTERS = "weak_chapters"
  const val Q_SPACED_REPETITION = "spaced_repetition"
  const val Q_PRACTICE_GAPS = "practice_gaps"
  const val Q_CONSISTENCY_CORRELATION = "consistency_correlation"
  const val Q_PHYSICS_STRATEGY = "physics_strategy"
  const val Q_CHEMISTRY_SPLIT = "chemistry_split"
  const val Q_BIOLOGY_NCERT = "biology_ncert"
  const val Q_NEGATIVE_MARKING = "negative_marking"
  const val Q_SEVEN_DAY_PLAN = "seven_day_plan"
  const val Q_WEIGHTAGE_TRENDS = "weightage_trends"

  private val HIGH_YIELD_KEYWORDS = listOf(
    "modern", "dual nature", "atoms", "nuclei", "semiconductor", "current electricity",
    "electrostatic", "moving charges", "ray optics", "wave optics", "thermodynamics",
    "chemical bonding", "coordination", "organic chemistry", "hydrocarbons", "electrochemistry",
    "chemical kinetics", "solutions", "aldehydes", "amines", "d and f block",
    "inheritance", "molecular basis", "biotechnology", "human reproduction", "cell cycle",
    "photosynthesis", "respiration", "human physiology", "neural control", "chemical coordination",
    "body fluids", "ecosystem", "biodiversity", "biomolecules", "equilibrium"
  )

  fun buildPresetQuestions(
    chapters: List<NeetChapter>,
    testScores: List<NeetTestScore>,
    subjectTimes: List<SubjectTimeBreakdown>,
    days: List<DaySummary>,
    weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR
  ): List<AiPresetQuestion> {
    val readiness = computeReadinessScore(chapters, testScores, days)
    val latestScore = testScores.maxByOrNull { it.date }
    val pendingRev = chapters.count { it.isCompleted && (!it.isRevisionDone || it.ncertReadCount == 0) }
    val incompleteCount = chapters.count { !it.isCompleted }
    val totalStudySecs = subjectTimes.filter { it.name != "Habits & Tasks" }.sumOf { it.seconds }

    val list = mutableListOf<AiPresetQuestion>()

    list.add(
      AiPresetQuestion(
        id = Q_READINESS_AUDIT,
        category = "Overview",
        title = "What is my overall NEET readiness score?",
        subtitle = "Live composite: $readiness/100 across syllabus, mocks, depth & consistency",
        accentColorHex = 0xFF3B82F6,
        isDynamicHighlight = true
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_WEIGHTAGE_TRENDS,
        category = "PYQ Pattern",
        title = "5Y / 10Y / 15Y weightage & rising topics (${weightageWindow.shortLabel})",
        subtitle = "Chapter marks, topic yield & shifts between ${WeightageWindow.FIFTEEN_YEAR.yearsLabel} vs ${WeightageWindow.FIVE_YEAR.yearsLabel}",
        accentColorHex = 0xFFDC2626,
        isDynamicHighlight = true
      )
    )

    if (latestScore != null) {
      val gap650 = (650 - latestScore.totalScore).coerceAtLeast(0)
      list.add(
        AiPresetQuestion(
          id = Q_MOCK_TREND,
          category = "Mock Tests",
          title = "Analyze my mock trend & gap to 650+",
          subtitle = if (gap650 > 0) "Latest ${latestScore.totalScore}/720 — $gap650 marks to target" else "Latest ${latestScore.totalScore}/720 — sustaining 650+ zone",
          accentColorHex = 0xFF10B981,
          isDynamicHighlight = true
        )
      )
    } else {
      list.add(
        AiPresetQuestion(
          id = Q_MOCK_TREND,
          category = "Mock Tests",
          title = "How should I build a 650+ mock roadmap?",
          subtitle = "Target thresholds & two-round exam pacing strategy",
          accentColorHex = 0xFF10B981
        )
      )
    }

    list.add(
      AiPresetQuestion(
        id = Q_TIME_BALANCE,
        category = "Time Audit",
        title = "Is my subject time balance aligned with NEET?",
        subtitle = if (totalStudySecs > 0L) "Compares ${DateUtils.formatTimeWords(totalStudySecs)} vs. 50% Bio / 25% Phy / 25% Chem" else "Benchmarks your logged hours vs. NEET mark weightage",
        accentColorHex = 0xFF6366F1
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_WEAK_CHAPTERS,
        category = "Backlog",
        title = "Which high-yield chapters should I finish next?",
        subtitle = if (incompleteCount > 0) "$incompleteCount pending chapters ranked by priority score" else "All chapters complete — shift to mastery depth",
        accentColorHex = 0xFFF59E0B,
        isDynamicHighlight = incompleteCount > 0
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_PRACTICE_GAPS,
        category = "Mastery",
        title = "Where are my PYQ, Exercise, A&R & NCERT gaps?",
        subtitle = "Audits completion depth beyond just reading theory",
        accentColorHex = 0xFFEC4899
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_SPACED_REPETITION,
        category = "Revision",
        title = "Build my spaced repetition revision queue",
        subtitle = if (pendingRev > 0) "$pendingRev completed chapters ready for active recall" else "1-3-7-30 day Ebbinghaus revision blueprint",
        accentColorHex = 0xFF8B5CF6
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_CONSISTENCY_CORRELATION,
        category = "Habits",
        title = "How do streaks & daily hours affect my ratings?",
        subtitle = "Correlates Best vs. Average vs. Worst day study duration",
        accentColorHex = 0xFF14B8A6
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_SEVEN_DAY_PLAN,
        category = "Action Plan",
        title = "Generate my smart next 7-day study plan",
        subtitle = "Auto-allocated slots for backlog, revisions & weak subject",
        accentColorHex = 0xFF0EA5E9,
        isDynamicHighlight = true
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_PHYSICS_STRATEGY,
        category = "Physics",
        title = "How do I boost Physics marks fastest?",
        subtitle = "Timed MCQ ratio & highest-yield domains",
        accentColorHex = 0xFFEF4444
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_CHEMISTRY_SPLIT,
        category = "Chemistry",
        title = "Optimize my Organic / Inorganic / Physical split",
        subtitle = "Balanced daily blueprint for 160+ in Chemistry",
        accentColorHex = 0xFFF97316
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_BIOLOGY_NCERT,
        category = "Biology",
        title = "My 360/360 NCERT Biology mastery plan",
        subtitle = "Line-by-line recall & high-weightage chapter focus",
        accentColorHex = 0xFF22C55E
      )
    )

    list.add(
      AiPresetQuestion(
        id = Q_NEGATIVE_MARKING,
        category = "Exam Craft",
        title = "How do I eliminate negative marking errors?",
        subtitle = "3-category OMR rule & Assertion-Reason trap check",
        accentColorHex = 0xFF64748B
      )
    )

    return list
  }

  fun generateAnalysisReport(
    questionId: String,
    chapters: List<NeetChapter>,
    testScores: List<NeetTestScore>,
    subjectTimes: List<SubjectTimeBreakdown>,
    days: List<DaySummary>,
    taskAttributions: List<TaskSubjectAttribution> = emptyList(),
    weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR
  ): AiAnalysisReport {
    return when (questionId) {
      Q_READINESS_AUDIT -> reportReadiness(chapters, testScores, subjectTimes, days)
      Q_WEIGHTAGE_TRENDS -> reportWeightageTrends(chapters, weightageWindow)
      Q_TIME_BALANCE -> reportTimeBalance(subjectTimes, days, taskAttributions)
      Q_MOCK_TREND -> reportMockTrend(testScores, chapters)
      Q_WEAK_CHAPTERS -> reportWeakChapters(chapters, weightageWindow)
      Q_PRACTICE_GAPS -> reportPracticeGaps(chapters)
      Q_SPACED_REPETITION -> reportSpacedRepetition(chapters)
      Q_CONSISTENCY_CORRELATION -> reportConsistencyCorrelation(days)
      Q_PHYSICS_STRATEGY -> reportPhysicsStrategy(chapters, testScores, subjectTimes, weightageWindow)
      Q_CHEMISTRY_SPLIT -> reportChemistrySplit(chapters, testScores, subjectTimes, weightageWindow)
      Q_BIOLOGY_NCERT -> reportBiologyNcert(chapters, testScores, subjectTimes, weightageWindow)
      Q_NEGATIVE_MARKING -> reportNegativeMarking(testScores)
      Q_SEVEN_DAY_PLAN -> reportSevenDayPlan(chapters, testScores, subjectTimes, days, weightageWindow)
      else -> reportReadiness(chapters, testScores, subjectTimes, days)
    }
  }

  private fun computeReadinessScore(
    chapters: List<NeetChapter>,
    testScores: List<NeetTestScore>,
    days: List<DaySummary>
  ): Int {
    val totalCh = chapters.size.coerceAtLeast(1)
    val syllabusPct = chapters.count { it.isCompleted }.toFloat() / totalCh
    val depthHits = chapters.sumOf { ch ->
      (if (ch.isPyqDone) 1 else 0) +
        (if (ch.isExerciseDone) 1 else 0) +
        (if (ch.isArDone) 1 else 0) +
        (if (ch.ncertReadCount > 0 || ch.isRevisionDone) 1 else 0)
    }
    val depthPct = depthHits.toFloat() / (totalCh * 4f)

    val sortedScores = testScores.sortedBy { it.date }
    val mockPct = if (sortedScores.isNotEmpty()) {
      val recent = sortedScores.takeLast(3)
      val avg = recent.map { it.totalScore.toFloat() / it.maxTotal.coerceAtLeast(1) }.average().toFloat()
      avg.coerceIn(0f, 1f)
    } else {
      syllabusPct * 0.6f
    }

    val recentDays = days.sortedBy { it.date }.takeLast(30)
    val ratedDays = recentDays.filter { it.rating != null }
    val consistencyPct = if (ratedDays.isNotEmpty()) {
      val weighted = ratedDays.sumOf {
        when (it.rating) {
          RatingType.BEST -> 1.0
          RatingType.AVERAGE -> 0.55
          RatingType.WORST -> 0.15
          null -> 0.0
        }
      }
      (weighted / ratedDays.size).toFloat().coerceIn(0f, 1f)
    } else {
      val activeCount = recentDays.count { it.totalTimeSeconds >= 1800L }
      (activeCount.toFloat() / 30f).coerceIn(0f, 1f)
    }

    val score = if (sortedScores.isNotEmpty()) {
      (syllabusPct * 28f) + (depthPct * 24f) + (mockPct * 28f) + (consistencyPct * 20f)
    } else {
      (syllabusPct * 38f) + (depthPct * 32f) + (consistencyPct * 30f)
    }
    return score.roundToInt().coerceIn(0, 100)
  }

  private fun computeLinearSlope(values: List<Double>): Double {
    val n = values.size
    if (n < 2) return 0.0
    val meanX = (n - 1) / 2.0
    val meanY = values.average()
    var num = 0.0
    var den = 0.0
    for (i in 0 until n) {
      val dx = i - meanX
      num += dx * (values[i] - meanY)
      den += dx * dx
    }
    return if (den == 0.0) 0.0 else num / den
  }

  private fun computeStreaks(days: List<DaySummary>): Pair<Int, Int> {
    val sorted = days.sortedBy { it.date }
    var longest = 0
    var run = 0
    for (d in sorted) {
      val productive = d.isBest || d.totalTimeSeconds >= 3600L || d.completedTasksCount > 0
      if (productive) {
        run++
        if (run > longest) longest = run
      } else {
        run = 0
      }
    }
    var current = 0
    for (d in sorted.asReversed()) {
      val productive = d.isBest || d.totalTimeSeconds >= 3600L || d.completedTasksCount > 0
      if (productive) current++ else if (current > 0) break
    }
    return current to longest
  }

  private fun chapterPriorityScore(
    ch: NeetChapter,
    weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR
  ): Int {
    var score = 0
    if (!ch.isCompleted) score += 35
    if (!ch.isPyqDone) score += 22
    if (!ch.isArDone) score += 14
    if (!ch.isExerciseDone) score += 12
    if (ch.ncertReadCount == 0 && !ch.isRevisionDone) score += 18
    val weightage = NeetWeightageKnowledge.matchChapter(ch.name, ch.subject)
    if (weightage != null) {
      score += (weightage.avgMarks(weightageWindow) * 2.2f).roundToInt()
      if (weightage.trend() == WeightageTrend.RISING) score += 8
    } else {
      val lower = ch.name.lowercase(Locale.ROOT)
      if (HIGH_YIELD_KEYWORDS.any { lower.contains(it) }) score += 22
    }
    if (ch.subject.equals("Botany", true) || ch.subject.equals("Zoology", true)) score += 6
    return score
  }

  private fun reportWeightageTrends(
    chapters: List<NeetChapter>,
    window: WeightageWindow
  ): AiAnalysisReport {
    val topAll = NeetWeightageKnowledge.topHighYieldChapters(window, 6)
    val rising = NeetWeightageKnowledge.ALL_CHAPTERS
      .filter { it.trend() == WeightageTrend.RISING }
      .sortedByDescending { it.avgQuestions5Y - it.avgQuestions15Y }
      .take(5)
    val pendingHigh = chapters
      .filter { !it.isCompleted }
      .mapNotNull { ch -> NeetWeightageKnowledge.matchChapter(ch.name, ch.subject)?.let { ch to it } }
      .filter { it.second.priority(window) == WeightagePriority.HIGH }
      .sortedByDescending { it.second.avgMarks(window) }
      .take(5)

    val topTopicLines = topAll.take(4).map { ch ->
      val topTopic = ch.topics.maxByOrNull { it.shareFor(window) }
      "${ch.chapterName} (${ch.subject}): ~${ch.avgMarks(window)}m avg — focus on ${topTopic?.topicName ?: "core concepts"} (${topTopic?.shareFor(window) ?: 0}%)"
    }

    return AiAnalysisReport(
      questionId = Q_WEIGHTAGE_TRENDS,
      title = "NEET Historical Weightage (${window.label})",
      badge = window.yearsLabel,
      accentColorHex = 0xFFDC2626,
      headlineMetrics = listOf(
        "Window" to window.shortLabel,
        "High Ch." to "${NeetWeightageKnowledge.ALL_CHAPTERS.count { it.priority(window) == WeightagePriority.HIGH }}",
        "Rising" to "${NeetWeightageKnowledge.ALL_CHAPTERS.count { it.trend() == WeightageTrend.RISING }}",
        "Pending Hi" to "${pendingHigh.size}"
      ),
      sections = listOf(
        AiAnalysisSection("Top-Yield Chapters & Key Topics (${window.shortLabel})", topTopicLines),
        AiAnalysisSection(
          heading = "Rising Chapters (5Y vs 15Y Shift)",
          bullets = rising.map { ch ->
            "${ch.chapterName} (${ch.subject}): ${String.format(Locale.getDefault(), "%.1f → %.1f Qs", ch.avgQuestions15Y, ch.avgQuestions5Y)} (${ch.trend().arrow} +${ch.avgMarks(WeightageWindow.FIVE_YEAR) - ch.avgMarks(WeightageWindow.FIFTEEN_YEAR)}m)"
          }
        ),
        AiAnalysisSection(
          heading = "Your High-Weightage Pending Chapters",
          bullets = if (pendingHigh.isNotEmpty()) {
            pendingHigh.map { (ch, w) ->
              "${ch.name} (${ch.subject}) — ~${w.avgMarks(window)} marks/paper avg [Finish First]"
            }
          } else {
            listOf("Every High-Priority chapter is marked complete! Shift to PYQs & timed mocks.")
          }
        )
      ),
      summaryLine = "Switch between 5Y, 10Y & 15Y in Analytics to compare recent NEET shifts against 15-year staples."
    )
  }

  private fun formatHours(seconds: Long): String =
    String.format(Locale.getDefault(), "%.1fh", seconds / 3600.0)

  private fun formatPct(value: Float): String =
    String.format(Locale.getDefault(), "%.1f%%", value)

  private fun reportReadiness(
    chapters: List<NeetChapter>,
    testScores: List<NeetTestScore>,
    subjectTimes: List<SubjectTimeBreakdown>,
    days: List<DaySummary>
  ): AiAnalysisReport {
    val readiness = computeReadinessScore(chapters, testScores, days)
    val totalCh = chapters.size.coerceAtLeast(1)
    val completed = chapters.count { it.isCompleted }
    val pyqDone = chapters.count { it.isPyqDone }
    val revDone = chapters.count { it.isRevisionDone || it.ncertReadCount > 0 }
    val syllabusPct = (completed * 100f) / totalCh
    val latest = testScores.maxByOrNull { it.date }
    val (currentStreak, longestStreak) = computeStreaks(days)

    val sortedScores = testScores.sortedBy { it.date }
    val slope = computeLinearSlope(sortedScores.map { it.totalScore.toDouble() })
    val slopeText = if (sortedScores.size >= 2) {
      val sign = if (slope >= 0) "+" else ""
      "$sign${slope.roundToInt()} marks/test trend"
    } else "Log 2+ tests for trend"

    val tier = when {
      readiness >= 78 -> "Competition Ready"
      readiness >= 58 -> "Strong Momentum"
      readiness >= 38 -> "Building Core"
      else -> "Early Foundation"
    }

    val studyTotal = subjectTimes.filter { it.name != "Habits & Tasks" }.sumOf { it.seconds }
    val bioSecs = subjectTimes.filter { it.name == "Botany" || it.name == "Zoology" }.sumOf { it.seconds }
    val bioShare = if (studyTotal > 0L) (bioSecs * 100f) / studyTotal else 0f

    return AiAnalysisReport(
      questionId = Q_READINESS_AUDIT,
      title = "Overall NEET Readiness Audit",
      badge = tier,
      accentColorHex = 0xFF3B82F6,
      headlineMetrics = listOf(
        "Readiness" to "$readiness/100",
        "Syllabus" to "${syllabusPct.roundToInt()}%",
        "Streak" to "${currentStreak}d",
        "Latest Mock" to (latest?.let { "${it.totalScore}/720" } ?: "N/A")
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Score Components",
          bullets = listOf(
            "Syllabus completion: $completed/$totalCh chapters (${formatPct(syllabusPct)}).",
            "PYQs solved: $pyqDone/$totalCh | Revised / NCERT read: $revDone/$totalCh.",
            "Mock performance trend: $slopeText.",
            "Longest productive streak: ${longestStreak} day(s) | Current: ${currentStreak} day(s)."
          )
        ),
        AiAnalysisSection(
          heading = "Highest-Leverage Next Step",
          bullets = listOf(
            if (studyTotal > 0L && bioShare < 40f) {
              "Lift Biology share from ${formatPct(bioShare)} toward 45–50% since Bio carries 360/720 marks."
            } else {
              "Keep defending your Biology base while drilling timed Physics & Physical Chemistry numericals."
            },
            if (completed > pyqDone) {
              "Close the PYQ gap: ${completed - pyqDone} completed chapter(s) still lack PYQ sign-off."
            } else {
              "Keep PYQ parity strong and add Assertion-Reason drills to lock full accuracy."
            },
            "Review your lowest-scoring mock subject every alternate day using an Error Notebook."
          )
        )
      ),
      summaryLine = "Computed locally on device from your chapters, mock tests, subject time logs, and daily streak history."
    )
  }

  private fun reportTimeBalance(
    subjectTimes: List<SubjectTimeBreakdown>,
    days: List<DaySummary>,
    taskAttributions: List<TaskSubjectAttribution>
  ): AiAnalysisReport {
    val coreSubjects = subjectTimes.filter { it.name != "Habits & Tasks" }
    val coreTotal = coreSubjects.sumOf { it.seconds }
    val physicsSecs = coreSubjects.find { it.name == "Physics" }?.seconds ?: 0L
    val chemSecs = coreSubjects.find { it.name == "Chemistry" }?.seconds ?: 0L
    val botanySecs = coreSubjects.find { it.name == "Botany" }?.seconds ?: 0L
    val zoologySecs = coreSubjects.find { it.name == "Zoology" }?.seconds ?: 0L
    val bioSecs = botanySecs + zoologySecs

    val denom = if (coreTotal > 0L) coreTotal.toFloat() else 1f
    val phyPct = if (coreTotal > 0L) (physicsSecs / denom) * 100f else 0f
    val chemPct = if (coreTotal > 0L) (chemSecs / denom) * 100f else 0f
    val bioPct = if (coreTotal > 0L) (bioSecs / denom) * 100f else 0f

    val sortedDays = days.sortedBy { it.date }
    val last7 = sortedDays.takeLast(7).sumOf { it.totalTimeSeconds }
    val prev7 = if (sortedDays.size > 7) sortedDays.dropLast(7).takeLast(7).sumOf { it.totalTimeSeconds } else 0L
    val velocityDelta = if (prev7 > 0L) ((last7 - prev7) * 100f) / prev7 else 0f
    val velocityLabel = when {
      prev7 == 0L -> if (last7 > 0L) "Baseline set" else "No data"
      velocityDelta >= 0f -> "+${velocityDelta.roundToInt()}% vs prior 7d"
      else -> "${velocityDelta.roundToInt()}% vs prior 7d"
    }

    val targets = listOf(
      Triple("Biology (Bot + Zoo)", bioPct, 50f),
      Triple("Physics", phyPct, 25f),
      Triple("Chemistry", chemPct, 25f)
    )
    val driftBullets = targets.map { (name, actual, target) ->
      val diff = actual - target
      val status = when {
        coreTotal == 0L -> "no core study time logged yet"
        abs(diff) <= 6f -> "well aligned"
        diff < 0f -> "under-invested by ${formatPct(abs(diff))}"
        else -> "over-indexed by ${formatPct(diff)}"
      }
      "$name: ${formatPct(actual)} actual vs ${target.roundToInt()}% target — $status."
    }

    val topTasks = taskAttributions.take(3).map {
      "\"${it.taskName}\" → ${it.subject} (${it.formattedTime})"
    }

    return AiAnalysisReport(
      questionId = Q_TIME_BALANCE,
      title = "Subject Time Balance & Study Velocity",
      badge = if (coreTotal > 0L) "vs. NEET 50/25/25" else "Start Logging",
      accentColorHex = 0xFF6366F1,
      headlineMetrics = listOf(
        "Core Study" to formatHours(coreTotal),
        "Bio Share" to "${bioPct.roundToInt()}%",
        "Last 7d" to formatHours(last7),
        "Velocity" to velocityLabel
      ),
      sections = listOf(
        AiAnalysisSection("NEET Weightage Comparison", driftBullets),
        AiAnalysisSection(
          heading = "Detailed Time Split",
          bullets = coreSubjects.map { s ->
            "${s.name}: ${formatHours(s.seconds)} (${s.formattedTime}) • ${formatPct(s.percentage)} of all logged tasks."
          } + listOf(
            "7-day rolling window: ${formatHours(last7)} vs previous 7 days: ${formatHours(prev7)}."
          )
        ),
        AiAnalysisSection(
          heading = "Recent User Tasks Tracked",
          bullets = if (topTasks.isNotEmpty()) topTasks else listOf("Log time on user-created tasks in Tracker to populate subject allocation insights.")
        )
      ),
      summaryLine = "Target split mirrors NEET mark weightage: Biology 50% (360), Physics 25% (180), Chemistry 25% (180)."
    )
  }

  private fun reportMockTrend(
    testScores: List<NeetTestScore>,
    chapters: List<NeetChapter>
  ): AiAnalysisReport {
    if (testScores.isEmpty()) {
      return AiAnalysisReport(
        questionId = Q_MOCK_TREND,
        title = "Mock Test Roadmap to 650+",
        badge = "No Mocks Logged",
        accentColorHex = 0xFF10B981,
        headlineMetrics = listOf(
          "Target" to "650/720",
          "Bio Goal" to "340+",
          "Chem Goal" to "160+",
          "Phy Goal" to "150+"
        ),
        sections = listOf(
          AiAnalysisSection(
            heading = "Target Score Architecture",
            bullets = listOf(
              "Biology (340+/360): Pure NCERT recall + diagram + statement accuracy.",
              "Chemistry (160+/180): Verbatim Inorganic, named Organic reactions, clean Physical arithmetic.",
              "Physics (150+/180): Zero-miss Modern Physics, Optics, Electricity & Mechanics basics."
            )
          ),
          AiAnalysisSection(
            heading = "Two-Round OMR Pacing",
            bullets = listOf(
              "Round 1 (65 min): Sweep Biology + direct Chemistry & Physics formulas.",
              "Round 2 (90 min): Solve calculations, multi-statement & Assertion-Reason questions.",
              "Final 25 min: Double-check bubbled rows and leave blind guesses blank."
            )
          )
        ),
        summaryLine = "Add your mock test scores in the NEET tab to unlock linear trend projections and subject gap tracking."
      )
    }

    val sorted = testScores.sortedBy { it.date }
    val latest = sorted.last()
    val peak = sorted.maxOf { it.totalScore }
    val avg = sorted.map { it.totalScore }.average().roundToInt()
    val slope = computeLinearSlope(sorted.map { it.totalScore.toDouble() })
    val gap650 = (650 - latest.totalScore).coerceAtLeast(0)
    val gap700 = (700 - latest.totalScore).coerceAtLeast(0)
    val projectedNext = (latest.totalScore + slope).roundToInt().coerceIn(0, 720)

    val subjectStats = listOf(
      Triple("Physics", latest.physicsScore, sorted.maxOf { it.physicsScore }),
      Triple("Chemistry", latest.chemistryScore, sorted.maxOf { it.chemistryScore }),
      Triple("Botany", latest.botanyScore, sorted.maxOf { it.botanyScore }),
      Triple("Zoology", latest.zoologyScore, sorted.maxOf { it.zoologyScore })
    )
    val weakest = subjectStats.minByOrNull { it.second }
    val weakPending = chapters.filter {
      !it.isCompleted && weakest != null && it.subject.equals(weakest.first, true)
    }.take(3)

    val trendStr = if (sorted.size >= 2) {
      val s = if (slope >= 0) "+" else ""
      "$s${slope.roundToInt()}/test"
    } else "1 test logged"

    return AiAnalysisReport(
      questionId = Q_MOCK_TREND,
      title = "Mock Score Trend & 650+ Gap Analysis",
      badge = if (latest.totalScore >= 650) "650+ Zone" else "$gap650 to 650",
      accentColorHex = 0xFF10B981,
      headlineMetrics = listOf(
        "Latest" to "${latest.totalScore}/720",
        "Peak" to "$peak/720",
        "Average" to "$avg/720",
        "Trend" to trendStr
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Per-Subject Latest vs. Peak",
          bullets = subjectStats.map { (sub, cur, best) ->
            val drop = best - cur
            val note = if (drop > 0) "($drop below peak)" else "(at personal peak)"
            "$sub: $cur/180 $note"
          } + listOf(
            "Projected next mock (linear fit): ~$projectedNext/720.",
            "Gap to 650+: $gap650 marks | Gap to 700+: $gap700 marks."
          )
        ),
        AiAnalysisSection(
          heading = "Fastest Mark Recovery Plan",
          bullets = buildList {
            if (weakest != null) {
              add("Priority subject: ${weakest.first} (${weakest.second}/180) — largest immediate upside.")
            }
            if (weakPending.isNotEmpty()) {
              add("Next pending chapters there: ${weakPending.joinToString(", ") { it.name }}.")
            }
            add("Convert every mock mistake into a 1-line rule inside your Error Diary within 24 hours.")
            add("Re-attempt wrong questions from your last 2 mocks before taking the next one.")
          }
        )
      ),
      summaryLine = "Based on ${sorted.size} logged mock test(s) from ${sorted.first().date} to ${latest.date}."
    )
  }

  private fun reportWeakChapters(
    chapters: List<NeetChapter>,
    weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR
  ): AiAnalysisReport {
    val ranked = chapters
      .map { it to chapterPriorityScore(it, weightageWindow) }
      .filter { it.second > 0 }
      .sortedByDescending { it.second }

    val incomplete = chapters.filter { !it.isCompleted }
    val topPick = ranked.take(6)

    val bySubject = incomplete.groupBy { it.subject }
      .entries
      .sortedByDescending { it.value.size }
      .map { (sub, list) -> "$sub: ${list.size} incomplete (${list.take(2).joinToString(", ") { it.name }})" }

    return AiAnalysisReport(
      questionId = Q_WEAK_CHAPTERS,
      title = "Priority Chapter Ranker (${weightageWindow.shortLabel} Pattern)",
      badge = "${incomplete.size} Pending",
      accentColorHex = 0xFFF59E0B,
      headlineMetrics = listOf(
        "Pending" to "${incomplete.size}",
        "Completed" to "${chapters.count { it.isCompleted }}",
        "Window" to weightageWindow.shortLabel,
        "Top Score" to "${topPick.firstOrNull()?.second ?: 0} pts"
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Top Priority Chapters Right Now",
          bullets = if (topPick.isNotEmpty()) {
            topPick.map { (ch, pts) ->
              val w = NeetWeightageKnowledge.matchChapter(ch.name, ch.subject)
              val wTag = w?.let { " | ~${it.avgMarks(weightageWindow)}m ${it.trend().arrow}" } ?: ""
              val missing = buildList {
                if (!ch.isCompleted) add("Theory")
                if (!ch.isPyqDone) add("PYQs")
                if (!ch.isArDone) add("A&R")
                if (ch.ncertReadCount == 0 && !ch.isRevisionDone) add("NCERT")
              }.joinToString(", ")
              "${ch.name} (${ch.subject})$wTag — missing: $missing [Score $pts]"
            }
          } else {
            listOf("Every tracked chapter is completed with strong practice depth. Shift to full-syllabus mocks.")
          }
        ),
        AiAnalysisSection(
          heading = "Backlog Load by Subject",
          bullets = if (bySubject.isNotEmpty()) bySubject else listOf("Zero incomplete chapters remaining!")
        )
      ),
      summaryLine = "Ranks chapters using ${weightageWindow.label} NEET marks weightage, rising trends, and your missing PYQ/A&R/NCERT flags."
    )
  }

  private fun reportPracticeGaps(chapters: List<NeetChapter>): AiAnalysisReport {
    val total = chapters.size.coerceAtLeast(1)
    val completed = chapters.count { it.isCompleted }
    val pyq = chapters.count { it.isPyqDone }
    val ex = chapters.count { it.isExerciseDone }
    val ar = chapters.count { it.isArDone }
    val ncert = chapters.count { it.ncertReadCount > 0 || it.isRevisionDone }

    val theoryOnly = chapters.filter { it.isCompleted && !it.isPyqDone && !it.isExerciseDone && !it.isArDone }
    val missingAr = chapters.filter { it.isCompleted && !it.isArDone }

    val bottlenecks = listOf(
      "PYQs" to (total - pyq),
      "Exercises" to (total - ex),
      "A&R Practice" to (total - ar),
      "NCERT Reads" to (total - ncert)
    ).sortedByDescending { it.second }

    return AiAnalysisReport(
      questionId = Q_PRACTICE_GAPS,
      title = "PYQ, Exercise, A&R & NCERT Audit",
      badge = "Biggest Gap: ${bottlenecks.first().first}",
      accentColorHex = 0xFFEC4899,
      headlineMetrics = listOf(
        "PYQs" to "$pyq/$total",
        "Exercises" to "$ex/$total",
        "A&R" to "$ar/$total",
        "NCERT" to "$ncert/$total"
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Depth Breakdown",
          bullets = listOf(
            "Theory completed: $completed/$total (${(completed * 100) / total}%).",
            "Theory-only chapters (no PYQ/Ex/A&R yet): ${theoryOnly.size}.",
            "Completed chapters missing Assertion-Reason: ${missingAr.size}.",
            "Primary bottleneck: ${bottlenecks.first().first} (${bottlenecks.first().second} chapters pending)."
          )
        ),
        AiAnalysisSection(
          heading = "Chapters Needing Immediate Practice Depth",
          bullets = if (theoryOnly.isNotEmpty()) {
            theoryOnly.take(5).map { "${it.name} (${it.subject}) — solve 40+ PYQs & 15 A&R questions." }
          } else if (missingAr.isNotEmpty()) {
            missingAr.take(5).map { "${it.name} (${it.subject}) — add Assertion-Reason drill." }
          } else {
            listOf("Great depth balance across your completed chapters. Push NCERT read counts to 3+ for Biology & Inorganic.")
          }
        )
      ),
      summaryLine = "Reading theory alone creates familiarity; PYQs, Exercises, and A&R drills convert familiarity into exam marks."
    )
  }

  private fun reportSpacedRepetition(chapters: List<NeetChapter>): AiAnalysisReport {
    val unrevised = chapters.filter { it.isCompleted && (!it.isRevisionDone || it.ncertReadCount == 0) }
    val lowNcert = chapters.filter { it.isCompleted && it.ncertReadCount in 1..2 }
    val mastered = chapters.count { it.isCompleted && it.isPyqDone && (it.ncertReadCount >= 3 || it.isRevisionDone) }

    return AiAnalysisReport(
      questionId = Q_SPACED_REPETITION,
      title = "Spaced Repetition Revision Queue",
      badge = "${unrevised.size} Need Recall",
      accentColorHex = 0xFF8B5CF6,
      headlineMetrics = listOf(
        "Unrevised" to "${unrevised.size}",
        "1–2 Reads" to "${lowNcert.size}",
        "Mastered" to "$mastered",
        "Protocol" to "1-3-7-30"
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Scientific 1-3-7-30 Day Loop",
          bullets = listOf(
            "Day 1: 15-min closed-book recall sheet right after finishing the chapter.",
            "Day 3: Solve 25–30 PYQs strictly without notes or formula sheets.",
            "Day 7: Re-read marked exceptions, reactions, diagrams & Error Diary entries.",
            "Day 30: Timed 45-MCQ topic test (target under 40 minutes)."
          )
        ),
        AiAnalysisSection(
          heading = "Immediate Revision Queue",
          bullets = buildList {
            if (unrevised.isNotEmpty()) {
              unrevised.take(5).forEach {
                add("Urgent: ${it.name} (${it.subject}) — 0 revisions logged.")
              }
            } else if (lowNcert.isNotEmpty()) {
              lowNcert.take(5).forEach {
                add("Strengthen: ${it.name} (${it.subject}) — NCERT read ${it.ncertReadCount}x.")
              }
            } else {
              add("All completed chapters currently have active revisions logged!")
            }
          }
        )
      ),
      summaryLine = "Active recall with spaced intervals cuts forgetting by over 60% compared to passive re-reading."
    )
  }

  private fun reportConsistencyCorrelation(days: List<DaySummary>): AiAnalysisReport {
    val bestDays = days.filter { it.isBest }
    val avgDays = days.filter { it.isAverage }
    val worstDays = days.filter { it.isWorst }
    val ratedCount = bestDays.size + avgDays.size + worstDays.size

    val bestAvgSecs = if (bestDays.isNotEmpty()) bestDays.map { it.totalTimeSeconds }.average().toLong() else 0L
    val midAvgSecs = if (avgDays.isNotEmpty()) avgDays.map { it.totalTimeSeconds }.average().toLong() else 0L
    val worstAvgSecs = if (worstDays.isNotEmpty()) worstDays.map { it.totalTimeSeconds }.average().toLong() else 0L
    val greenPct = if (ratedCount > 0) (bestDays.size * 100) / ratedCount else 0
    val (currentStreak, longestStreak) = computeStreaks(days)

    val sweetSpot = when {
      bestAvgSecs > 0L -> DateUtils.formatTimeWords(bestAvgSecs)
      else -> "6h 0m+"
    }

    return AiAnalysisReport(
      questionId = Q_CONSISTENCY_CORRELATION,
      title = "Consistency & Rating Correlation",
      badge = "$greenPct% Green Days",
      accentColorHex = 0xFF14B8A6,
      headlineMetrics = listOf(
        "Best Avg" to formatHours(bestAvgSecs),
        "Mid Avg" to formatHours(midAvgSecs),
        "Streak" to "${currentStreak}d",
        "Longest" to "${longestStreak}d"
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "How Study Time Maps to Day Ratings",
          bullets = listOf(
            "Best (Green) days (${bestDays.size}): avg ${DateUtils.formatTimeWords(bestAvgSecs)} logged.",
            "Average (Yellow) days (${avgDays.size}): avg ${DateUtils.formatTimeWords(midAvgSecs)} logged.",
            "Worst (Red) days (${worstDays.size}): avg ${DateUtils.formatTimeWords(worstAvgSecs)} logged.",
            "Your Green-day threshold appears to sit around $sweetSpot per day."
          )
        ),
        AiAnalysisSection(
          heading = "Habit Protection Tactics",
          bullets = listOf(
            "Set a non-negotiable minimum floor (e.g., 90 min of Bio/PYQs) to protect streaks on tiring days.",
            "Front-load your hardest subject during the first 2 hours of peak focus.",
            "Rate every day before sleep so the on-device correlation sharpens over time."
          )
        )
      ),
      summaryLine = "Correlation derived from $ratedCount rated day(s) across your local Tracker history."
    )
  }

  private fun reportPhysicsStrategy(
    chapters: List<NeetChapter>,
    testScores: List<NeetTestScore>,
    subjectTimes: List<SubjectTimeBreakdown>,
    weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR
  ): AiAnalysisReport {
    val phyChapters = chapters.filter { it.subject.equals("Physics", true) }
    val phyDone = phyChapters.count { it.isCompleted }
    val phyPyq = phyChapters.count { it.isPyqDone }
    val phyTime = subjectTimes.find { it.name.equals("Physics", true) }
    val latestPhy = testScores.maxByOrNull { it.date }?.physicsScore
    val topPhy = NeetWeightageKnowledge.forSubject("Physics", weightageWindow).take(5)

    return AiAnalysisReport(
      questionId = Q_PHYSICS_STRATEGY,
      title = "Physics Mastery Blueprint (${weightageWindow.shortLabel})",
      badge = latestPhy?.let { "$it/180 Latest" } ?: "$phyDone/${phyChapters.size} Done",
      accentColorHex = 0xFFEF4444,
      headlineMetrics = listOf(
        "Logged" to formatHours(phyTime?.seconds ?: 0L),
        "Done" to "$phyDone/${phyChapters.size}",
        "PYQs" to "$phyPyq/${phyChapters.size}",
        "Latest" to (latestPhy?.let { "$it/180" } ?: "N/A")
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Top-Weighted Physics (${weightageWindow.label})",
          bullets = topPhy.map { w ->
            val topT = w.topics.maxByOrNull { it.shareFor(weightageWindow) }
            "${w.chapterName} (~${w.avgMarks(weightageWindow)}m ${w.trend().arrow}): ${topT?.topicName ?: "core"} (${topT?.shareFor(weightageWindow) ?: 0}%)"
          }
        ),
        AiAnalysisSection(
          heading = "70/30 Active Solving Rule",
          bullets = listOf(
            "Cap theory review at 30% of your Physics block; spend 70% solving timed MCQs (60–75s each).",
            "Maintain a 10-page pocket formula sheet with sign conventions and unit traps.",
            if (phyDone > phyPyq) "You have ${phyDone - phyPyq} completed Physics chapters waiting for PYQ drilling." else "Keep solving mixed-topic timed sets to boost calculation speed."
          )
        )
      ),
      summaryLine = "Target 150+/180 in Physics by eliminating silly unit/sign errors on direct formula questions."
    )
  }

  private fun reportChemistrySplit(
    chapters: List<NeetChapter>,
    testScores: List<NeetTestScore>,
    subjectTimes: List<SubjectTimeBreakdown>,
    weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR
  ): AiAnalysisReport {
    val chemChapters = chapters.filter { it.subject.equals("Chemistry", true) }
    val chemDone = chemChapters.count { it.isCompleted }
    val chemPyq = chemChapters.count { it.isPyqDone }
    val chemTime = subjectTimes.find { it.name.equals("Chemistry", true) }
    val latestChem = testScores.maxByOrNull { it.date }?.chemistryScore
    val topChem = NeetWeightageKnowledge.forSubject("Chemistry", weightageWindow).take(5)

    return AiAnalysisReport(
      questionId = Q_CHEMISTRY_SPLIT,
      title = "Chemistry Strategy (${weightageWindow.shortLabel})",
      badge = latestChem?.let { "$it/180 Latest" } ?: "$chemDone/${chemChapters.size} Done",
      accentColorHex = 0xFFF97316,
      headlineMetrics = listOf(
        "Logged" to formatHours(chemTime?.seconds ?: 0L),
        "Done" to "$chemDone/${chemChapters.size}",
        "PYQs" to "$chemPyq/${chemChapters.size}",
        "Latest" to (latestChem?.let { "$it/180" } ?: "N/A")
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Top-Weighted Chemistry (${weightageWindow.label})",
          bullets = topChem.map { w ->
            val topT = w.topics.maxByOrNull { it.shareFor(weightageWindow) }
            "${w.chapterName} (~${w.avgMarks(weightageWindow)}m ${w.trend().arrow}): ${topT?.topicName ?: "core"} (${topT?.shareFor(weightageWindow) ?: 0}%)"
          }
        ),
        AiAnalysisSection(
          heading = "Recommended Branch Split (40 / 35 / 25)",
          bullets = listOf(
            "Organic (40%): Master GOC, electrophiles/nucleophiles & reagent flashcards (Aldol, Cannizzaro, Reimer-Tiemann).",
            "Physical (35%): Timed mental arithmetic for Electrochemistry, Kinetics, Solutions & Thermodynamics.",
            "Inorganic (25%): Verbatim NCERT Chemical Bonding, Coordination Compounds, d/f & p-Block exception tables.",
            "Pending Chemistry: ${chemChapters.filter { !it.isCompleted }.take(3).joinToString(", ") { it.name }.ifBlank { "All complete!" }}."
          )
        )
      ),
      summaryLine = "Chemistry is the fastest bridge to 160+/180 because Organic & Inorganic reward systematic revision."
    )
  }

  private fun reportBiologyNcert(
    chapters: List<NeetChapter>,
    testScores: List<NeetTestScore>,
    subjectTimes: List<SubjectTimeBreakdown>,
    weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR
  ): AiAnalysisReport {
    val bioChapters = chapters.filter { it.subject.equals("Botany", true) || it.subject.equals("Zoology", true) }
    val bioDone = bioChapters.count { it.isCompleted }
    val multiReads = bioChapters.count { it.ncertReadCount >= 3 }
    val bioSecs = subjectTimes.filter { it.name == "Botany" || it.name == "Zoology" }.sumOf { it.seconds }
    val latestBio = testScores.maxByOrNull { it.date }?.let { it.botanyScore + it.zoologyScore }
    val topBio = (NeetWeightageKnowledge.forSubject("Botany", weightageWindow).take(3) +
      NeetWeightageKnowledge.forSubject("Zoology", weightageWindow).take(3))
      .sortedByDescending { it.avgQuestions(weightageWindow) }

    return AiAnalysisReport(
      questionId = Q_BIOLOGY_NCERT,
      title = "Biology 360/360 NCERT Plan (${weightageWindow.shortLabel})",
      badge = latestBio?.let { "$it/360 Latest" } ?: "$bioDone/${bioChapters.size} Done",
      accentColorHex = 0xFF22C55E,
      headlineMetrics = listOf(
        "Logged" to formatHours(bioSecs),
        "Done" to "$bioDone/${bioChapters.size}",
        "3+ Reads" to "$multiReads/${bioChapters.size}",
        "Latest" to (latestBio?.let { "$it/360" } ?: "N/A")
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Top-Weighted Biology (${weightageWindow.label})",
          bullets = topBio.map { w ->
            val topT = w.topics.maxByOrNull { it.shareFor(weightageWindow) }
            "${w.chapterName} (~${w.avgMarks(weightageWindow)}m ${w.trend().arrow}): ${topT?.topicName ?: "core"} (${topT?.shareFor(weightageWindow) ?: 0}%)"
          }
        ),
        AiAnalysisSection(
          heading = "Line-by-Line NCERT Protocol",
          bullets = listOf(
            "Use the blurting method: close NCERT after each section and write all terms, cycles & examples from memory.",
            "Explicitly review figure captions, scientist names, summary paragraphs, and bolded terms.",
            "Target 3+ NCERT reads on every Botany & Zoology chapter (currently $multiReads/${bioChapters.size})."
          )
        )
      ),
      summaryLine = "Over 95% of NEET Biology questions map directly to NCERT phrasing, diagrams, and statement traps."
    )
  }

  private fun reportNegativeMarking(testScores: List<NeetTestScore>): AiAnalysisReport {
    val latest = testScores.maxByOrNull { it.date }
    return AiAnalysisReport(
      questionId = Q_NEGATIVE_MARKING,
      title = "Negative Marking Elimination Playbook",
      badge = "Accuracy Craft",
      accentColorHex = 0xFF64748B,
      headlineMetrics = listOf(
        "Penalty" to "-1 / wrong",
        "Target" to "≥90% acc",
        "Mocks" to "${testScores.size}",
        "Latest" to (latest?.let { "${it.totalScore}/720" } ?: "N/A")
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "The 3-Category OMR Rule",
          bullets = listOf(
            "Category A (100% Certain): Bubble immediately.",
            "Category B (50/50 Doubt): Eliminate 2 options clearly, circle number, solve in Round 2.",
            "Category C (Blind Guess): Skip completely — losing 1 mark can shift rank by 1,000+ seats."
          )
        ),
        AiAnalysisSection(
          heading = "Trap Detection Checklist",
          bullets = listOf(
            "Underline trigger words: NOT correct, INCORRECT, EXCEPT, ONLY.",
            "For Assertion-Reason: test A alone, test R alone, then join with \"BECAUSE\" to verify causation.",
            "Track silly mistakes separately from concept gaps inside your Error Diary after each mock."
          )
        )
      ),
      summaryLine = "Eliminating just 6–8 avoidable negative marks adds +30 to +40 points with zero extra syllabus reading."
    )
  }

  private fun reportSevenDayPlan(
    chapters: List<NeetChapter>,
    testScores: List<NeetTestScore>,
    subjectTimes: List<SubjectTimeBreakdown>,
    days: List<DaySummary>,
    weightageWindow: WeightageWindow = WeightageWindow.FIVE_YEAR
  ): AiAnalysisReport {
    val prioritized = chapters
      .map { it to chapterPriorityScore(it, weightageWindow) }
      .filter { it.second > 0 }
      .sortedByDescending { it.second }
      .map { it.first }

    val latest = testScores.maxByOrNull { it.date }
    val weakSub = if (latest != null) {
      listOf(
        "Physics" to latest.physicsScore,
        "Chemistry" to latest.chemistryScore,
        "Botany" to latest.botanyScore,
        "Zoology" to latest.zoologyScore
      ).minByOrNull { it.second }?.first ?: "Physics"
    } else {
      subjectTimes.filter { it.name != "Habits & Tasks" }.minByOrNull { it.seconds }?.name ?: "Physics"
    }

    val unrevised = chapters.filter { it.isCompleted && (!it.isRevisionDone || it.ncertReadCount == 0) }
    val pick = { idx: Int -> prioritized.getOrNull(idx)?.let { "${it.name} (${it.subject})" } ?: "Mixed high-yield PYQ drill" }
    val revPick = { idx: Int -> unrevised.getOrNull(idx)?.let { "${it.name} (${it.subject})" } ?: "Formula & Error Diary sweep" }

    val bestDays = days.filter { it.isBest }
    val dailyTarget = if (bestDays.isNotEmpty()) DateUtils.formatTimeWords(bestDays.map { it.totalTimeSeconds }.average().toLong()) else "6h"

    return AiAnalysisReport(
      questionId = Q_SEVEN_DAY_PLAN,
      title = "Smart Next 7-Day Study Plan",
      badge = "Daily Target: $dailyTarget",
      accentColorHex = 0xFF0EA5E9,
      headlineMetrics = listOf(
        "Weak Focus" to weakSub,
        "Target/Day" to dailyTarget,
        "Backlog" to "${prioritized.size}",
        "Revisions" to "${unrevised.size}"
      ),
      sections = listOf(
        AiAnalysisSection(
          heading = "Day-by-Day Blueprint",
          bullets = listOf(
            "Day 1: Core — ${pick(0)} | Drill 40 MCQs in $weakSub.",
            "Day 2: Core — ${pick(1)} | Revise ${revPick(0)}.",
            "Day 3: Deep Practice — PYQs & A&R for Days 1–2 chapters + $weakSub timed set.",
            "Day 4: Core — ${pick(2)} | Revise ${revPick(1)}.",
            "Day 5: Core — ${pick(3)} | NCERT exception & diagram active recall.",
            "Day 6: Full-length 3h 20m Mock Test (strict OMR pacing) + score entry.",
            "Day 7: Complete Error Diary analysis + re-solve every wrong MCQ from Day 6."
          )
        )
      ),
      summaryLine = "Tailored dynamically to your priority backlog, pending revisions, weak subject ($weakSub), and Green-day capacity."
    )
  }
}
