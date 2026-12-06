package ro.grivei.app

import android.content.Context
import org.json.JSONObject

data class NumInfo(
    val number: String,
    val reports: Int,
    val legit: Int,
    val cat: String?,
    val source: String?,
    val note: String?,
    val name: String?
) {
    val verdict: String
        get() = when {
            source != null && legit < 3 -> "frauda"
            reports >= 3 && reports > legit * 2 -> "frauda"
            reports >= 1 && reports > legit -> "suspect"
            legit >= 3 && legit > reports -> "legitim"
            malformed -> "suspect"
            else -> "necunoscut"
        }

    val malformed: Boolean
        get() = number.startsWith("+40") && number.length != 12

    val country: String
        get() = NumberDb.country(number)

    fun reasons(): List<String> {
        val r = mutableListOf<String>()
        if (source != null) r += "Apare pe o listă publică de numere folosite de escroci ($source)."
        if (note != null) r += "$note."
        if (reports > 0) r += "Raportat de $reports ori pentru înșelătorie."
        if (cat != null) Prompts.CATS[cat]?.let { r += "De obicei: $it." }
        if (legit > 0 && verdict == "legitim") r += "$legit oameni au spus că e în regulă."
        if (name != null) r += "$name."
        if (malformed) r += "Numărul pare românesc, dar are o formă greșită. Poate fi un număr falsificat."
        if (r.isEmpty()) r += "Nu avem informații despre acest număr."
        if (!number.startsWith("+40") && number.startsWith("+")) r += "Apel din $country."
        return r
    }
}

object NumberDb {
    private fun seed(reports: Int, legit: Int, cat: String?, source: String? = null, note: String? = null, name: String? = null) =
        arrayOf<Any?>(reports, legit, cat, source, note, name)

    private const val NW_APR = "Newsweek România, apr. 2024"
    private const val NW_SEP = "Newsweek România, sep. 2024"

    private val SEED: Map<String, Array<Any?>> = mapOf(
        "+40712345678" to seed(37, 1, "banca"),
        "+40213000999" to seed(12, 0, "politie"),
        "+2250701234567" to seed(58, 0, "wangiri"),
        "+40799000111" to seed(5, 2, "colet"),
        "+447700900123" to seed(21, 0, "investitii"),
        "+40744111222" to seed(0, 14, null, name = "Cabinet medical"),
        "+221776302506" to seed(0, 0, "wangiri", NW_APR, "Apel internațional nesolicitat"),
        "+436646329056" to seed(0, 0, null, NW_SEP, "Înșelătorie raportată"),
        "+390409899154" to seed(0, 0, "wangiri", "Newsweek România, 2024", "Capcana costurilor: vă pun să sunați înapoi la tarif mare"),
        "+4940756748009" to seed(0, 0, null, NW_SEP, "Se dau drept furnizor de energie"),
        "+493025555462" to seed(0, 0, "wangiri", NW_SEP, "Capcana costurilor"),
        "+493025555463" to seed(0, 0, "wangiri", NW_SEP, "Capcana costurilor"),
        "+493025555454" to seed(0, 0, "wangiri", NW_SEP, "Capcana costurilor"),
        "+491627361698" to seed(0, 0, "wangiri", NW_SEP, "Capcana costurilor"),
        "+49208306730" to seed(0, 0, null, NW_SEP, "Spam"),
        "+498001144661" to seed(0, 0, null, NW_SEP, "Spam")
    )

    private val COUNTRIES = listOf(
        "+40" to "România", "+49" to "Germania", "+43" to "Austria", "+39" to "Italia", "+44" to "Marea Britanie",
        "+33" to "Franța", "+34" to "Spania", "+36" to "Ungaria", "+373" to "Republica Moldova", "+380" to "Ucraina",
        "+359" to "Bulgaria", "+221" to "Senegal", "+225" to "Coasta de Fildeș", "+234" to "Nigeria", "+1" to "SUA sau Canada",
        "+7" to "Rusia", "+90" to "Turcia", "+31" to "Olanda", "+32" to "Belgia", "+41" to "Elveția", "+48" to "Polonia"
    )

    fun country(n: String) = COUNTRIES.sortedByDescending { it.first.length }.firstOrNull { n.startsWith(it.first) }?.second ?: "străinătate"

    fun normalize(raw: String): String {
        var d = raw.filter { it.isDigit() || it == '+' }
        if (d.startsWith("00")) d = "+" + d.substring(2)
        if (d.startsWith("0")) d = "+40" + d.substring(1)
        if (!d.startsWith("+") && d.length == 9 && d.startsWith("7")) d = "+40$d"
        if (!d.startsWith("+") && d.startsWith("40") && d.length == 11) d = "+$d"
        return d
    }

    fun looksLikeNumber(s: String) = s.count { it.isDigit() } >= 6 && s.all { it.isDigit() || it in "+ -()." }

    fun lookup(c: Context, raw: String): NumInfo {
        val n = normalize(raw)
        val s = SEED[n]
        val local = Store.prefs(c).getString("num_$n", null)?.let { JSONObject(it) }
        val reports = (s?.get(0) as Int? ?: 0) + (local?.optInt("r") ?: 0)
        val legit = (s?.get(1) as Int? ?: 0) + (local?.optInt("l") ?: 0)
        val cat = local?.optString("c")?.takeIf { it.isNotEmpty() } ?: s?.get(2) as String?
        return NumInfo(n, reports, legit, cat, s?.get(3) as String?, s?.get(4) as String?, s?.get(5) as String?)
    }

    fun report(c: Context, raw: String, fraud: Boolean, cat: String? = null) {
        val n = normalize(raw)
        if (n.isEmpty()) return
        val key = "num_$n"
        val o = Store.prefs(c).getString(key, null)?.let { JSONObject(it) } ?: JSONObject()
        if (fraud) o.put("r", o.optInt("r") + 1) else o.put("l", o.optInt("l") + 1)
        if (cat != null) o.put("c", cat)
        Store.prefs(c).edit().putString(key, o.toString()).apply()
        Thread { try { Api.report(n, fraud, cat) } catch (e: Exception) { } }.start()
    }

    fun lookupOnline(c: Context, raw: String): NumInfo {
        val local = lookup(c, raw)
        if (local.legit > 0 && local.reports == 0) return local
        return try {
            val j = Api.number(raw)
            val v = j.optString("verdict")
            val reports = maxOf(local.reports, j.optInt("reports"))
            val legit = maxOf(local.legit, j.optInt("legit"))
            val src = local.source ?: j.optString("source").takeIf { it.isNotEmpty() && it != "null" }
            val note = local.note ?: if (v == "frauda" || v == "suspect") j.optJSONArray("reasons")?.optString(0)?.removeSuffix(".") else null
            NumInfo(local.number, reports, legit, local.cat ?: j.optString("cat").takeIf { it.isNotEmpty() && it != "null" }, src, note, local.name)
        } catch (e: Exception) {
            local
        }
    }

    fun pretty(raw: String): String {
        val n = normalize(raw)
        if (n.startsWith("+40") && n.length == 12) return "0" + n.substring(3, 6) + " " + n.substring(6, 9) + " " + n.substring(9)
        return n
    }
}
