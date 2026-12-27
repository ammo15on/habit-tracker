package com.example

import com.example.data.model.NeetChapter
import com.example.util.NeetWeightageKnowledge
import com.example.util.OcrLineBox
import com.example.util.OfflineMcqParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineMcqParserTest {

  private val sampleChapters = NeetWeightageKnowledge.ALL_CHAPTERS.mapIndexed { idx, cw ->
    NeetChapter(
      id = (idx + 1).toLong(),
      name = cw.chapterName,
      subject = cw.subject
    )
  }

  @Test
  fun parseAnswerKeyText_parsesAll65ItemsFromCellPdfPage5() {
    val rawPage5Key = """
      Answer Key
      1. (a)  2. (c)  3. (d)  4. (a)  5. (c)  6. (c)  7. (d)  8. (a)  9. (a)  10. (c)
      11. (a)  12. (a)  13. (d)  14. (d)  15. (d)  16. (a)  17. (b)  18. (d)  19. (a)  20. (c)
      21. (d)  22. (c)  23. (b)  24. (c)  25. (a)  26. (b)  27. (d)  28. (b)  29. (d)  30. (c)
      31. (d)  32. (c)  33. (a)  34. (c)  35. (a)  36. (d)  37. (a)  38. (c)  39. (b)  40. (d)
      41. (c)  42. (d)  43. (d)  44. (a)  45. (d)  46. (d)  47. (b)  48. (c)  49. (b)  50. (a)
      51. (d)  52. (b)  53. (c)  54. (b)  55. (b)  56. (d)  57. (b)  58. (d)  59. (c)  60. (b)
      61. (d)  62. (d)  63. (b)  64. (c)  65. (a)
    """.trimIndent()

    val keyMap = OfflineMcqParser.parseAnswerKeyText(rawPage5Key)

    assertEquals(65, keyMap.size)
    assertEquals("A", keyMap[1])
    assertEquals("C", keyMap[2])
    assertEquals("D", keyMap[3])
    assertEquals("A", keyMap[4])
    assertEquals("A", keyMap[9])
    assertEquals("A", keyMap[33])
    assertEquals("D", keyMap[46])
    assertEquals("A", keyMap[50])
    assertEquals("A", keyMap[65])
  }

  @Test
  fun detectDocumentHeaderChapter_locksCellTheUnitOfLife() {
    val headers = listOf(
      "CHAPTER 8",
      "Cell: The Unit of Life",
      "300 Chapter & Topicwise NEET PYQ's",
      "Cell: The Unit of Life 301",
      "302 Chapter & Topicwise NEET PYQ's",
      "Cell: The Unit of Life 303"
    )

    val detected = OfflineMcqParser.detectDocumentHeaderChapter(headers, sampleChapters)

    assertNotNull(detected)
    assertEquals("Cell: The Unit of Life", detected!!.name)
    assertEquals("Botany", detected.subject)
  }

  @Test
  fun matchKnownChapter_classifiesCellQuestionsCorrectlyWithoutCellDivisionConfusion() {
    val q1 = OfflineMcqParser.matchKnownChapter(
      "The concept of Omnis cellula-e cellula regarding cell division was first proposed by Rudolf Virchow",
      sampleChapters,
      "General"
    )
    assertEquals("Cell: The Unit of Life", q1?.name)

    val q9 = OfflineMcqParser.matchKnownChapter(
      "Inclusion bodies of blue-green, purple and green photosynthetic bacteria are Gas vacuoles Centrioles Microtubules Contractile vacuoles",
      sampleChapters,
      "General"
    )
    assertEquals("Cell: The Unit of Life", q9?.name)

    val q25 = OfflineMcqParser.matchKnownChapter(
      "The organelles that are included in the endomembrane system are Endoplasmic reticulum Golgi complex Lysosomes and Vacuoles",
      sampleChapters,
      "General"
    )
    assertEquals("Cell: The Unit of Life", q25?.name)

    val q50 = OfflineMcqParser.matchKnownChapter(
      "Match List-I with List-II Fleming Chromatin Robert Brown Nucleus George Palade Ribosomes Camillo Golgi cisternae",
      sampleChapters,
      "General"
    )
    assertEquals("Cell: The Unit of Life", q50?.name)

    val q63 = OfflineMcqParser.matchKnownChapter(
      "Nuclear envelope is a derivative of Rough endoplasmic reticulum",
      sampleChapters,
      "General"
    )
    assertEquals("Cell: The Unit of Life", q63?.name)

    // Ensure Cell Cycle and Cell Division questions still classify accurately
    val cellCycleQ = OfflineMcqParser.matchKnownChapter(
      "During Meiosis I, crossing over between homologous chromosomes occurs in pachytene stage forming chiasmata",
      sampleChapters,
      "General"
    )
    assertEquals("Cell Cycle and Cell Division", cellCycleQ?.name)
  }

  @Test
  fun orderLinesByColumnLayout_separatesTopBannerTwoColumnsAndBottomAnswerKey() {
    val pageW = 1000
    val pageH = 1400
    val rawLines = listOf(
      // Running top header
      OcrLineBox("Cell: The Unit of Life 303", 680, 40, 940, 72),
      // Left column
      OcrLineBox("57. Match List-I with List-II", 70, 180, 450, 210),
      OcrLineBox("a. A-i B-iv C-iii D-ii", 90, 410, 420, 438),
      OcrLineBox("61. Which of the following is true for nucleolus?", 70, 860, 460, 890),
      OcrLineBox("a. Larger nucleoli are present in dividing cells.", 90, 905, 450, 932),
      // Right column
      OcrLineBox("c. It takes part in spindle formation.", 540, 180, 910, 210),
      OcrLineBox("d. It is a site for active ribosomal RNA synthesis", 540, 225, 920, 255),
      OcrLineBox("63. Nuclear envelope is a derivative of:", 530, 320, 900, 350),
      OcrLineBox("b. Rough endoplasmic reticulum", 545, 365, 900, 392),
      // Bottom full-width Answer Key section
      OcrLineBox("Answer Key", 410, 1060, 590, 1105),
      OcrLineBox("1. (a) 2. (c) 3. (d) 4. (a) 5. (c) 6. (c) 7. (d) 8. (a) 9. (a) 10. (c)", 70, 1135, 930, 1165),
      OcrLineBox("61. (d) 62. (d) 63. (b) 64. (c) 65. (a)", 70, 1210, 520, 1240)
    )

    val layout = OfflineMcqParser.orderLinesByColumnLayout(rawLines, pageW, pageH)

    assertTrue("Expected two-column detection", layout.isTwoColumn)
    assertTrue(layout.topBanners.any { it.text.contains("Cell: The Unit of Life") })
    assertEquals(4, layout.leftColumn.size)
    assertEquals(4, layout.rightColumn.size)
    assertTrue(layout.leftColumn.first().text.startsWith("57."))
    assertTrue(layout.leftColumn.last().text.startsWith("a. Larger nucleoli"))
    assertTrue(layout.rightColumn.first().text.startsWith("c. It takes part"))
    assertTrue(layout.rightColumn.last().text.startsWith("b. Rough endoplasmic"))
    assertTrue(layout.bottomSection.any { it.text.contains("Answer Key") })
    assertTrue(layout.bottomSection.any { it.text.contains("65. (a)") })
  }
}
