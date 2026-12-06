package ro.grivei.app

import android.content.Context
import java.util.concurrent.Executors

object Checker {
    private val pool = Executors.newSingleThreadExecutor()
    private val seen = LinkedHashMap<Int, Long>()
    private val keywords = listOf(
        "codul", "parola", "pin", "cvv", "datele cardului", "iban", "cont sigur", "transfer", "urgent", "imediat",
        "accident", "spital", "cautiune", "garantat", "bitcoin", "anydesk", "teamviewer", "blocat", "colet", "taxa"
    )

    private fun fold(s: String) = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")

    private fun firstTime(text: String): Boolean {
        val key = fold(text).filter { it.isLetterOrDigit() }.take(200).hashCode()
        val now = System.currentTimeMillis()
        synchronized(seen) {
            val it = seen.entries.iterator()
            while (it.hasNext()) if (now - it.next().value > 30 * 60 * 1000L) it.remove()
            if (seen.containsKey(key)) return false
            seen[key] = now
        }
        return true
    }

    fun check(c: Context, source: String, sender: String, text: String, notify: Boolean = true, done: ((Entry?) -> Unit)? = null) {
        val app = c.applicationContext
        val clean = text.trim()
        if (clean.length < 12 || (notify && !firstTime(clean))) {
            done?.invoke(null)
            return
        }
        pool.execute {
            var result: Entry? = null
            try {
                result = run(app, source, sender, clean)
                if (result != null) {
                    Store.addHistory(app, result)
                    if (notify && result.verdict != "legitim") Alerts.message(app, result)
                }
            } finally {
                done?.invoke(result)
            }
        }
    }

    private fun run(c: Context, source: String, sender: String, text: String): Entry? {
        val links = Links.analyze(text)
        val num = if (NumberDb.looksLikeNumber(sender)) NumberDb.lookup(c, sender) else null
        var verdict: String
        var explain: String
        var step: String
        var signs = emptyList<String>()
        try {
            val r = Api.classify(text, sender)
            verdict = r.optString("verdict", "suspect")
            explain = r.optString("explicatie")
            step = r.optString("pas")
            val g = r.optJSONArray("semne")
            if (g != null) signs = (0 until g.length()).map { g.optString(it) }
        } catch (e: Exception) {
            val hits = keywords.count { fold(text).contains(it) }
            if (links.score < 2 && hits < 2 && num?.verdict != "frauda") return null
            verdict = "suspect"
            explain = "Nu am putut verifica pe internet, dar mesajul are semne de înșelătorie. " +
                (links.notes.firstOrNull { !it.contains("oficial") } ?: "Vă cere ceva urgent.")
            step = "Nu apăsați pe niciun link și sunați pe cineva drag înainte să faceți ceva."
        }
        if (num != null && num.verdict == "frauda") {
            verdict = "frauda"
            explain = num.reasons().first() + " " + explain
        }
        if (verdict == "legitim" && links.score >= 3) verdict = "suspect"
        return Entry(System.currentTimeMillis(), source, sender, text, verdict, explain, step, signs)
    }
}
