package ru.ingroupsts.porog.data

import android.content.Context
import ru.ingroupsts.porog.domain.ActiveSession
import ru.ingroupsts.porog.domain.CompletedSession
import ru.ingroupsts.porog.domain.SessionRepository

class SharedPrefsSessionRepository(context: Context) : SessionRepository {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadActive(): ActiveSession? = SessionJson.decodeActive(prefs.getString(KEY_ACTIVE, null))

    override fun saveActive(session: ActiveSession) {
        prefs.edit().putString(KEY_ACTIVE, SessionJson.encodeActive(session)).apply()
    }

    override fun clearActive() {
        prefs.edit().remove(KEY_ACTIVE).apply()
    }

    override fun loadHistory(): List<CompletedSession> =
        SessionJson.decodeHistory(prefs.getString(KEY_HISTORY, null))

    override fun appendHistory(session: CompletedSession) {
        val updated = loadHistory() + session
        prefs.edit().putString(KEY_HISTORY, SessionJson.encodeHistory(updated)).apply()
    }

    override fun clearAll() {
        prefs.edit().clear().apply()
    }

    override fun isConsentGiven(): Boolean = prefs.getBoolean(KEY_CONSENT, false)

    override fun setConsentGiven(given: Boolean) {
        prefs.edit().putBoolean(KEY_CONSENT, given).apply()
    }

    override fun exportJson(): String = SessionJson.export(loadHistory())

    private companion object {
        const val PREFS_NAME = "porog"
        const val KEY_ACTIVE = "active_session"
        const val KEY_HISTORY = "history"
        const val KEY_CONSENT = "consent"
    }
}
