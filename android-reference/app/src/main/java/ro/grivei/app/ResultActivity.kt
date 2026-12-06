package ro.grivei.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.ScrollView
import org.json.JSONObject
import ro.grivei.app.UI.dp

class ResultActivity : Activity() {
    private lateinit var root: LinearLayout

    private val keywords = listOf(
        "codul", "cod", "pin", "parola", "cvv", "datele cardului", "cardul", "iban", "cont sigur", "contul sigur",
        "transfer", "bani", "urgent", "imediat", "politia", "politist", "procuror", "accident", "spital", "avocat",
        "cautiune", "garantie", "investitie", "castig", "garantat", "bitcoin", "anydesk", "teamviewer",
        "nu spuneti nimanui", "secret", "blocat", "blocata"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        show(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        show(intent)
    }

    private fun show(i: Intent) {
        root = UI.column(this)
        root.setPadding(dp(20), dp(28), dp(20), dp(40))
        val survey = i.getStringExtra("survey")
        when {
            survey != null -> showSurvey(survey, null)
            i.getBooleanExtra("call", false) -> showCall(Store.callResult(this))
            else -> showEntry(Store.entry(this, i.getLongExtra("t", 0)), i.getBooleanExtra("speak", false))
        }
        root.addView(UI.gap(this, 18))
        root.addView(UI.button(this, "Sună pe cineva drag", false) { startActivity(Intent(Intent.ACTION_DIAL)) }, UI.full())
        root.addView(UI.gap(this, 10))
        root.addView(UI.button(this, "Închide") { finish() }, UI.full())
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        UI.enter(root)
    }

    private fun verdictCard(verdict: String, explain: String, step: String) {
        val color = UI.colorOf(verdict)
        val card = UI.card(this, UI.tint(color, 20), UI.tint(color, 70))
        val top = UI.row(this)
        val b = UI.badge(this, verdict, 60)
        (b.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(16)
        top.addView(b)
        top.addView(UI.heading(this, UI.titleOf(verdict), 26f).apply { setTextColor(color) }, UI.weight())
        card.addView(top, UI.full())
        if (explain.isNotBlank()) {
            card.addView(UI.gap(this, 14))
            card.addView(UI.text(this, explain, 19f))
        }
        root.addView(card, UI.full())
        if (step.isNotBlank()) {
            root.addView(UI.label(this, "Ce să faceți acum"))
            val s = UI.card(this)
            s.addView(UI.text(this, step, 19f, UI.INK, true))
            root.addView(s, UI.full())
        }
        root.addView(UI.gap(this, 12))
        root.addView(UI.button(this, "Citește-mi cu voce", false) {
            Voice.say(this, "${UI.titleOf(verdict)}. $explain $step")
        }, UI.full())
    }

    private fun showEntry(e: Entry?, speak: Boolean) {
        if (e == null) {
            root.addView(UI.heading(this, "Nu am găsit verificarea."))
            return
        }
        root.addView(UI.text(this, e.source.uppercase(), 13f, UI.MUTED, true).apply { letterSpacing = 0.08f })
        root.addView(UI.gap(this, 8))
        verdictCard(e.verdict, e.explain, e.step)
        if (e.signs.isNotEmpty()) {
            root.addView(UI.label(this, "Semne găsite"))
            root.addView(UI.text(this, e.signs.mapNotNull { Prompts.SIGNS[it] }.joinToString("  ·  "), 17f, UI.INK, true))
        }
        if (e.source == "Apel" && e.text.isNotBlank()) {
            val call = Store.callResult(this)
            root.addView(UI.label(this, "Ce s-a spus"))
            val c = UI.card(this)
            c.addView(UI.text(this, highlight(e.text, phrases(call))))
            root.addView(c, UI.full())
        } else if (e.text.isNotBlank()) {
            root.addView(UI.label(this, "Mesajul"))
            val c = UI.card(this)
            val who = if (e.sender.isNotBlank()) "${e.sender}\n\n" else ""
            c.addView(UI.text(this, who + e.text, 16f, UI.MUTED))
            root.addView(c, UI.full())
        }
        if (NumberDb.looksLikeNumber(e.sender) && e.verdict != "legitim") showSurvey(e.sender, e.verdict)
        if (speak) {
            val say = when (e.verdict) {
                "frauda" -> ""
                "suspect" -> "Atenție, acest mesaj este suspect. ${e.step}"
                else -> "Acest mesaj pare în regulă."
            }
            if (say.isNotBlank()) Voice.say(this, say)
        }
    }

    private fun phrases(o: JSONObject?): List<Pair<String, String>> {
        val arr = o?.optJSONArray("fraze") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { it.optString("text") to it.optString("motiv") }
    }

    private fun showCall(o: JSONObject?) {
        if (o == null) {
            root.addView(UI.heading(this, "Nu am găsit apelul."))
            return
        }
        val num = o.optString("num")
        root.addView(UI.text(this, "APEL · ${NumberDb.pretty(num)}", 13f, UI.MUTED, true).apply { letterSpacing = 0.08f })
        root.addView(UI.gap(this, 8))
        val v = o.optString("verdict", "necunoscut")
        verdictCard(v, o.optString("explicatie"), o.optString("pas"))
        val cat = Prompts.CATS[o.optString("categorie")]
        if (cat != null && v != "legitim") {
            root.addView(UI.label(this, "Tipul înșelătoriei"))
            root.addView(UI.text(this, cat, 19f, UI.INK, true))
        }
        val ph = phrases(o)
        if (ph.isNotEmpty()) {
            root.addView(UI.label(this, "Frazele periculoase"))
            val c = UI.card(this)
            for ((t, m) in ph) {
                c.addView(UI.text(this, "„$t”", 18f, UI.RED, true))
                if (m.isNotBlank()) c.addView(UI.text(this, m, 15f, UI.MUTED))
                c.addView(UI.gap(this, 10))
            }
            root.addView(c, UI.full())
        }
        val tx = o.optString("transcriere")
        if (tx.isNotBlank()) {
            root.addView(UI.label(this, "Ce s-a spus"))
            val c = UI.card(this)
            c.addView(UI.text(this, highlight(tx, ph)))
            root.addView(c, UI.full())
            root.addView(UI.text(this, "Roșu: frazele găsite de Grivei.  Galben: cuvinte folosite des de escroci.", 14f, UI.MUTED).apply { setPadding(dp(4), dp(8), 0, 0) })
        }
        if (num.isNotBlank()) showSurvey(num, v)
    }

    private fun fold(s: String) = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "")

    private fun highlight(text: String, ph: List<Pair<String, String>>): SpannableString {
        val nfc = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFC)
        val sp = SpannableString(nfc)
        val f = fold(nfc)
        if (f.length != nfc.length) return sp
        val used = BooleanArray(f.length)
        fun mark(q: String, color: Int, bold: Boolean, whole: Boolean) {
            val k = fold(q.trim())
            if (k.length < 2) return
            var i = f.indexOf(k)
            while (i >= 0) {
                val end = i + k.length
                val okEdges = !whole || ((i == 0 || !f[i - 1].isLetterOrDigit()) && (end >= f.length || !f[end].isLetterOrDigit()))
                if (okEdges && (i until end).none { used[it] }) {
                    for (j in i until end) used[j] = true
                    sp.setSpan(BackgroundColorSpan(color), i, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (bold) sp.setSpan(StyleSpan(Typeface.BOLD), i, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                i = f.indexOf(k, end)
            }
        }
        for ((t, _) in ph) mark(t, 0x55F04438, true, false)
        for (k in keywords.sortedByDescending { it.length }) mark(k, 0x66FDB022, false, true)
        return sp
    }

    private fun showSurvey(number: String, verdict: String?) {
        root.addView(UI.label(this, "Ajutați-i și pe alții"))
        val c = UI.card(this)
        c.addView(UI.text(this, "A fost o înșelătorie apelul sau mesajul de la ${NumberDb.pretty(number)}?", 18f, UI.INK, true))
        if (verdict == null) {
            val info = NumberDb.lookup(this, number)
            c.addView(UI.gap(this, 6))
            c.addView(UI.text(this, info.reasons().first(), 15f, UI.MUTED))
        }
        c.addView(UI.gap(this, 12))
        val r = UI.row(this)
        val thanks = UI.text(this, "", 16f, UI.GREEN, true)
        r.addView(UI.button(this, "Da, a fost", true, UI.RED) {
            NumberDb.report(this, number, true)
            r.visibility = android.view.View.GONE
            thanks.text = "Mulțumim. Am notat numărul ca înșelătorie și vă vom avertiza data viitoare."
        }, UI.weight().apply { marginEnd = dp(10) })
        r.addView(UI.button(this, "Nu, era în regulă", false, UI.GREEN) {
            NumberDb.report(this, number, false)
            r.visibility = android.view.View.GONE
            thanks.text = "Mulțumim. Am notat că numărul este în regulă."
        }, UI.weight())
        c.addView(r, UI.full())
        c.addView(thanks)
        root.addView(c, UI.full())
        Alerts.cancel(this, Alerts.ID_SURVEY)
    }
}
