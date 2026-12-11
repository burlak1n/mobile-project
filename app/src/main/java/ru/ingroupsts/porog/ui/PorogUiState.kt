package ru.ingroupsts.porog.ui

import ru.ingroupsts.porog.domain.Axis
import ru.ingroupsts.porog.domain.CompletedSession

sealed interface PorogScreen {
    data object Consent : PorogScreen
    data object Setup : PorogScreen
    data object Trial : PorogScreen
    data object Result : PorogScreen
    data object History : PorogScreen
    data object Method : PorogScreen
}

data class PorogUiState(
    val screen: PorogScreen = PorogScreen.Consent,
    val consentChecked: Boolean = false,
    val axis: Axis = Axis.L,
    val participantCode: String = "",
    val participantCodeError: Boolean = false,
    val hasActiveSession: Boolean = false,
    val trial: TrialUiState? = null,
    val result: CompletedSession? = null,
    val history: List<CompletedSession> = emptyList(),
    val bankError: Boolean = false,
)
