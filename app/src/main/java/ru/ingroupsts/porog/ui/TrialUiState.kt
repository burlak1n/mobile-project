package ru.ingroupsts.porog.ui

import ru.ingroupsts.porog.domain.Axis
import ru.ingroupsts.porog.domain.Confidence
import ru.ingroupsts.porog.domain.EditedSide

enum class TrialPhase { CHOOSING, CONFIDENCE }

/**
 * Состояние экрана пробы. Здесь намеренно нет дозы, стороны правки и правильности:
 * участник не должен видеть скрытые параметры измерения. Проверяется тестом
 * через Java reflection.
 */
data class TrialUiState(
    val axis: Axis,
    val trialNumber: Int,
    val maxTrials: Int,
    val textA: String,
    val textB: String,
    val phase: TrialPhase = TrialPhase.CHOOSING,
    val selectedSide: EditedSide? = null,
    val confidence: Confidence? = null,
)
