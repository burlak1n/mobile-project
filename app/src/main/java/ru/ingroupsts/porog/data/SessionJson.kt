package ru.ingroupsts.porog.data

import org.json.JSONArray
import org.json.JSONObject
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

/** JSON-кодирование сессий. Схема версионируется; повреждённая строка не роняет приложение. */
object SessionJson {
    const val SCHEMA_VERSION = 1

    fun encodeActive(session: ActiveSession): String = JSONObject()
        .put("schemaVersion", SCHEMA_VERSION)
        .put("config", configJson(session.config))
        .put("startedAt", session.startedAt)
        .put("seed", session.seed)
        .put("state", stateJson(session.state))
        .put("trials", trialsJson(session.trials))
        .put("usedPairIds", JSONArray(session.usedPairIds.toList()))
        .toString()

    fun decodeActive(json: String?): ActiveSession? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JSONObject(json)
            ActiveSession(
                config = decodeConfig(root.getJSONObject("config")),
                startedAt = root.getLong("startedAt"),
                seed = root.getLong("seed"),
                state = decodeState(root.getJSONObject("state")),
                trials = decodeTrials(root.optJSONArray("trials")),
                usedPairIds = decodeStringSet(root.optJSONArray("usedPairIds")),
            )
        } catch (e: Exception) {
            null
        }
    }

    fun encodeHistory(sessions: List<CompletedSession>): String {
        val array = JSONArray()
        sessions.forEach { array.put(completedJson(it)) }
        return array.toString()
    }

    fun decodeHistory(json: String?): List<CompletedSession> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { index ->
                try {
                    decodeCompleted(array.getJSONObject(index))
                } catch (e: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Экспорт исследователя: версия схемы, конфиг, все пробы, результат и сид. */
    fun export(sessions: List<CompletedSession>): String {
        val array = JSONArray()
        sessions.forEach { array.put(completedJson(it)) }
        return JSONObject()
            .put("schemaVersion", SCHEMA_VERSION)
            .put("sessions", array)
            .toString()
    }

    private fun completedJson(session: CompletedSession): JSONObject = JSONObject()
        .put("config", configJson(session.config))
        .put("startedAt", session.result.startedAt)
        .put("finishedAt", session.result.finishedAt)
        .put("seed", session.result.seed)
        .put("result", resultJson(session.result))
        .put("trials", trialsJson(session.trials))

    private fun decodeCompleted(json: JSONObject): CompletedSession = CompletedSession(
        result = decodeResult(json.getJSONObject("result")),
        config = decodeConfig(json.getJSONObject("config")),
        trials = decodeTrials(json.optJSONArray("trials")),
    )

    private fun configJson(config: SessionConfig): JSONObject {
        val json = JSONObject()
            .put("axis", config.axis.name)
            .put("maxTrials", config.maxTrials)
            .put("minTrials", config.minTrials)
            .put("maxReversals", config.maxReversals)
        if (config.participantCode != null) json.put("participantCode", config.participantCode)
        return json
    }

    private fun decodeConfig(json: JSONObject): SessionConfig = SessionConfig(
        axis = Axis.valueOf(json.getString("axis")),
        participantCode = if (json.isNull("participantCode")) null else json.getString("participantCode"),
        maxTrials = json.optInt("maxTrials", 30),
        minTrials = json.optInt("minTrials", 16),
        maxReversals = json.optInt("maxReversals", 6),
    )

    private fun stateJson(state: StaircaseState): JSONObject {
        val reversals = JSONArray()
        state.reversals.forEach { reversals.put(it.value) }
        return JSONObject()
            .put("dose", state.dose.value)
            .put("consecutiveCorrect", state.consecutiveCorrect)
            .put("direction", state.direction.name)
            .put("reversals", reversals)
            .put("boundaryHits", state.boundaryHits)
            .put("trialIndex", state.trialIndex)
    }

    private fun decodeState(json: JSONObject): StaircaseState {
        val reversalsJson = json.optJSONArray("reversals")
        val reversals = if (reversalsJson == null) {
            emptyList()
        } else {
            (0 until reversalsJson.length()).map { Dose.of(reversalsJson.getInt(it)) }
        }
        return StaircaseState(
            dose = Dose.of(json.getInt("dose")),
            consecutiveCorrect = json.optInt("consecutiveCorrect", 0),
            direction = Direction.valueOf(json.optString("direction", Direction.NONE.name)),
            reversals = reversals,
            boundaryHits = json.optInt("boundaryHits", 0),
            trialIndex = json.optInt("trialIndex", 0),
        )
    }

    private fun trialsJson(trials: List<Trial>): JSONArray {
        val array = JSONArray()
        trials.forEach { trial ->
            array.put(
                JSONObject()
                    .put("pairId", trial.pairId)
                    .put("axis", trial.axis.name)
                    .put("actualDose", trial.actualDose.value)
                    .put("displayedEditedSide", trial.displayedEditedSide.name)
                    .put("selectedSide", trial.selectedSide.name)
                    .put("correct", trial.correct)
                    .put("responseTimeMs", trial.responseTimeMs)
                    .put("confidence", trial.confidence.name)
                    .put("attentionFlag", trial.attentionFlag)
            )
        }
        return array
    }

    private fun decodeTrials(array: JSONArray?): List<Trial> {
        if (array == null) return emptyList()
        return (0 until array.length()).map { index ->
            val json = array.getJSONObject(index)
            Trial(
                pairId = json.getString("pairId"),
                axis = Axis.valueOf(json.getString("axis")),
                actualDose = Dose.of(json.getInt("actualDose")),
                displayedEditedSide = EditedSide.valueOf(json.getString("displayedEditedSide")),
                selectedSide = EditedSide.valueOf(json.getString("selectedSide")),
                correct = json.getBoolean("correct"),
                responseTimeMs = json.getLong("responseTimeMs"),
                confidence = Confidence.valueOf(json.getString("confidence")),
                attentionFlag = json.getBoolean("attentionFlag"),
            )
        }
    }

    private fun decodeStringSet(array: JSONArray?): Set<String> {
        if (array == null) return emptySet()
        return (0 until array.length()).map { array.getString(it) }.toSet()
    }

    private fun resultJson(result: SessionResult): JSONObject {
        val json = JSONObject()
            .put("status", if (result.status is SessionStatus.Estimated) "ESTIMATED" else "NOT_ESTIMABLE")
            .put("nTrials", result.nTrials)
            .put("nReversals", result.nReversals)
            .put("attentionRate", result.attentionRate)
            .put("axis", result.axis.name)
            .put("startedAt", result.startedAt)
            .put("finishedAt", result.finishedAt)
            .put("seed", result.seed)
        (result.status as? SessionStatus.NotEstimable)?.let { json.put("reason", it.reason.name) }
        if (result.participantCode != null) json.put("participantCode", result.participantCode)
        json.put("threshold", result.threshold ?: JSONObject.NULL)
        json.put("ciLow", result.ciLow ?: JSONObject.NULL)
        json.put("ciHigh", result.ciHigh ?: JSONObject.NULL)
        return json
    }

    private fun decodeResult(json: JSONObject): SessionResult {
        val status = if (json.getString("status") == "ESTIMATED") {
            SessionStatus.Estimated
        } else {
            SessionStatus.NotEstimable(
                NotEstimableReason.valueOf(json.getString("reason"))
            )
        }
        return SessionResult(
            status = status,
            threshold = if (json.isNull("threshold")) null else json.getDouble("threshold"),
            ciLow = if (json.isNull("ciLow")) null else json.getDouble("ciLow"),
            ciHigh = if (json.isNull("ciHigh")) null else json.getDouble("ciHigh"),
            nTrials = json.getInt("nTrials"),
            nReversals = json.getInt("nReversals"),
            attentionRate = json.getDouble("attentionRate"),
            axis = Axis.valueOf(json.getString("axis")),
            startedAt = json.getLong("startedAt"),
            finishedAt = json.getLong("finishedAt"),
            seed = json.getLong("seed"),
            participantCode = if (json.isNull("participantCode")) null else json.getString("participantCode"),
        )
    }
}
