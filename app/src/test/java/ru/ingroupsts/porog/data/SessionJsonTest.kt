package ru.ingroupsts.porog.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.ingroupsts.porog.domain.ActiveSession
import ru.ingroupsts.porog.domain.Axis
import ru.ingroupsts.porog.domain.CompletedSession
import ru.ingroupsts.porog.domain.Confidence
import ru.ingroupsts.porog.domain.Direction
import ru.ingroupsts.porog.domain.Dose
import ru.ingroupsts.porog.domain.EditedSide
import ru.ingroupsts.porog.domain.NotEstimableReason
import ru.ingroupsts.porog.domain.SessionConfig
import ru.ingroupsts.porog.domain.SessionResult
import ru.ingroupsts.porog.domain.SessionStatus
import ru.ingroupsts.porog.domain.StaircaseState
import ru.ingroupsts.porog.domain.Trial

class SessionJsonTest {
    private val config = SessionConfig(axis = Axis.S, participantCode = "P-001")

    private val trials = listOf(
        Trial(
            pairId = "S-d3-e1",
            axis = Axis.S,
            actualDose = Dose.of(3),
            displayedEditedSide = EditedSide.A,
            selectedSide = EditedSide.B,
            correct = false,
            responseTimeMs = 850L,
            confidence = Confidence.HIGH,
            attentionFlag = false,
        ),
        Trial(
            pairId = "S-d2-e2",
            axis = Axis.S,
            actualDose = Dose.of(2),
            displayedEditedSide = EditedSide.B,
            selectedSide = EditedSide.B,
            correct = true,
            responseTimeMs = 1200L,
            confidence = Confidence.LOW,
            attentionFlag = false,
        ),
    )

    private val state = StaircaseState(
        dose = Dose.of(2),
        consecutiveCorrect = 1,
        direction = Direction.DOWN,
        reversals = listOf(Dose.of(4), Dose.of(2)),
        boundaryHits = 1,
        trialIndex = 2,
    )

    @Test
    fun activeSessionRoundTripKeepsEverything() {
        val active = ActiveSession(
            config = config,
            startedAt = 100L,
            seed = 42L,
            state = state,
            trials = trials,
            usedPairIds = setOf("S-d3-e1", "S-d2-e2"),
        )
        val decoded = SessionJson.decodeActive(SessionJson.encodeActive(active))
        assertEquals(active, decoded)
    }

    @Test
    fun corruptedActiveIsNotCrashing() {
        assertNull(SessionJson.decodeActive(null))
        assertNull(SessionJson.decodeActive("   "))
        assertNull(SessionJson.decodeActive("{не json"))
        assertNull(SessionJson.decodeActive("""{"config":{"axis":"L"}}"""))
    }

    @Test
    fun historyRoundTripKeepsResultsAndTrials() {
        val completed = CompletedSession(
            result = SessionResult(
                status = SessionStatus.NotEstimable(NotEstimableReason.INATTENTIVE),
                threshold = null,
                ciLow = null,
                ciHigh = null,
                nTrials = 2,
                nReversals = 2,
                attentionRate = 0.5,
                axis = Axis.S,
                startedAt = 100L,
                finishedAt = 200L,
                seed = 42L,
                participantCode = "P-001",
            ),
            config = config,
            trials = trials,
        )
        val decoded = SessionJson.decodeHistory(SessionJson.encodeHistory(listOf(completed)))
        assertEquals(1, decoded.size)
        assertEquals(completed, decoded.first())
    }

    @Test
    fun estimatedResultRoundTripKeepsNumbers() {
        val completed = CompletedSession(
            result = SessionResult(
                status = SessionStatus.Estimated,
                threshold = 2.45,
                ciLow = 1.9,
                ciHigh = 3.1,
                nTrials = 30,
                nReversals = 7,
                attentionRate = 0.0,
                axis = Axis.L,
                startedAt = 10L,
                finishedAt = 20L,
                seed = 5L,
            ),
            config = SessionConfig(axis = Axis.L),
            trials = trials,
        )
        val decoded = SessionJson.decodeHistory(SessionJson.encodeHistory(listOf(completed))).first()
        assertTrue(decoded.result.status is SessionStatus.Estimated)
        assertEquals(2.45, decoded.result.threshold!!, 1e-9)
        assertEquals(7, decoded.result.nReversals)
    }

    @Test
    fun exportContainsSchemaTrialsSeedAndHiddenFields() {
        val completed = CompletedSession(
            result = SessionResult(
                status = SessionStatus.Estimated,
                threshold = 2.45,
                ciLow = 1.9,
                ciHigh = 3.1,
                nTrials = 2,
                nReversals = 4,
                attentionRate = 0.0,
                axis = Axis.S,
                startedAt = 10L,
                finishedAt = 20L,
                seed = 77L,
            ),
            config = config,
            trials = trials,
        )
        val root = JSONObject(SessionJson.export(listOf(completed)))
        assertEquals(SessionJson.SCHEMA_VERSION, root.getInt("schemaVersion"))
        val session = root.getJSONArray("sessions").getJSONObject(0)
        assertEquals(77L, session.getLong("seed"))
        assertEquals("S", session.getJSONObject("config").getString("axis"))
        val exportedTrials = session.getJSONArray("trials")
        assertEquals(2, exportedTrials.length())
        val first = exportedTrials.getJSONObject(0)
        assertEquals(3, first.getInt("actualDose"))
        assertEquals("A", first.getString("displayedEditedSide"))
        assertEquals(false, first.getBoolean("correct"))
    }

    @Test
    fun corruptedHistoryIsEmpty() {
        assertEquals(emptyList<CompletedSession>(), SessionJson.decodeHistory(null))
        assertEquals(emptyList<CompletedSession>(), SessionJson.decodeHistory("[]"))
        assertEquals(emptyList<CompletedSession>(), SessionJson.decodeHistory("{не json"))
    }

    @Test
    fun brokenItemIsSkippedButValidItemSurvives() {
        val valid = CompletedSession(
            result = SessionResult(
                status = SessionStatus.NotEstimable(NotEstimableReason.ABORTED),
                threshold = null,
                ciLow = null,
                ciHigh = null,
                nTrials = trials.size,
                nReversals = 0,
                attentionRate = 0.0,
                axis = Axis.S,
                startedAt = 1L,
                finishedAt = 2L,
                seed = 1L,
            ),
            config = config,
            trials = trials,
        )
        val validObject = JSONArray(SessionJson.encodeHistory(listOf(valid))).getJSONObject(0)
        val array = JSONArray()
            .put(JSONObject().put("broken", true))
            .put(validObject)
        // Внешний массив содержит повреждённый объект; валидный элемент остаётся.
        assertEquals(1, SessionJson.decodeHistory(array.toString()).size)
    }
}
