package ru.ingroupsts.porog.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.ingroupsts.porog.data.SessionJson
import ru.ingroupsts.porog.domain.ActiveSession
import ru.ingroupsts.porog.domain.Axis
import ru.ingroupsts.porog.domain.CompletedSession
import ru.ingroupsts.porog.domain.Confidence
import ru.ingroupsts.porog.domain.Dose
import ru.ingroupsts.porog.domain.EditedSide
import ru.ingroupsts.porog.domain.SessionRepository
import ru.ingroupsts.porog.domain.TextPair

private class FakeSessionRepository : SessionRepository {
    var activeJson: String? = null
    var historyJson: String? = null
    var consent: Boolean = false

    override fun loadActive(): ActiveSession? = SessionJson.decodeActive(activeJson)
    override fun saveActive(session: ActiveSession) {
        activeJson = SessionJson.encodeActive(session)
    }

    override fun clearActive() {
        activeJson = null
    }

    override fun loadHistory(): List<CompletedSession> = SessionJson.decodeHistory(historyJson)
    override fun appendHistory(session: CompletedSession) {
        historyJson = SessionJson.encodeHistory(loadHistory() + session)
    }

    override fun clearAll() {
        activeJson = null
        historyJson = null
        consent = false
    }

    override fun isConsentGiven(): Boolean = consent
    override fun setConsentGiven(given: Boolean) {
        consent = given
    }

    override fun exportJson(): String = SessionJson.export(loadHistory())
}

class PorogViewModelTest {
    private fun bank(perDose: Int = 6): List<TextPair> = buildList {
        for (axis in Axis.entries) {
            for (dose in 1..5) {
                for (episode in 1..perDose) {
                    add(
                        TextPair(
                            id = "${axis.name}-$dose-$episode",
                            axis = axis,
                            dose = Dose.of(dose),
                            episodeId = "e-$dose-$episode",
                            textA = "Текст A $axis $dose $episode",
                            textB = "Текст B $axis $dose $episode",
                            editedSide = EditedSide.A,
                        )
                    )
                }
            }
        }
    }

    private fun clock(): () -> Long {
        var now = 0L
        return {
            now += 800L
            now
        }
    }

    private fun startedViewModel(
        repo: FakeSessionRepository = FakeSessionRepository(),
    ): PorogViewModel {
        repo.consent = true
        return PorogViewModel(
            repository = repo,
            pairs = bank(),
            clock = clock(),
            seedProvider = { 1L },
        )
    }

    @Test
    fun consentIsRequiredBeforeSession() {
        val repo = FakeSessionRepository()
        val vm = PorogViewModel(repo, bank(), clock = clock(), seedProvider = { 1L })
        assertEquals(PorogScreen.Consent, vm.state.value.screen)
        vm.onStartSession()
        assertEquals(PorogScreen.Consent, vm.state.value.screen)
        assertNull(repo.activeJson)

        vm.onConsentChecked(true)
        vm.onConsentStart()
        assertEquals(PorogScreen.Setup, vm.state.value.screen)
        assertTrue(repo.consent)

        vm.onStartSession()
        assertEquals(PorogScreen.Trial, vm.state.value.screen)
        assertNotNull(vm.state.value.trial)
        assertEquals(1, vm.state.value.trial!!.trialNumber)
    }

    @Test
    fun invalidParticipantCodeIsRejected() {
        val repo = FakeSessionRepository()
        repo.consent = true
        val vm = PorogViewModel(repo, bank(), clock = clock(), seedProvider = { 1L })
        vm.onParticipantCodeChange("Иван Петров")
        vm.onStartSession()
        assertEquals(PorogScreen.Setup, vm.state.value.screen)
        assertTrue(vm.state.value.participantCodeError)
        assertNull(repo.activeJson)

        vm.onParticipantCodeChange("P-001")
        vm.onStartSession()
        assertEquals(PorogScreen.Trial, vm.state.value.screen)
    }

    @Test
    fun trialUiStateHasNoDoseOrCorrectness() {
        val vm = startedViewModel()
        vm.onStartSession()
        val names = TrialUiState::class.java.declaredFields.map { it.name.lowercase() }
        assertFalse(names.any { it.contains("dose") })
        assertFalse(names.any { it.contains("edited") })
        assertFalse(names.any { it.contains("correct") })
        assertTrue(vm.state.value.trial!!.textA.isNotBlank())
        assertTrue(vm.state.value.trial!!.textB.isNotBlank())
    }

