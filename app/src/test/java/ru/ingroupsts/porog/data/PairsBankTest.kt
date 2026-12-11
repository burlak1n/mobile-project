package ru.ingroupsts.porog.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import ru.ingroupsts.porog.domain.Axis
import ru.ingroupsts.porog.domain.Dose
import java.io.File

class PairsBankTest {
    private fun assetFile(): File {
        val candidates = listOf(
            File("src/main/assets/pairs.json"),
            File("app/src/main/assets/pairs.json"),
            File("../app/src/main/assets/pairs.json"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("pairs.json not found from ${File(".").absolutePath}")
    }

    @Test
    fun assetContainsEnoughPairsForEveryAxisAndDose() {
        val pairs = PairsBank.parse(assetFile().readText())
        assertTrue("expected at least 45 pairs, got ${pairs.size}", pairs.size >= 45)
        assertEquals(90, pairs.size)
        assertEquals(pairs.size, pairs.map { it.id }.toSet().size)

        for (axis in Axis.entries) {
            for (dose in Dose.MIN..Dose.MAX) {
                val matching = pairs.filter { it.axis == axis && it.dose.value == dose }
                assertTrue("$axis dose $dose has no pairs", matching.isNotEmpty())
                assertTrue("$axis dose $dose has too few pairs: ${matching.size}", matching.size >= 3)
            }
            assertEquals("axis $axis must support a 30-trial session", 30, pairs.count { it.axis == axis })
        }
    }

    @Test
    fun textsAreNonEmptyAndEditedSideIsValid() {
        val pairs = PairsBank.parse(assetFile().readText())
        pairs.forEach { pair ->
            assertTrue(pair.textA.isNotBlank())
            assertTrue(pair.textB.isNotBlank())
            assertFalse(pair.textA == pair.textB)
            assertTrue(pair.editedSide == ru.ingroupsts.porog.domain.EditedSide.A || pair.editedSide == ru.ingroupsts.porog.domain.EditedSide.B)
            assertTrue(pair.episodeId.isNotBlank())
        }
    }

    @Test
    fun bothEditedSidesOccur() {
        val sides = PairsBank.parse(assetFile().readText()).map { it.editedSide }.toSet()
        assertEquals(2, sides.size)
    }

    @Test
    fun invalidDoseIsRejected() {
        assertParseFails(
            """{"pairs":[{"id":"x","axis":"L","dose":6,"episodeId":"e","textA":"a","textB":"b","editedSide":"A"}]}"""
        )
    }

    @Test
    fun emptyTextIsRejected() {
        assertParseFails(
            """{"pairs":[{"id":"x","axis":"L","dose":3,"episodeId":"e","textA":"  ","textB":"b","editedSide":"A"}]}"""
        )
    }

    @Test
    fun unknownAxisIsRejected() {
        assertParseFails(
            """{"pairs":[{"id":"x","axis":"Q","dose":3,"episodeId":"e","textA":"a","textB":"b","editedSide":"A"}]}"""
        )
    }

    @Test
    fun brokenJsonIsRejected() {
        assertParseFails("{not json")
    }

    private fun assertParseFails(json: String) {
        try {
            PairsBank.parse(json)
            fail("expected parse failure")
        } catch (expected: Exception) {
            // Ожидаемо: парсер отверг некорректный JSON.
        }
    }
}
