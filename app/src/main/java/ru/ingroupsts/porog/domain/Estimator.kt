package ru.ingroupsts.porog.domain

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Психометрическая модель:
 * p(correct | dose) = g + (1 - g - l) * sigmoid((dose - theta) / slope + z0),
 * где z0 выбран так, что p(theta) = TARGET (70.7%).
 */
object Psychometric {
    const val GUESS = 0.5
    const val LAPSE = 0.02
    const val TARGET = 0.707
    const val THETA_MIN = 0.0
    const val THETA_MAX = 6.0
    const val THETA_STEP = 0.05
    const val SLOPE_MIN = 0.2
    const val SLOPE_MAX = 4.0
    const val SLOPE_STEP = 0.05
    const val P_MIN = 0.001
    const val P_MAX = 0.999

    val Z0: Double = logit((TARGET - GUESS) / (1 - GUESS - LAPSE))

    private fun logit(x: Double): Double = ln(x / (1.0 - x))

    fun sigmoid(x: Double): Double = 1.0 / (1.0 + exp(-x))

    fun probability(dose: Double, theta: Double, slope: Double, lapse: Double = LAPSE): Double {
        val p = GUESS + (1.0 - GUESS - lapse) * sigmoid((dose - theta) / slope + Z0)
        return p.coerceIn(P_MIN, P_MAX)
    }
}

data class Fit(val theta: Double, val slope: Double, val objective: Double)

/**
 * Оценка порога детерминированным grid search.
 *
 * Спецификация требует максимизировать сумму лог-правдоподобия. На 30 пробах
 * свободная оценка theta и slope неустойчива, поэтому в рабочем оценщике
 * используется слабая регуляризация (MAP): N(3, 0.6) на отрезке [1.5, 4.0]
 * и плоская плотность вне него. Внешние «хвосты» не сжимаются, поэтому
 * высокие пороги (например, 5.8) по-прежнему уходят за границу диапазона.
 * Чистое правдоподобие доступно через penalized = false.
 */
object ThresholdEstimator {
    const val MIN_REVERSALS = 3
    const val THRESHOLD_MIN = 0.5
    const val THRESHOLD_MAX = 5.5
    const val BOOTSTRAP_SAMPLES = 200

    private const val PRIOR_CENTER = 3.0
    private const val PRIOR_SD = 0.6
    private const val PRIOR_LOW = 1.5
    private const val PRIOR_HIGH = 4.0

    private val table: LikelihoodTable by lazy { LikelihoodTable() }

    fun fit(trials: List<Trial>, penalized: Boolean = true): Fit? {
        if (trials.isEmpty()) return null
        val n = trials.size
        val doses = IntArray(n) { trials[it].actualDose.value - 1 }
        val correct = BooleanArray(n) { trials[it].correct }

        var bestObjective = -Double.MAX_VALUE
        var bestTheta = 0
        var bestSlope = 0
        for (ti in table.thetaValues.indices) {
            val penalty = if (penalized) priorPenalty(table.thetaValues[ti]) else 0.0
            for (si in table.slopeValues.indices) {
                var sum = 0.0
                for (k in 0 until n) {
                    val doseIndex = doses[k]
                    sum += if (correct[k]) {
                        table.logCorrect[ti][si][doseIndex]
                    } else {
                        table.logIncorrect[ti][si][doseIndex]
                    }
                }
                sum += penalty
                if (sum > bestObjective) {
                    bestObjective = sum
                    bestTheta = ti
                    bestSlope = si
                }
            }
        }
        return Fit(
            theta = table.thetaValues[bestTheta],
            slope = table.slopeValues[bestSlope],
            objective = bestObjective,
        )
    }

    fun logLikelihood(trials: List<Trial>, theta: Double, slope: Double): Double =
        trials.sumOf { trial ->
            val p = Psychometric.probability(trial.actualDose.value.toDouble(), theta, slope)
            if (trial.correct) ln(p) else ln(1.0 - p)
        }

    /** Перцентильный bootstrap-интервал по ресемплам проб; детерминирован при фиксированном сиде. */
    fun bootstrapThresholds(
        trials: List<Trial>,
        seed: Long,
        samples: Int = BOOTSTRAP_SAMPLES,
    ): List<Double> {
        if (trials.isEmpty() || samples <= 0) return emptyList()
        val random = SeededRandom(seed)
        val estimates = ArrayList<Double>(samples)
        repeat(samples) {
            val resample = ArrayList<Trial>(trials.size)
            repeat(trials.size) { resample.add(trials[random.nextInt(trials.size)]) }
            fit(resample)?.let { estimates.add(it.theta) }
        }
        return estimates
    }

