package ro.grivei.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class Entry(
    val time: Long,
    val source: String,
    val sender: String,
    val text: String,
    val verdict: String,
    val explain: String,
    val step: String,
    val signs: List<String> = emptyList()
)

object Store {
    fun prefs(c: Context): SharedPreferences = c.getSharedPreferences("grivei", Context.MODE_PRIVATE)

    fun flag(c: Context, key: String, def: Boolean) = prefs(c).getBoolean(key, def)
    fun setFlag(c: Context, key: String, v: Boolean) = prefs(c).edit().putBoolean(key, v).apply()

    private fun toJson(e: Entry) = JSONObject()
        .put("t", e.time).put("s", e.source).put("f", e.sender).put("x", e.text.take(1500))
        .put("v", e.verdict).put("e", e.explain).put("p", e.step).put("g", JSONArray(e.signs))

    private fun fromJson(o: JSONObject): Entry {
        val g = o.optJSONArray("g") ?: JSONArray()
        return Entry(
            o.optLong("t"), o.optString("s"), o.optString("f"), o.optString("x"),
            o.optString("v"), o.optString("e"), o.optString("p"),
            (0 until g.length()).map { g.optString(it) }
        )
    }

    @Synchronized
    fun addHistory(c: Context, e: Entry) {
        val old = JSONArray(prefs(c).getString("hist", "[]"))
        val out = JSONArray().put(toJson(e))
        for (i in 0 until minOf(old.length(), 59)) out.put(old.get(i))
        prefs(c).edit().putString("hist", out.toString()).apply()
    }

    fun history(c: Context): List<Entry> {
        val arr = JSONArray(prefs(c).getString("hist", "[]"))
        return (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }
    }

    fun entry(c: Context, time: Long) = history(c).firstOrNull { it.time == time }

    fun setCall(c: Context, number: String, verdict: String) = prefs(c).edit()
        .putString("call_num", number).putString("call_v", verdict)
        .putLong("call_t", System.currentTimeMillis()).putBoolean("call_ans", false).apply()

    fun callNumber(c: Context): String? {
        val p = prefs(c)
        val t = p.getLong("call_t", 0)
        if (System.currentTimeMillis() - t > 3 * 60 * 60 * 1000L) return null
        return p.getString("call_num", null)
    }

    fun callVerdict(c: Context) = prefs(c).getString("call_v", "necunoscut") ?: "necunoscut"
    fun setAnswered(c: Context) = prefs(c).edit().putBoolean("call_ans", true).apply()
    fun answered(c: Context) = prefs(c).getBoolean("call_ans", false)
    fun clearCall(c: Context) = prefs(c).edit().remove("call_num").remove("call_v").remove("call_t").remove("call_ans").apply()

    fun saveCallResult(c: Context, o: JSONObject) = prefs(c).edit().putString("last_call", o.toString()).apply()
    fun callResult(c: Context): JSONObject? = prefs(c).getString("last_call", null)?.let { JSONObject(it) }
}
