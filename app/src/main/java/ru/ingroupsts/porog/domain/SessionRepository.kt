package ru.ingroupsts.porog.domain

/** Незавершённая сессия: сохраняется после каждой пробы и восстанавливается после убийства процесса. */
data class ActiveSession(
    val config: SessionConfig,
    val startedAt: Long,
    val seed: Long,
    val state: StaircaseState,
    val trials: List<Trial>,
    val usedPairIds: Set<String>,
)

/** Завершённая сессия вместе с пробами: нужна для экспорта исследователя. */
data class CompletedSession(
    val result: SessionResult,
    val config: SessionConfig,
    val trials: List<Trial>,
)

interface SessionRepository {
    fun loadActive(): ActiveSession?
    fun saveActive(session: ActiveSession)
    fun clearActive()

    fun loadHistory(): List<CompletedSession>
    fun appendHistory(session: CompletedSession)

    fun clearAll()

    fun isConsentGiven(): Boolean
    fun setConsentGiven(given: Boolean)

    /** Экспорт всех сохранённых сессий одной JSON-строкой. */
    fun exportJson(): String
}
