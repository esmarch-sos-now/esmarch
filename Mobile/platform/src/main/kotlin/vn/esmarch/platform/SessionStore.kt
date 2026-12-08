package vn.esmarch.platform

import android.content.Context
import org.json.JSONObject
import vn.esmarch.core.Session

class SessionStore(context: Context) {
    val preferences = context.getSharedPreferences("esmarch", Context.MODE_PRIVATE)
    fun latest(): Session? = decode(preferences.getString("session", null))
    fun session(): Session? = latest()
        ?.takeIf { it.active && it.isValid(System.currentTimeMillis()) }
    fun save(session: Session) { preferences.edit().putString("session", encode(session)).apply() }
    fun clear() {
        val previous = latest()
        if (previous != null) save(previous.copy(active = false, updatedAt = System.currentTimeMillis()))
        else preferences.edit().remove("session").apply()
    }

    companion object {
        fun encode(session: Session): String = JSONObject().put("scenarioId", session.scenarioId)
            .put("step", session.step).put("updatedAt", session.updatedAt).put("active", session.active).toString()
        fun decode(raw: String?): Session? = runCatching {
            if (raw == null || raw.length > 4096) return null
            val json = JSONObject(raw)
            Session(json.getString("scenarioId"), json.getInt("step"), json.getLong("updatedAt"), json.getBoolean("active"))
        }.getOrNull()
    }
}
