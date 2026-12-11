package ru.ingroupsts.porog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StaircaseTest {
    private val config = SessionConfig(axis = Axis.L)

    private fun state(
        dose: Int = 3,
        consecutiveCorrect: Int = 0,
        direction: Direction = Direction.NONE,
        reversals: List<Int> = emptyList(),
        boundaryHits: Int = 0,
        trialIndex: Int = 0,
    ) = StaircaseState(
        dose = Dose.of(dose),
        consecutiveCorrect = consecutiveCorrect,
        direction = direction,
        reversals = reversals.map { Dose.of(it) },
        boundaryHits = boundaryHits,
        trialIndex = trialIndex,
    )

    @Test
    fun firstCorrectDoesNotMoveDose() {
        val next = Staircase.applyAnswer(StaircaseState(), correct = true)
        assertEquals(Dose.START, next.dose)
        assertEquals(1, next.consecutiveCorrect)
        assertEquals(1, next.trialIndex)
        assertEquals(Direction.NONE, next.direction)
    }

    @Test
    fun twoCorrectInARowMoveDownAndResetCounter() {
        val first = Staircase.applyAnswer(StaircaseState(), correct = true)
        val second = Staircase.applyAnswer(first, correct = true)
        assertEquals(Dose.of(2), second.dose)
        assertEquals(0, second.consecutiveCorrect)
        assertEquals(Direction.DOWN, second.direction)
        assertEquals(2, second.trialIndex)
    }

    @Test
    fun errorMovesUpAndResetsCounter() {
        val state = state(consecutiveCorrect = 1, direction = Direction.NONE)
        val next = Staircase.applyAnswer(state, correct = false)
        assertEquals(Dose.of(4), next.dose)
        assertEquals(0, next.consecutiveCorrect)
        assertEquals(Direction.UP, next.direction)
    }

    @Test
    fun reversalIsRecordedAtDoseBeforeChange() {
        val state = state(dose = 3, direction = Direction.DOWN)
        val next = Staircase.applyAnswer(state, correct = false)
        assertEquals(listOf(Dose.of(3)), next.reversals)
        assertEquals(Direction.UP, next.direction)
    }

    @Test
    fun reversalFromUpToDownIsRecorded() {
        val state = state(dose = 3, consecutiveCorrect = 1, direction = Direction.UP)
        val next = Staircase.applyAnswer(state, correct = true)
        assertEquals(listOf(Dose.of(3)), next.reversals)
        assertEquals(Direction.DOWN, next.direction)
    }

    @Test
    fun lowerBoundaryIsCountedAndDoseStaysAtOne() {
        val state = state(dose = 1, consecutiveCorrect = 1, direction = Direction.DOWN)
        val next = Staircase.applyAnswer(state, correct = true)
        assertEquals(Dose.of(1), next.dose)
        assertEquals(1, next.boundaryHits)
    }

    @Test
    fun upperBoundaryIsCountedAndDoseStaysAtFive() {
        val state = state(dose = 5, direction = Direction.UP)
        val next = Staircase.applyAnswer(state, correct = false)
        assertEquals(Dose.of(5), next.dose)
        assertEquals(1, next.boundaryHits)
    }

    @Test
    fun movingInSameDirectionIsNotAReversal() {
        val state = state(dose = 3, direction = Direction.DOWN)
        val next = Staircase.applyAnswer(state, correct = true)
        assertEquals(emptyList<Dose>(), next.reversals)
    }

    @Test
    fun stopsAtMaxTrials() {
        val decision = Staircase.decideStop(state(trialIndex = 30), config)
        assertTrue(decision.shouldStop)
        assertEquals(StopCause.MAX_TRIALS, decision.cause)
    }

    @Test
    fun maxReversalsStopsOnlyAfterMinTrials() {
        val early = Staircase.decideStop(
            state(reversals = listOf(2, 3, 2, 3, 2, 3), trialIndex = 15),
            config,
        )
        assertFalse(early.shouldStop)
        val late = Staircase.decideStop(
            state(reversals = listOf(2, 3, 2, 3, 2, 3), trialIndex = 16),
            config,
        )
        assertTrue(late.shouldStop)
        assertEquals(StopCause.MAX_REVERSALS, late.cause)
    }

    @Test
    fun bankExhaustionAndAbortHavePriority() {
        assertEquals(
            StopCause.ABORTED,
            Staircase.decideStop(state(), config, bankExhausted = true, aborted = true).cause,
        )
        assertEquals(
            StopCause.BANK_EXHAUSTED,
            Staircase.decideStop(state(), config, bankExhausted = true).cause,
        )
    }
}
