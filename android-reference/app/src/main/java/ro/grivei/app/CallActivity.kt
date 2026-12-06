package ro.grivei.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import ro.grivei.app.UI.dp

class CallActivity : Activity() {
    private var number = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        show(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        show(intent)
    }

    private fun show(i: Intent) {
        number = i.getStringExtra("num") ?: Store.callNumber(this) ?: ""
        val info = NumberDb.lookup(this, number)
        val root = UI.column(this)
        root.setPadding(dp(20), dp(36), dp(20), dp(40))
        val color = UI.colorOf(info.verdict)
        val card = UI.card(this, UI.tint(color, 20), UI.tint(color, 70))
        val top = UI.row(this)
        val b = UI.badge(this, info.verdict, 60)
        (b.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(16)
        top.addView(b)
        val title = when (info.verdict) {
            "frauda" -> "Nu răspundeți"
            "suspect" -> "Apel suspect"
            else -> "Număr necunoscut"
        }
        top.addView(UI.heading(this, "$title\n${NumberDb.pretty(info.number)}", 24f).apply { setTextColor(color) }, UI.weight())
        card.addView(top, UI.full())
        card.addView(UI.gap(this, 12))
        for (s in info.reasons()) card.addView(UI.text(this, "•  $s", 17f))
        root.addView(card, UI.full())

        root.addView(UI.label(this, "Dacă totuși vorbiți"))
        val help = UI.card(this)
        help.addView(UI.text(this, "Puneți telefonul pe difuzor și apăsați butonul de mai jos. Grivei ascultă și, după ce închideți, vă spune ce fraze au fost periculoase.", 17f))
        help.addView(UI.gap(this, 6))
        help.addView(UI.text(this, "Nu dați niciodată coduri, parole sau bani cuiva care vă sună.", 17f, UI.RED, true))
        help.addView(UI.gap(this, 14))
        if (RecorderService.running) {
            help.addView(UI.button(this, "Oprește înregistrarea", true, UI.RED) {
                startService(Intent(this, RecorderService::class.java).setAction(RecorderService.STOP))
                finish()
            }, UI.full())
        } else {
            help.addView(UI.button(this, "Înregistrează apelul") { record() }, UI.full())
        }
        if (!Setup.helperOn(this)) {
            help.addView(UI.gap(this, 10))
            help.addView(UI.text(this, "Pe multe telefoane înregistrarea merge doar dacă porniți „Ajutor la înregistrarea apelurilor” din Grivei.", 14f, UI.MUTED))
        }
        root.addView(help, UI.full())
        root.addView(UI.gap(this, 16))
        root.addView(UI.button(this, "Înapoi la apel", false) { finish() }, UI.full())

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        UI.enter(root)
    }

    private fun record() {
        if (!Setup.has(this, Manifest.permission.RECORD_AUDIO)) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 9)
            return
        }
        startForegroundService(Intent(this, RecorderService::class.java).setAction(RecorderService.START).putExtra("num", number))
        finish()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (Setup.has(this, Manifest.permission.RECORD_AUDIO)) record()
    }
}
