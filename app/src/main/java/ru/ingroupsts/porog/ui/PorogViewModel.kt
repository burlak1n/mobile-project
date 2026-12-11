package ru.ingroupsts.porog.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.ingroupsts.porog.domain.ActiveSession
import ru.ingroupsts.porog.domain.Axis
import ru.ingroupsts.porog.domain.CompletedSession
import ru.ingroupsts.porog.domain.Confidence
import ru.ingroupsts.porog.domain.EditedSide
import ru.ingroupsts.porog.domain.PairSelection
import ru.ingroupsts.porog.domain.ParticipantCode
import ru.ingroupsts.porog.domain.PresentedPair
import ru.ingroupsts.porog.domain.SessionConfig
import ru.ingroupsts.porog.domain.SessionRepository
import ru.ingroupsts.porog.domain.Staircase
import ru.ingroupsts.porog.domain.StaircaseState
import ru.ingroupsts.porog.domain.StopCause
import ru.ingroupsts.porog.domain.TextPair
import ru.ingroupsts.porog.domain.ThresholdEstimator
import ru.ingroupsts.porog.domain.Trial
import ru.ingroupsts.porog.domain.attentionFlagFor
import ru.ingroupsts.porog.domain.isCorrect
import ru.ingroupsts.porog.domain.presentPair
import ru.ingroupsts.porog.domain.selectPairWithFallback
import ru.ingroupsts.porog.domain.swapSidesFor

