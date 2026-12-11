package ru.ingroupsts.porog.domain

/** Источник ответов для симуляции лестницы. */
interface Respondent {
    fun answer(dose: Dose): Boolean
}

/** Симулированный респондент с той же психометрической моделью, что и у оценщика. */
class SimulatedRespondent(
    val theta: Double,
    val slope: Double,
    val lapse: Double = Psychometric.LAPSE,
    private val random: SeededRandom,
) : Respondent {
    override fun answer(dose: Dose): Boolean {
        val p = Psychometric.probability(dose.value.toDouble(), theta, slope, lapse)
        return random.nextDouble() < p
    }
}

/** Респондент, отвечающий случайно с заданной вероятностью (p = 0.5 — чистый шанс). */
class ChanceRespondent(
    private val random: SeededRandom,
    private val probability: Double = 0.5,
) : Respondent {
    override fun answer(dose: Dose): Boolean = random.nextDouble() < probability
}

/** Ответы из заранее заданного сценария: удобно для детерминированных граничных тестов. */
class ScriptedRespondent(private val answers: List<Boolean>) : Respondent {
    private var index = 0

    override fun answer(dose: Dose): Boolean {
        check(index < answers.size) { "scripted answers exhausted" }
        return answers[index++]
    }
}

data class SimulationRun(val trials: List<Trial>, val state: StaircaseState)

/**
 * Прогон лестницы на симулированном респонденте. Пары не нужны: фиксируется только
 * фактическая доза, которую лестница запросила на этой пробе.
 */
fun simulateStaircase(
    respondent: Respondent,
    config: SessionConfig,
    stopAtMaxReversals: Boolean = false,
): SimulationRun {
    var state = StaircaseState()
    val trials = ArrayList<Trial>(config.maxTrials)
    while (trials.size < config.maxTrials) {
        val dose = state.dose
        val correct = respondent.answer(dose)
        trials.add(
            Trial(
                pairId = "sim-${trials.size}",
                axis = config.axis,
                actualDose = dose,
                displayedEditedSide = EditedSide.A,
                selectedSide = if (correct) EditedSide.A else EditedSide.B,
                correct = correct,
                responseTimeMs = 600L,
                confidence = Confidence.MEDIUM,
                attentionFlag = false,
            )
        )
        state = Staircase.applyAnswer(state, correct)
        if (stopAtMaxReversals && Staircase.decideStop(state, config).shouldStop) break
    }
    return SimulationRun(trials = trials, state = state)
}
