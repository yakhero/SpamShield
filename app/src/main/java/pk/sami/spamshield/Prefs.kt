package pk.sami.spamshield

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class LogEntry(val number: String, val reason: String, val time: Long, val silenced: Boolean)

/** All settings and the blocked-call history, stored privately on the phone. Nothing leaves the device. */
class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("spamshield", Context.MODE_PRIVATE)

    var blockShortCodes: Boolean
        get() = sp.getBoolean("block_short", false)   // opt-in: a short caller ID is not proof of spam
        set(v) = sp.edit().putBoolean("block_short", v).apply()

    /** Numbers with this many digits or fewer count as short codes (e.g. 4444, 7001). */
    var shortMaxDigits: Int
        get() = sp.getInt("short_max", 4).coerceIn(3, SHORT_MAX_CAP)
        set(v) = sp.edit().putInt("short_max", v.coerceIn(3, SHORT_MAX_CAP)).apply()

    /** Block every caller who is not in contacts or the allow list. */
    var strictMode: Boolean
        get() = sp.getBoolean("strict", false)
        set(v) = sp.edit().putBoolean("strict", v).apply()

    /** Let the call ring silently (still in call log) instead of rejecting it. */
    var silenceOnly: Boolean
        get() = sp.getBoolean("silence_only", false)
        set(v) = sp.edit().putBoolean("silence_only", v).apply()

    fun list(key: String): List<String> = (sp.getStringSet(key, emptySet()) ?: emptySet()).sorted()

    fun add(key: String, value: String) {
        val s = HashSet(sp.getStringSet(key, emptySet()) ?: emptySet())
        s.add(value.trim())
        sp.edit().putStringSet(key, s).apply()
    }

    fun remove(key: String, value: String) {
        val s = HashSet(sp.getStringSet(key, emptySet()) ?: emptySet())
        s.remove(value)
        sp.edit().putStringSet(key, s).apply()
    }

    fun log(): List<LogEntry> {
        val arr = try { JSONArray(sp.getString("log", "[]")) } catch (e: Exception) { JSONArray() }
        val out = ArrayList<LogEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(LogEntry(o.optString("n"), o.optString("r"), o.optLong("t"), o.optBoolean("s")))
        }
        return out
    }

    // One lock for the whole app: every Prefs instance shares it, so two calls
    // arriving together cannot overwrite each other's history entry.
    fun addLog(e: LogEntry) = synchronized(LOCK) {
        val list = ArrayList(log())
        list.add(0, e)
        val arr = JSONArray()
        list.take(300).forEach {
            arr.put(JSONObject().put("n", it.number).put("r", it.reason).put("t", it.time).put("s", it.silenced))
        }
        sp.edit().putString("log", arr.toString()).apply()
    }

    fun clearLog() = synchronized(LOCK) { sp.edit().putString("log", "[]").apply() }

    companion object {
        private val LOCK = Any()
        const val BLOCK = "blocklist"
        const val ALLOW = "allowlist"
        /** Never above 6: 9-digit Islamabad landlines (051xxxxxxx -> 51xxxxxxx) must not look like short codes. */
        const val SHORT_MAX_CAP = 6
    }
}
