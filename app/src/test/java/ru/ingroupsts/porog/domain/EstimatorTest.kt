package ru.ingroupsts.porog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class EstimatorTest {
    private val config = SessionConfig(axis = Axis.L, maxTrials = 30, minTrials = 16, maxReversals = 100)

    private fun simulated(theta: Double, slope: Double, seed: Long): SimulationRun =
        simulateStaircase(SimulatedRespondent(theta, slope, random = SeededRandom(seed)), config)

    private fun trial(dose: Int, correct: Boolean, responseTimeMs: Long = 600L) = Trial(
        pairId = "p-$dose-$correct-$responseTimeMs",
        axis = Axis.L,
        actualDose = Dose.of(dose),
        displayedEditedSide = EditedSide.A,
        selectedSide = if (correct) EditedSide.A else EditedSide.B,
        correct = correct,
        responseTimeMs = responseTimeMs,
        confidence = Confidence.MEDIUM,
        attentionFlag = attentionFlagFor(responseTimeMs),
    )

    @Test
    fun psychometricFunctionHitsSeventyPointSevenAtTheta() {
        assertEquals(0.707, Psychometric.probability(2.5, 2.5, 0.8), 1e-9)
        assertEquals(0.707, Psychometric.probability(0.0, 0.0, 0.2), 1e-9)
        assertEquals(0.707, Psychometric.probability(6.0, 6.0, 4.0), 1e-9)
    }

    @Test
    fun fitRecoversThresholdFromOneSimulatedSession() {
        val run = simulated(2.5, 0.8, seed = 0L)
        val fit = ThresholdEstimator.fit(run.trials)
        assertTrue(fit != null)
        assertTrue(abs(fit!!.theta - 2.5) <= 0.75)
    }

    @Test
    fun bootstrapIsDeterministicForFixedSeed() {
        val run = simulated(2.5, 0.8, seed = 0L)
        val first = ThresholdEstimator.bootstrapThresholds(run.trials, seed = 123L, samples = 20)
        val second = ThresholdEstimator.bootstrapThresholds(run.trials, seed = 123L, samples = 20)
        assertEquals(first, second)
        assertEquals(20, first.size)
    }

    @Test
    fun recoveryOverTwoHundredSeedsMeetsAcceptanceRule() {
        var within = 0
        var absoluteError = 0.0
        for (seed in 0 until 200) {
            val run = simulated(2.5, 0.8, seed = seed.toLong())
            val fit = ThresholdEstimator.fit(run.trials)
            assertTrue(fit != null)
            val theta = fit!!.theta
            absoluteError += abs(theta - 2.5)
            if (abs(theta - 2.5) <= 0.75) within++
        }
        val meanAbsoluteError = absoluteError / 200.0
        assertTrue("within ±0.75: $within of 200", within >= 180)
        assertTrue("MAE: $meanAbsoluteError", meanAbsoluteError < 0.5)
    }

    @Test
    fun estimatedSessionHasThresholdAndInterval() {
        val run = simulated(2.5, 0.8, seed = 0L)
        val result = ThresholdEstimator.evaluateSession(
            config = config,
            trials = run.trials,
            reversalCount = run.state.reversals.size,
            seed = 0L,
            startedAt = 0L,
            finishedAt = 1L,
        )
        assertTrue(result.status is SessionStatus.Estimated)
        assertTrue(result.threshold!! in 0.5..5.5)
        assertTrue(result.ciLow!! < result.ciHigh!!)
    }

    @Test
    fun tooFewTrialsIsNotEstimable() {
        val trials = (1..10).map { trial(dose = 3, correct = it % 2 == 0) }
        val result = estimate(trials, reversalCount = 4)
        assertEquals(
            SessionStatus.NotEstimable(NotEstimableReason.TOO_FEW_TRIALS),
            result.status,
        )
    }

    @Test
    fun allSameAnswersAreNoVariation() {
        val trials = (1..20).map { trial(dose = 3, correct = true) }
        val result = estimate(trials, reversalCount = 5)
        assertEquals(
            SessionStatus.NotEstimable(NotEstimableReason.NO_VARIATION),
            result.status,
        )
    }

    @Test
    fun tooFewReversalsIsNotEstimable() {
        val trials = (1..20).map { trial(dose = 3, correct = it % 2 == 0) }
        val result = estimate(trials, reversalCount = 2)
        assertEquals(
            SessionStatus.NotEstimable(NotEstimableReason.TOO_FEW_REVERSALS),
            result.status,
        )
    }

    @Test
    fun inattentiveSessionIsNotEstimable() {
        val run = simulated(2.5, 0.8, seed = 0L)
        val fast = run.trials.map { it.copy(responseTimeMs = 100L, attentionFlag = true) }
        val result = estimate(fast, reversalCount = run.state.reversals.size)
        assertEquals(
            SessionStatus.NotEstimable(NotEstimableReason.INATTENTIVE),
            result.status,
        )
    }

    @Test
    fun highThresholdSimulationIsOutOfRange() {
        val run = simulated(5.8, 0.8, seed = 3L)
        val result = estimate(run.trials, reversalCount = run.state.reversals.size, seed = 3L)
        assertEquals(
            SessionStatus.NotEstimable(NotEstimableReason.OUT_OF_RANGE),
            result.status,
        )
    }

    @Test
    fun chanceRespondentIsNotEstimable() {
        val run = simulateStaircase(ChanceRespondent(SeededRandom(1L)), config)
        val result = estimate(run.trials, reversalCount = run.state.reversals.size)
        assertTrue(result.status is SessionStatus.NotEstimable)
        assertTrue(
            result.status == SessionStatus.NotEstimable(NotEstimableReason.TOO_FEW_REVERSALS) ||
                result.status == SessionStatus.NotEstimable(NotEstimableReason.NO_VARIATION)
        )
    }

    @Test
    fun abortedAndBankExhaustedHaveOwnReasons() {
        val trials = (1..20).map { trial(dose = 3, correct = it % 2 == 0) }
        assertEquals(
            SessionStatus.NotEstimable(NotEstimableReason.ABORTED),
            estimate(trials, reversalCount = 5, aborted = true).status,
        )
        assertEquals(
            SessionStatus.NotEstimable(NotEstimableReason.BANK_EXHAUSTED),
            estimate(trials, reversalCount = 5, bankExhausted = true).status,
        )
    }

    private fun estimate(
        trials: List<Trial>,
        reversalCount: Int,
        seed: Long = 7L,
        aborted: Boolean = false,
        bankExhausted: Boolean = false,
    ): SessionResult = ThresholdEstimator.evaluateSession(
        config = config,
        trials = trials,
        reversalCount = reversalCount,
        seed = seed,
        startedAt = 0L,
        finishedAt = 1L,
        aborted = aborted,
        bankExhausted = bankExhausted,
    )
}