    @Test
    fun sessionIsPersistedAfterEveryTrialAndRestored() {
        val repo = FakeSessionRepository()
        val vm = startedViewModel(repo)
        vm.onStartSession()
        repeat(3) {
            vm.onChooseSide(EditedSide.A)
            vm.onConfidenceSelected(Confidence.HIGH)
            vm.onNextTrial()
        }
        assertNotNull(repo.activeJson)
        vm.onPauseSession()
        assertEquals(PorogScreen.Setup, vm.state.value.screen)
        assertTrue(vm.state.value.hasActiveSession)

        val restored = PorogViewModel(
            repository = repo,
            pairs = bank(),
            clock = clock(),
            seedProvider = { 1L },
        )
        assertEquals(PorogScreen.Setup, restored.state.value.screen)
        assertTrue(restored.state.value.hasActiveSession)
        restored.onContinueSession()
        assertEquals(PorogScreen.Trial, restored.state.value.screen)
        assertEquals(4, restored.state.value.trial!!.trialNumber)
    }

    @Test
    fun completedSessionGoesToHistoryAndClearsActive() {
        val repo = FakeSessionRepository()
        val vm = startedViewModel(repo)
        vm.onStartSession()
        var guard = 0
        while (vm.state.value.screen == PorogScreen.Trial && guard < 40) {
            vm.onChooseSide(EditedSide.A)
            vm.onConfidenceSelected(Confidence.HIGH)
            vm.onNextTrial()
            guard++
        }
        assertEquals(PorogScreen.Result, vm.state.value.screen)
        assertNotNull(vm.state.value.result)
        assertNull(repo.activeJson)
        assertEquals(1, repo.loadHistory().size)
        assertTrue(repo.loadHistory().first().trials.size >= 16)
        assertTrue(repo.exportJson().contains("\"sessions\""))
    }

    @Test
    fun clearRemovesEverythingAndRevokesConsent() {
        val repo = FakeSessionRepository()
        val vm = startedViewModel(repo)
        vm.onStartSession()
        repeat(3) {
            vm.onChooseSide(EditedSide.A)
            vm.onConfidenceSelected(Confidence.MEDIUM)
            vm.onNextTrial()
        }
        vm.onOpenHistory()
        assertEquals(PorogScreen.History, vm.state.value.screen)

        vm.onClearHistory()
        assertEquals(PorogScreen.Consent, vm.state.value.screen)
        assertFalse(vm.state.value.consentChecked)
        assertTrue(vm.state.value.history.isEmpty())
        assertNull(repo.activeJson)
        assertNull(repo.historyJson)
        assertFalse(repo.consent)
    }

    @Test
    fun discardActiveSessionStopsOfferingContinue() {
        val repo = FakeSessionRepository()
        val vm = startedViewModel(repo)
        vm.onStartSession()
        vm.onChooseSide(EditedSide.A)
        vm.onConfidenceSelected(Confidence.HIGH)
        vm.onNextTrial()
        vm.onPauseSession()
        assertTrue(vm.state.value.hasActiveSession)
        vm.onDiscardActive()
        assertFalse(vm.state.value.hasActiveSession)
        assertNull(repo.activeJson)
    }

    @Test
    fun emptyBankIsReportedAndStartIsBlocked() {
        val repo = FakeSessionRepository()
        repo.consent = true
        val vm = PorogViewModel(repo, emptyList(), clock = clock(), seedProvider = { 1L })
        assertTrue(vm.state.value.bankError)
        vm.onStartSession()
        assertEquals(PorogScreen.Setup, vm.state.value.screen)
        assertTrue(vm.state.value.bankError)
        assertNull(repo.activeJson)
    }

    @Test
    fun confidenceIsRequiredBeforeNextTrial() {
        val repo = FakeSessionRepository()
        val vm = startedViewModel(repo)
        vm.onStartSession()
        vm.onChooseSide(EditedSide.A)
        vm.onNextTrial()
        assertEquals(PorogScreen.Trial, vm.state.value.screen)
        assertEquals(1, vm.state.value.trial!!.trialNumber)
        vm.onConfidenceSelected(Confidence.LOW)
        vm.onNextTrial()
        assertEquals(2, vm.state.value.trial!!.trialNumber)
    }
}