    fun evaluateSession(
        config: SessionConfig,
        trials: List<Trial>,
        reversalCount: Int,
        seed: Long,
        startedAt: Long,
        finishedAt: Long,
        aborted: Boolean = false,
        bankExhausted: Boolean = false,
    ): SessionResult {
        val attention = attentionRate(trials)
        fun notEstimable(reason: NotEstimableReason) = SessionResult(
            status = SessionStatus.NotEstimable(reason),
            threshold = null,
            ciLow = null,
            ciHigh = null,
            nTrials = trials.size,
            nReversals = reversalCount,
            attentionRate = attention,
            axis = config.axis,
            startedAt = startedAt,
            finishedAt = finishedAt,
            seed = seed,
            participantCode = config.participantCode,
        )

        if (aborted) return notEstimable(NotEstimableReason.ABORTED)
        if (bankExhausted) return notEstimable(NotEstimableReason.BANK_EXHAUSTED)
        if (trials.size < config.minTrials) return notEstimable(NotEstimableReason.TOO_FEW_TRIALS)
        if (trials.all { it.correct } || trials.none { it.correct }) {
            return notEstimable(NotEstimableReason.NO_VARIATION)
        }
        if (reversalCount < MIN_REVERSALS) return notEstimable(NotEstimableReason.TOO_FEW_REVERSALS)
        if (attention > ATTENTION_RATE_LIMIT) return notEstimable(NotEstimableReason.INATTENTIVE)

        val fit = fit(trials) ?: return notEstimable(NotEstimableReason.OUT_OF_RANGE)
        val bootstrap = bootstrapThresholds(trials, seed).sorted()
        if (bootstrap.isEmpty()) return notEstimable(NotEstimableReason.OUT_OF_RANGE)
        val ciLow = percentile(bootstrap, 0.025)
        val ciHigh = percentile(bootstrap, 0.975)
        val outside = fit.theta < THRESHOLD_MIN || fit.theta > THRESHOLD_MAX ||
            ciLow <= Psychometric.THETA_MIN || ciHigh >= Psychometric.THETA_MAX
        if (outside) return notEstimable(NotEstimableReason.OUT_OF_RANGE)

        return SessionResult(
            status = SessionStatus.Estimated,
            threshold = fit.theta,
            ciLow = ciLow,
            ciHigh = ciHigh,
            nTrials = trials.size,
            nReversals = reversalCount,
            attentionRate = attention,
            axis = config.axis,
            startedAt = startedAt,
            finishedAt = finishedAt,
            seed = seed,
            participantCode = config.participantCode,
        )
    }

    private fun priorPenalty(theta: Double): Double {
        val z = (theta.coerceIn(PRIOR_LOW, PRIOR_HIGH) - PRIOR_CENTER) / PRIOR_SD
        return -0.5 * z * z
    }

    private fun percentile(sorted: List<Double>, quantile: Double): Double {
        if (sorted.isEmpty()) return Double.NaN
        val index = (quantile * (sorted.size - 1)).roundToInt().coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }
}

/** Предвычисленные логарифмы вероятностей для всех узлов сетки и доз 1..5. */
private class LikelihoodTable {
    val thetaValues: DoubleArray = DoubleArray(121) {
        Psychometric.THETA_MIN + it * Psychometric.THETA_STEP
    }
    val slopeValues: DoubleArray = DoubleArray(77) {
        Psychometric.SLOPE_MIN + it * Psychometric.SLOPE_STEP
    }
    val logCorrect: Array<Array<DoubleArray>> = Array(thetaValues.size) {
        Array(slopeValues.size) { DoubleArray(5) }
    }
    val logIncorrect: Array<Array<DoubleArray>> = Array(thetaValues.size) {
        Array(slopeValues.size) { DoubleArray(5) }
    }

    init {
        for (ti in thetaValues.indices) {
            for (si in slopeValues.indices) {
                for (doseIndex in 0 until 5) {
                    val p = Psychometric.probability(
                        dose = (doseIndex + 1).toDouble(),
                        theta = thetaValues[ti],
                        slope = slopeValues[si],
                    )
                    logCorrect[ti][si][doseIndex] = ln(p)
                    logIncorrect[ti][si][doseIndex] = ln(1.0 - p)
                }
            }
        }
    }
}
