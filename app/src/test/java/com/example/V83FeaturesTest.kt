package com.example

import com.example.data.model.DayRatingAutoRules
import com.example.data.model.RatingType
import com.example.util.GoogleTaskItem
import com.example.util.GoogleTasksSyncManager
import com.example.util.McqDiagramStorage
import com.example.util.OfflineMcqParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class V83FeaturesTest {

  @Test
  fun autoDayRating_thresholdsAndManualOverride() {
    // Under or equal 1 hour stays unrated
    val zero = DayRatingAutoRules.resolve(manualRating = null, totalSeconds = 0L)
    assertNull(zero.rating)
    assertFalse(zero.isAuto)

    val exactly1h = DayRatingAutoRules.resolve(manualRating = null, totalSeconds = 3600L)
    assertNull(exactly1h.rating)
    assertFalse(exactly1h.isAuto)

    // Strictly over 1 hour up to 4 hours -> AVERAGE (auto)
    val over1h = DayRatingAutoRules.resolve(manualRating = null, totalSeconds = 3601L)
    assertEquals(RatingType.AVERAGE, over1h.rating)
    assertTrue(over1h.isAuto)

    val exactly4h = DayRatingAutoRules.resolve(manualRating = null, totalSeconds = 14400L)
    assertEquals(RatingType.AVERAGE, exactly4h.rating)
    assertTrue(exactly4h.isAuto)

    // Strictly over 4 hours -> BEST (auto)
    val over4h = DayRatingAutoRules.resolve(manualRating = null, totalSeconds = 14401L)
    assertEquals(RatingType.BEST, over4h.rating)
    assertTrue(over4h.isAuto)

    // Manual rating always wins and isAuto = false
    val manualWorst = DayRatingAutoRules.resolve(manualRating = RatingType.WORST, totalSeconds = 20000L)
    assertEquals(RatingType.WORST, manualWorst.rating)
    assertFalse(manualWorst.isAuto)

    val manualBest = DayRatingAutoRules.resolve(manualRating = RatingType.BEST, totalSeconds = 120L)
    assertEquals(RatingType.BEST, manualBest.rating)
    assertFalse(manualBest.isAuto)
  }

  @Test
  fun shouldFlagWholePage_visualTableMatchAndAssertionReason() {
    assertTrue(
      OfflineMcqParser.shouldFlagWholePage(
        questionText = "Assertion (A): Mitochondria are semi-autonomous organelles. Reason (R): They contain DNA.",
        hasVisualCrop = false
      )
    )
    assertTrue(
      OfflineMcqParser.shouldFlagWholePage(
        questionText = "Given below are two statements: Statement-I: Mycoplasma lacks cell wall. Statement-II: It passes through filter.",
        hasVisualCrop = false
      )
    )
    assertTrue(
      OfflineMcqParser.shouldFlagWholePage(
        questionText = "Match List-I with List-II and choose the correct answer.",
        hasVisualCrop = false
      )
    )
    assertTrue(
      OfflineMcqParser.shouldFlagWholePage(
        questionText = "Simple stem",
        hasVisualCrop = true
      )
    )
    assertTrue(
      OfflineMcqParser.shouldFlagWholePage(
        questionText = "Simple stem",
        hasVisualCrop = false,
        isTableLike = true
      )
    )
    assertFalse(
      OfflineMcqParser.shouldFlagWholePage(
        questionText = "Which organelle is known as the powerhouse of the cell?",
        hasVisualCrop = false,
        isTableLike = false
      )
    )
  }

  @Test
  fun findUnreferencedPaths_preservesSharedSourcePages() {
    val sharedPage = "/files/neet_page_sources/page_1.jpg"
    val crop1 = "/files/neet_diagrams/crop_1.jpg"
    val crop2 = "/files/neet_diagrams/crop_2.jpg"

    // Deleting Q1 while Q2 still references sharedPage keeps sharedPage
    val unrefPartial = McqDiagramStorage.findUnreferencedPaths(
      candidatePaths = listOf(crop1, sharedPage, null, ""),
      remainingReferencedPaths = setOf(crop2, sharedPage)
    )
    assertEquals(listOf(crop1), unrefPartial)

    // Deleting Q2 (last reference) frees both crop2 and sharedPage
    val unrefAll = McqDiagramStorage.findUnreferencedPaths(
      candidatePaths = listOf(crop2, sharedPage, sharedPage),
      remainingReferencedPaths = emptySet()
    )
    assertEquals(listOf(crop2, sharedPage), unrefAll)
  }

  @Test
  fun googleTasks_parseListsParseTasksAndDeduplicate() {
    val listsJson = """
      {
        "items": [
          { "id": "list_1", "title": "NEET Prep" },
          { "id": "  ", "title": "Blank" }
        ]
      }
    """.trimIndent()
    val lists = GoogleTasksSyncManager.parseTaskListsJson(listsJson)
    assertEquals(listOf("list_1" to "NEET Prep"), lists)

    val tasksJson = """
      {
        "items": [
          { "id": "t1", "title": "Revise Cell", "notes": "Chapter 8", "due": "2026-12-30T00:00:00.000Z", "status": "needsAction" },
          { "id": "t2", "title": "Done task", "status": "completed" },
          { "id": "t3", "title": "Hidden task", "hidden": true, "status": "needsAction" },
          { "id": "t4", "title": "Deleted task", "deleted": true, "status": "needsAction" },
          { "id": "t5", "title": "No due date", "status": "needsAction" }
        ]
      }
    """.trimIndent()
    val parsed = GoogleTasksSyncManager.parseTasksJson(tasksJson, "NEET Prep")
    assertEquals(2, parsed.size)
    assertEquals("t1", parsed[0].googleTaskId)
    assertEquals("2026-12-30", parsed[0].dueDate)
    assertEquals("Chapter 8", parsed[0].notes)
    assertEquals("t5", parsed[1].googleTaskId)
    assertNull(parsed[1].dueDate)

    val newOnly = GoogleTasksSyncManager.filterNewTasks(
      fetched = parsed + GoogleTaskItem("t6", "Extra", "", null, "NEET Prep"),
      existingGoogleTaskIds = setOf("t1")
    )
    assertEquals(listOf("t5", "t6"), newOnly.map { it.googleTaskId })
  }
}
