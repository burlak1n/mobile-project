package ru.ingroupsts.porog.domain

import kotlin.math.abs

enum class Direction { NONE, UP, DOWN }

enum class StopCause { MAX_TRIALS, MAX_REVERSALS, BANK_EXHAUSTED, ABORTED }

data class StopDecision(val shouldStop: Boolean, val cause: StopCause? = null) {
    companion object {
        val Continue = StopDecision(false, null)
    }
}

/**
 * Состояние лестницы. trialIndex — число уже учтённых ответов.
 * reversals хранит дозу, на которой направление сменилось (дозу до изменения).
 */
data class StaircaseState(
    val dose: Dose = Dose.START,
    val consecutiveCorrect: Int = 0,
    val direction: Direction = Direction.NONE,
    val reversals: List<Dose> = emptyList(),
    val boundaryHits: Int = 0,
    val trialIndex: Int = 0,
)

object Staircase {
    /**
     * 2-down-1-up: после двух правильных подряд доза уменьшается на 1,
     * после ошибки увеличивается на 1. Границы 1..5 не нарушаются.
     */
    fun applyAnswer(state: StaircaseState, correct: Boolean): StaircaseState {
        val previousDose = state.dose
        if (correct) {
            val consecutive = state.consecutiveCorrect + 1
            if (consecutive < 2) {
                // Шаг ещё не сделан: направление и доза не меняются.
                return state.copy(
                    consecutiveCorrect = consecutive,
                    trialIndex = state.trialIndex + 1,
                )
            }
            return step(
                state = state,
                previousDose = previousDose,
                tentativeDose = previousDose.value - 1,
                attemptedDirection = Direction.DOWN,
                consecutiveCorrect = 0,
            )
        }
        return step(
            state = state,
            previousDose = previousDose,
            tentativeDose = previousDose.value + 1,
            attemptedDirection = Direction.UP,
            consecutiveCorrect = 0,
        )
    }

    private fun step(
        state: StaircaseState,
        previousDose: Dose,
        tentativeDose: Int,
        attemptedDirection: Direction,
        consecutiveCorrect: Int,
    ): StaircaseState {
        val bounded = tentativeDose.coerceIn(Dose.MIN, Dose.MAX)
        val hitBoundary = bounded != tentativeDose
        val reversed = state.direction != Direction.NONE && state.direction != attemptedDirection
        return state.copy(
            dose = Dose.of(bounded),
            consecutiveCorrect = consecutiveCorrect,
            direction = attemptedDirection,
            reversals = if (reversed) state.reversals + previousDose else state.reversals,
            boundaryHits = state.boundaryHits + if (hitBoundary) 1 else 0,
            trialIndex = state.trialIndex + 1,
        )
    }

    fun decideStop(
        state: StaircaseState,
        config: SessionConfig,
        bankExhausted: Boolean = false,
        aborted: Boolean = false,
    ): StopDecision = when {
        aborted -> StopDecision(true, StopCause.ABORTED)
        bankExhausted -> StopDecision(true, StopCause.BANK_EXHAUSTED)
        state.trialIndex >= config.maxTrials -> StopDecision(true, StopCause.MAX_TRIALS)
        state.reversals.size >= config.maxReversals && state.trialIndex >= config.minTrials ->
            StopDecision(true, StopCause.MAX_REVERSALS)
        else -> StopDecision.Continue
    }
}

sealed interface PairSelection {
    data class Found(val pair: TextPair) : PairSelection
    data object Exhausted : PairSelection
}

/**
 * Выбор пары: сначала неиспользованная пара нужной оси и текущей дозы,
 * затем ближайшая неиспользованная доза в пределах ±1 (при равенстве — меньшая).
 */
fun selectPair(
    pairs: List<TextPair>,
    axis: Axis,
    dose: Dose,
    usedPairIds: Set<String>,
): PairSelection {
    val unused = pairs.filter { it.axis == axis && it.id !in usedPairIds }
    val comparator = compareBy<TextPair>({ it.dose.value }, { it.id })

    unused.filter { it.dose == dose }.minWithOrNull(comparator)?.let {
        return PairSelection.Found(it)
    }

    val neighbours = listOf(dose.value - 1, dose.value + 1)
    for (neighbour in neighbours) {
        if (neighbour !in Dose.MIN..Dose.MAX) continue
        unused.filter { it.dose.value == neighbour }.minWithOrNull(comparator)?.let {
            return PairSelection.Found(it)
        }
    }
    return PairSelection.Exhausted
}

/**
 * Рабочее расширение правила выбора: если в окне ±1 пар не осталось, берётся
 * ближайшая неиспользованная пара любой дозы. Без этого сессия на 30 проб
 * упиралась бы в банк из 15 пар на ось (3 эпизода × 5 доз) и всегда
 * заканчивалась бы BANK_EXHAUSTED до minTrials. Отклонение описано в docs/method.md.
 */
fun selectPairWithFallback(
    pairs: List<TextPair>,
    axis: Axis,
    dose: Dose,
    usedPairIds: Set<String>,
): PairSelection {
    val primary = selectPair(pairs, axis, dose, usedPairIds)
    if (primary is PairSelection.Found) return primary
    val unused = pairs.filter { it.axis == axis && it.id !in usedPairIds }
    val nearest = unused.minWithOrNull(
        compareBy<TextPair>({ abs(it.dose.value - dose.value) }, { it.dose.value }, { it.id })
    ) ?: return PairSelection.Exhausted
    return PairSelection.Found(nearest)
}

/**
 * Детерминированная перестановка сторон для пробы: зависит только от сида и номера пробы,
 * поэтому восстановление сессии не меняет уже показанные стимулы.
 */
fun swapSidesFor(seed: Long, trialIndex: Int): Boolean =
    SeededRandom(seed * 31L + trialIndex).nextBoolean()

/** Правильный ответ: выбранная сторона совпадает со стороной, где показана правка. */
fun isCorrect(selectedSide: EditedSide, displayedEditedSide: EditedSide): Boolean =
    selectedSide == displayedEditedSide

/** Флаг невнимательности: ответ быстрее 300 мс. */
fun attentionFlagFor(responseTimeMs: Long): Boolean = responseTimeMs < FAST_RESPONSE_MS

fun attentionRate(trials: List<Trial>): Double =
    if (trials.isEmpty()) 0.0 else trials.count { it.attentionFlag }.toDouble() / trials.size

/** Показ пары: при перестановке меняются местами тексты и сторона правки. */
data class PresentedPair(
    val textA: String,
    val textB: String,
    val displayedEditedSide: EditedSide,
)

fun presentPair(pair: TextPair, swap: Boolean): PresentedPair = if (swap) {
    PresentedPair(
        textA = pair.textB,
        textB = pair.textA,
        displayedEditedSide = if (pair.editedSide == EditedSide.A) EditedSide.B else EditedSide.A,
    )
} else {
    PresentedPair(
        textA = pair.textA,
        textB = pair.textB,
        displayedEditedSide = pair.editedSide,
    )
}
