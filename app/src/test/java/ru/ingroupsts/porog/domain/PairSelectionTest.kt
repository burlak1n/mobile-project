package ru.ingroupsts.porog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PairSelectionTest {
    private fun pair(
        id: String,
        axis: Axis = Axis.L,
        dose: Int = 3,
        editedSide: EditedSide = EditedSide.A,
    ) = TextPair(
        id = id,
        axis = axis,
        dose = Dose.of(dose),
        episodeId = "e-$id",
        textA = "версия A $id",
        textB = "версия B $id",
        editedSide = editedSide,
    )

    @Test
    fun exactDoseWinsAndIsDeterministic() {
        val pairs = listOf(pair("b", dose = 3), pair("a", dose = 3), pair("c", dose = 2))
        val selection = selectPair(pairs, Axis.L, Dose.of(3), emptySet())
        assertEquals(PairSelection.Found(pairs[1]), selection)
    }

    @Test
    fun usedPairIsSkipped() {
        val pairs = listOf(pair("a", dose = 3), pair("b", dose = 3))
        val selection = selectPair(pairs, Axis.L, Dose.of(3), setOf("a"))
        assertEquals("b", (selection as PairSelection.Found).pair.id)
    }

    @Test
    fun neighbourDoseIsUsedWhenExactDoseIsGone() {
        val pairs = listOf(pair("high", dose = 4), pair("low", dose = 2))
        val selection = selectPair(pairs, Axis.L, Dose.of(3), emptySet())
        assertEquals("low", (selection as PairSelection.Found).pair.id)
    }

    @Test
    fun exhaustedWhenNoPairsAtTargetOrNeighbour() {
        val pairs = listOf(pair("far", dose = 5))
        assertEquals(PairSelection.Exhausted, selectPair(pairs, Axis.L, Dose.of(3), emptySet()))
    }

    @Test
    fun exhaustedWhenOnlyOtherAxisRemains() {
        val pairs = listOf(pair("s", axis = Axis.S, dose = 3))
        assertEquals(PairSelection.Exhausted, selectPair(pairs, Axis.L, Dose.of(3), emptySet()))
    }

    @Test
    fun fallbackTakesNearestAnyDoseSoSessionCanFinish() {
        val pairs = listOf(pair("far", dose = 5), pair("near", dose = 4))
        val selection = selectPairWithFallback(pairs, Axis.L, Dose.of(1), emptySet())
        assertEquals("near", (selection as PairSelection.Found).pair.id)
    }

    @Test
    fun fallbackIsExhaustedOnlyWhenEverythingIsUsed() {
        val pairs = listOf(pair("a", dose = 5))
        assertEquals(
            PairSelection.Exhausted,
            selectPairWithFallback(pairs, Axis.L, Dose.of(1), setOf("a")),
        )
    }

    @Test
    fun swapIsDeterministicAndChangesDisplayedSide() {
        assertEquals(swapSidesFor(7L, 3), swapSidesFor(7L, 3))
        val pair = pair("x", editedSide = EditedSide.A)
        val straight = presentPair(pair, swap = false)
        val swapped = presentPair(pair, swap = true)
        assertEquals(EditedSide.A, straight.displayedEditedSide)
        assertEquals(EditedSide.B, swapped.displayedEditedSide)
        assertEquals(pair.textA, straight.textA)
        assertEquals(pair.textB, swapped.textA)
    }

    @Test
    fun correctnessUsesDisplayedSideNotBankSide() {
        val pair = pair("x", editedSide = EditedSide.A)
        val presented = presentPair(pair, swap = true)
        assertTrue(isCorrect(EditedSide.B, presented.displayedEditedSide))
        assertFalse(isCorrect(EditedSide.A, presented.displayedEditedSide))
    }

    @Test
    fun attentionFlagsFastResponsesAndRate() {
        val fast = trial(id = "a", responseTimeMs = 200)
        val slow = trial(id = "b", responseTimeMs = 900)
        assertTrue(attentionFlagFor(200))
        assertFalse(attentionFlagFor(300))
        assertEquals(0.5, attentionRate(listOf(fast, slow)), 1e-9)
        assertEquals(0.0, attentionRate(emptyList()), 1e-9)
    }

    private fun trial(id: String, responseTimeMs: Long) = Trial(
        pairId = id,
        axis = Axis.L,
        actualDose = Dose.of(3),
        displayedEditedSide = EditedSide.A,
        selectedSide = EditedSide.A,
        correct = true,
        responseTimeMs = responseTimeMs,
        confidence = Confidence.MEDIUM,
        attentionFlag = attentionFlagFor(responseTimeMs),
    )
}
