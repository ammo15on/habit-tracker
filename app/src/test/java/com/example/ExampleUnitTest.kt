package com.example

import com.example.data.model.HabitTask
import com.example.data.model.McqQuestion
import com.example.data.model.McqStatus
import com.example.data.model.NeetChapter
import com.example.ui.AnalyticsTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun analyticsTab_order_isDayWeekMonthNeet() {
    val tabs = AnalyticsTab.values()
    assertEquals(AnalyticsTab.DAY, tabs[0])
    assertEquals(AnalyticsTab.WEEK, tabs[1])
    assertEquals(AnalyticsTab.MONTH, tabs[2])
    assertEquals(AnalyticsTab.NEET, tabs[3])
  }

  @Test
  fun neetChapter_defaults_and_toggle() {
    val chapter = NeetChapter(
      name = "Cell: The Unit of Life",
      subject = "Botany"
    )
    assertFalse(chapter.isCompleted)
    assertFalse(chapter.isPyqDone)
    assertFalse(chapter.isRevisionDone)
    assertFalse(chapter.isExerciseDone)
    assertFalse(chapter.isArDone)
    assertEquals(0, chapter.ncertReadCount)

    val updated = chapter.copy(
      isCompleted = true,
      isPyqDone = true,
      isExerciseDone = true,
      isArDone = true,
      ncertReadCount = 3,
      isRevisionDone = true
    )
    assertTrue(updated.isCompleted)
    assertTrue(updated.isPyqDone)
    assertTrue(updated.isExerciseDone)
    assertTrue(updated.isArDone)
    assertEquals(3, updated.ncertReadCount)
    assertTrue(updated.isRevisionDone)
  }

  @Test
  fun mcqQuestion_neetScoring_andSpacedWrongMastery() {
    val t0 = 1_000_000_000L
    val base = McqQuestion(
      chapterName = "Wave Optics",
      subject = "Physics",
      questionText = "Fringe width depends on?",
      optionA = "Wavelength",
      optionB = "Mass",
      optionC = "Charge",
      optionD = "Density",
      correctOption = "A"
    )
    val wrong = base.applyAttemptOutcome("B", nowMs = t0)
    assertEquals(-1, wrong.scoreDelta)
    assertEquals(McqStatus.WRONG, wrong.updatedQuestion.statusEnum())
    assertEquals(0, wrong.updatedQuestion.wrongStreakCorrectCount)

    // 1st correct try keeps it in WRONG at 1/2
    val firstCorrect = wrong.updatedQuestion.applyAttemptOutcome("A", nowMs = t0 + McqQuestion.DAY_MS)
    assertEquals(4, firstCorrect.scoreDelta)
    assertEquals(McqStatus.WRONG, firstCorrect.updatedQuestion.statusEnum())
    assertEquals(1, firstCorrect.updatedQuestion.wrongStreakCorrectCount)

    // Correct try after only 3 days must NOT graduate yet
    val tooEarly = firstCorrect.updatedQuestion.applyAttemptOutcome("A", nowMs = t0 + 4 * McqQuestion.DAY_MS)
    assertEquals(McqStatus.WRONG, tooEarly.updatedQuestion.statusEnum())
    assertEquals(1, tooEarly.updatedQuestion.wrongStreakCorrectCount)

    // Correct try >= 7 days after 1st correct try graduates to CORRECT
    val graduated = tooEarly.updatedQuestion.applyAttemptOutcome("A", nowMs = t0 + 8 * McqQuestion.DAY_MS)
    assertEquals(4, graduated.scoreDelta)
    assertEquals(McqStatus.CORRECT, graduated.updatedQuestion.statusEnum())
    assertTrue(graduated.graduatedFromWrong)
  }
}