class PorogViewModel(
    private val repository: SessionRepository,
    private val pairs: List<TextPair>,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val seedProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private val _state = MutableStateFlow(
        PorogUiState(
            screen = if (repository.isConsentGiven()) PorogScreen.Setup else PorogScreen.Consent,
            consentChecked = repository.isConsentGiven(),
            hasActiveSession = repository.loadActive() != null,
            bankError = pairs.isEmpty(),
        )
    )
    val state: StateFlow<PorogUiState> = _state.asStateFlow()

    private var active: ActiveSession? = repository.loadActive()
    private var currentPair: TextPair? = null
    private var currentPresented: PresentedPair? = null
    private var trialShownAt: Long = 0L
    private var pendingSelectedSide: EditedSide? = null
    private var pendingResponseTimeMs: Long = 0L
    private var methodReturn: PorogScreen = PorogScreen.Consent

    fun onConsentChecked(checked: Boolean) {
        _state.value = _state.value.copy(consentChecked = checked)
    }

    fun onConsentStart() {
        if (!_state.value.consentChecked) return
        repository.setConsentGiven(true)
        _state.value = _state.value.copy(
            screen = PorogScreen.Setup,
            hasActiveSession = active != null,
            bankError = pairs.isEmpty(),
        )
    }

    fun onRevokeConsent() {
        repository.clearAll()
        active = null
        resetPresentation()
        _state.value = PorogUiState(
            screen = PorogScreen.Consent,
            consentChecked = false,
            bankError = pairs.isEmpty(),
        )
    }

    fun onOpenMethod(from: PorogScreen) {
        methodReturn = from
        _state.value = _state.value.copy(screen = PorogScreen.Method)
    }

    fun onBackFromMethod() {
        _state.value = _state.value.copy(screen = methodReturn)
    }

    fun onAxisSelected(axis: Axis) {
        _state.value = _state.value.copy(axis = axis)
    }

    fun onParticipantCodeChange(code: String) {
        _state.value = _state.value.copy(
            participantCode = code,
            participantCodeError = false,
        )
    }

    fun onStartSession() {
        if (!repository.isConsentGiven()) return
        if (pairs.isEmpty()) {
            _state.value = _state.value.copy(bankError = true)
            return
        }
        val code = _state.value.participantCode.trim().ifEmpty { null }
        if (code != null && !ParticipantCode.isValid(code)) {
            _state.value = _state.value.copy(participantCodeError = true)
            return
        }
        val config = SessionConfig(axis = _state.value.axis, participantCode = code)
        val session = ActiveSession(
            config = config,
            startedAt = clock(),
            seed = seedProvider(),
            state = StaircaseState(),
            trials = emptyList(),
            usedPairIds = emptySet(),
        )
        active = session
        repository.saveActive(session)
        resetPresentation()
        _state.value = _state.value.copy(
            screen = PorogScreen.Trial,
            result = null,
            participantCodeError = false,
            hasActiveSession = true,
        )
        presentNext()
    }

    fun onContinueSession() {
        val restored = repository.loadActive()
        if (restored == null) {
            active = null
            _state.value = _state.value.copy(hasActiveSession = false)
            return
        }
        active = restored
        _state.value = _state.value.copy(
            screen = PorogScreen.Trial,
            result = null,
            hasActiveSession = true,
        )
        presentNext()
    }

    fun onDiscardActive() {
        repository.clearActive()
        active = null
        resetPresentation()
        _state.value = _state.value.copy(
            screen = PorogScreen.Setup,
            hasActiveSession = false,
            trial = null,
        )
    }

    fun onPauseSession() {
        active?.let { repository.saveActive(it) }
        resetPresentation()
        _state.value = _state.value.copy(
            screen = PorogScreen.Setup,
            trial = null,
            hasActiveSession = active != null,
        )
    }

    fun onChooseSide(side: EditedSide) {
        val trial = _state.value.trial ?: return
        if (trial.phase != TrialPhase.CHOOSING) return
        if (currentPresented == null) return
        pendingSelectedSide = side
        pendingResponseTimeMs = (clock() - trialShownAt).coerceAtLeast(0L)
        _state.value = _state.value.copy(
            trial = trial.copy(phase = TrialPhase.CONFIDENCE, selectedSide = side),
        )
    }

    fun onConfidenceSelected(confidence: Confidence) {
        val trial = _state.value.trial ?: return
        if (trial.phase != TrialPhase.CONFIDENCE) return
        _state.value = _state.value.copy(trial = trial.copy(confidence = confidence))
    }

    fun onNextTrial() {
        val session = active ?: return
        val trialUi = _state.value.trial ?: return
        val selected = pendingSelectedSide ?: return
        val confidence = trialUi.confidence ?: return
        val pair = currentPair ?: return
        val presented = currentPresented ?: return

        val correct = isCorrect(selected, presented.displayedEditedSide)
        val record = Trial(
            pairId = pair.id,
            axis = session.config.axis,
            actualDose = pair.dose,
            displayedEditedSide = presented.displayedEditedSide,
            selectedSide = selected,
            correct = correct,
            responseTimeMs = pendingResponseTimeMs,
            confidence = confidence,
            attentionFlag = attentionFlagFor(pendingResponseTimeMs),
        )
        val updated = session.copy(
            trials = session.trials + record,
            state = Staircase.applyAnswer(session.state, correct),
            usedPairIds = session.usedPairIds + pair.id,
        )
        active = updated
        repository.saveActive(updated)
        resetPresentation()

        val stop = Staircase.decideStop(updated.state, updated.config)
        if (stop.shouldStop) {
            finish(stop.cause ?: StopCause.MAX_TRIALS)
        } else {
            presentNext()
        }
    }

    fun onNewSession() {
        resetPresentation()
        _state.value = _state.value.copy(
            screen = PorogScreen.Setup,
            result = null,
            trial = null,
            hasActiveSession = active != null,
        )
    }

    fun onOpenHistory() {
        _state.value = _state.value.copy(
            screen = PorogScreen.History,
            history = repository.loadHistory(),
        )
    }

    fun onBackToSetup() {
        _state.value = _state.value.copy(
            screen = PorogScreen.Setup,
            hasActiveSession = active != null,
        )
    }

    fun onClearHistory() {
        repository.clearAll()
        active = null
        resetPresentation()
        _state.value = PorogUiState(
            screen = PorogScreen.Consent,
            consentChecked = false,
            bankError = pairs.isEmpty(),
        )
    }

    fun exportJson(): String = repository.exportJson()

    private fun presentNext() {
        val session = active ?: return
        if (session.trials.size >= session.config.maxTrials) {
            finish(StopCause.MAX_TRIALS)
            return
        }
        val selection = selectPairWithFallback(
            pairs = pairs,
            axis = session.config.axis,
            dose = session.state.dose,
            usedPairIds = session.usedPairIds,
        )
        if (selection !is PairSelection.Found) {
            finish(StopCause.BANK_EXHAUSTED)
            return
        }
        val swap = swapSidesFor(session.seed, session.trials.size)
        val presented = presentPair(selection.pair, swap)
        currentPair = selection.pair
        currentPresented = presented
        pendingSelectedSide = null
        pendingResponseTimeMs = 0L
        trialShownAt = clock()
        _state.value = _state.value.copy(
            screen = PorogScreen.Trial,
            trial = TrialUiState(
                axis = session.config.axis,
                trialNumber = session.trials.size + 1,
                maxTrials = session.config.maxTrials,
                textA = presented.textA,
                textB = presented.textB,
            ),
        )
    }

    private fun finish(cause: StopCause) {
        val session = active ?: return
        val finishedAt = clock()
        val result = ThresholdEstimator.evaluateSession(
            config = session.config,
            trials = session.trials,
            reversalCount = session.state.reversals.size,
            seed = session.seed,
            startedAt = session.startedAt,
            finishedAt = finishedAt,
            aborted = cause == StopCause.ABORTED,
            bankExhausted = cause == StopCause.BANK_EXHAUSTED,
        )
        val completed = CompletedSession(result = result, config = session.config, trials = session.trials)
        repository.appendHistory(completed)
        repository.clearActive()
        active = null
        resetPresentation()
        _state.value = _state.value.copy(
            screen = PorogScreen.Result,
            result = completed,
            trial = null,
            history = repository.loadHistory(),
            hasActiveSession = false,
        )
    }

    private fun resetPresentation() {
        currentPair = null
        currentPresented = null
        pendingSelectedSide = null
        pendingResponseTimeMs = 0L
    }
}
