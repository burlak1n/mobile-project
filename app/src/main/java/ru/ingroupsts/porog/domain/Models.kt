package ru.ingroupsts.porog.domain

/** Ось конструкта: локус, стабильность, глобальность. */
enum class Axis { L, S, G }

/** Дискретная доза правки: 1 (слабая) .. 5 (сильная). */
data class Dose(val value: Int) {
    init {
        require(value in MIN..MAX) { "dose must be in $MIN..$MAX, was $value" }
    }

    companion object {
        const val MIN = 1
        const val MAX = 5
        val START = Dose(3)

        fun of(value: Int): Dose = Dose(value)
    }
}

/** Сторона пары: какая из двух версий текста является правкой. */
enum class EditedSide { A, B }

/** Субъективная уверенность после выбора. */
enum class Confidence { LOW, MEDIUM, HIGH }

/** Пара текстов одного эпизода. editedSide — скрытое поле, UI его не показывает. */
data class TextPair(
    val id: String,
    val axis: Axis,
    val dose: Dose,
    val episodeId: String,
    val textA: String,
    val textB: String,
    val editedSide: EditedSide,
)

/** Одна завершённая проба. actualDose — фактическая доза показанной пары. */
data class Trial(
    val pairId: String,
    val axis: Axis,
    val actualDose: Dose,
    val displayedEditedSide: EditedSide,
    val selectedSide: EditedSide,
    val correct: Boolean,
    val responseTimeMs: Long,
    val confidence: Confidence,
    val attentionFlag: Boolean,
)

/** Конфигурация сессии. Код участника необязателен и не должен содержать имя или почту. */
data class SessionConfig(
    val axis: Axis,
    val participantCode: String? = null,
    val maxTrials: Int = 30,
    val minTrials: Int = 16,
    val maxReversals: Int = 6,
) {
    init {
        require(maxTrials in 1..200) { "maxTrials out of range" }
        require(minTrials in 1..maxTrials) { "minTrials out of range" }
        require(maxReversals in 1..100) { "maxReversals out of range" }
        require(participantCode == null || ParticipantCode.isValid(participantCode)) {
            "participant code is invalid"
        }
    }
}

/** Проверка кода участника: короткий технический код, без пробелов, почты и имён. */
object ParticipantCode {
    const val MAX_LENGTH = 32
    private val ALLOWED = Regex("^[A-Za-z0-9_-]{1,$MAX_LENGTH}\$")

    fun isValid(code: String): Boolean = ALLOWED.matches(code)
}

/** Причина, по которой порог не оценён. */
enum class NotEstimableReason {
    TOO_FEW_TRIALS,
    TOO_FEW_REVERSALS,
    NO_VARIATION,
    INATTENTIVE,
    OUT_OF_RANGE,
    BANK_EXHAUSTED,
    ABORTED,
}

sealed interface SessionStatus {
    data object Estimated : SessionStatus
    data class NotEstimable(val reason: NotEstimableReason) : SessionStatus
}

/** Итог сессии. threshold/ciLow/ciHigh заполнены только при статусе Estimated. */
data class SessionResult(
    val status: SessionStatus,
    val threshold: Double?,
    val ciLow: Double?,
    val ciHigh: Double?,
    val nTrials: Int,
    val nReversals: Int,
    val attentionRate: Double,
    val axis: Axis,
    val startedAt: Long,
    val finishedAt: Long,
    val seed: Long,
    val participantCode: String? = null,
) {
    val isEstimated: Boolean get() = status is SessionStatus.Estimated
}

const val FAST_RESPONSE_MS = 300L
const val ATTENTION_RATE_LIMIT = 0.2
