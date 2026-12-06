package ro.grivei.app

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateUtils
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import ro.grivei.app.UI.dp

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var logo: ImageView
    private lateinit var status: TextView
    private lateinit var steps: LinearLayout
    private lateinit var history: LinearLayout
    private lateinit var msgIn: android.widget.EditText
    private lateinit var numIn: android.widget.EditText
    private lateinit var numOut: LinearLayout
    private lateinit var checkBtn: android.widget.Button

    private val demo = "BT24: Contul dumneavoastra a fost blocat temporar din motive de securitate. " +
        "Pentru deblocare accesati urgent https://bt24-verificare.top/ro si introduceti datele cardului."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Alerts.channels(this)
        build()
        handleShare(intent)
        UI.enter(root)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun build() {
        root = UI.column(this, 20)
        root.setPadding(dp(20), dp(28), dp(20), dp(40))

        val head = UI.row(this)
        logo = ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(dp(60), dp(60)).apply { marginEnd = dp(14) }
            setOnClickListener { UI.hop(this); Voice.alert(this@MainActivity, "", true) }
        }
        val headText = UI.column(this)
        headText.addView(UI.heading(this, "Grivei", 32f))
        status = UI.text(this, "", 16f, UI.MUTED)
        headText.addView(status)
        head.addView(logo)
        head.addView(headText, UI.weight())
        root.addView(head)

        root.addView(UI.label(this, "Pornire"))
        steps = UI.column(this)
        root.addView(steps, UI.full())

        root.addView(UI.label(this, "Verificați un mesaj"))
        val msgCard = UI.card(this)
        msgIn = UI.input(this, "Lipiți aici mesajul sau emailul primit")
        msgCard.addView(msgIn, UI.full())
        msgCard.addView(UI.gap(this, 12))
        checkBtn = UI.button(this, "Verifică mesajul") { checkMessage(msgIn.text.toString()) }
        msgCard.addView(checkBtn, UI.full())
        msgCard.addView(UI.gap(this, 10))
        val two = UI.row(this)
        two.addView(UI.button(this, "Lipește", false) { paste() }, UI.weight().apply { marginEnd = dp(10) })
        two.addView(UI.button(this, "Exemplu", false) { msgIn.setText(demo) }, UI.weight())
        msgCard.addView(two, UI.full())
        root.addView(msgCard, UI.full())

        root.addView(UI.label(this, "Verificați un număr"))
        val numCard = UI.card(this)
        numIn = UI.input(this, "Ex: 0712 345 678", phone = true)
        numCard.addView(numIn, UI.full())
        numCard.addView(UI.gap(this, 12))
        numCard.addView(UI.button(this, "Caută numărul") { lookupNumber() }, UI.full())
        numOut = UI.column(this)
        numCard.addView(numOut, UI.full())
        root.addView(numCard, UI.full())

        root.addView(UI.label(this, "Ce face Grivei"))
        val set = UI.card(this)
        set.addView(toggle("Latră de 2 ori la înșelătorii", "bark", true))
        set.addView(toggle("Citește avertizările cu voce", "voice", true))
        set.addView(toggle("Verifică SMS și WhatsApp", "watch_msg", true))
        set.addView(toggle("Verifică emailurile", "watch_mail", true))
        set.addView(toggle("Respinge singur numerele raportate", "block", false))
        root.addView(set, UI.full())

        root.addView(UI.label(this, "Ultimele verificări"))
        history = UI.column(this)
        root.addView(history, UI.full())

        root.addView(UI.gap(this, 20))
        root.addView(UI.button(this, "Deschide Grivei pe internet", false) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://grivei-vercel.vercel.app")))
        }, UI.full())

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun toggle(title: String, key: String, def: Boolean) = Switch(this).apply {
        text = title
        textSize = 17f
        setTextColor(UI.INK)
        isChecked = Store.flag(this@MainActivity, key, def)
        minHeight = dp(52)
        setOnCheckedChangeListener { _, v -> Store.setFlag(this@MainActivity, key, v) }
    }

    private data class Step(val title: String, val desc: String, val done: Boolean, val optional: Boolean, val action: () -> Unit)

    private fun stepList(): List<Step> {
        val list = mutableListOf<Step>()
        if (Build.VERSION.SDK_INT >= 33) list += Step(
            "Avertizări pe ecran", "Ca să vă putem anunța când ceva e periculos.",
            Setup.has(this, Manifest.permission.POST_NOTIFICATIONS), false
        ) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1) }
        list += Step(
            "Mesaje, WhatsApp și emailuri", "Grivei citește notificările noi și le verifică singur.",
            Setup.listenerOn(this), false
        ) { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        list += Step(
            "SMS-uri", "Verifică fiecare SMS imediat ce sosește.",
            Setup.has(this, Manifest.permission.RECEIVE_SMS), false
        ) { requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS), 2) }
        if (Build.VERSION.SDK_INT >= 29) list += Step(
            "Verificarea apelurilor", "Vă spune înainte să răspundeți dacă numărul a fost raportat.",
            Setup.screeningOn(this), false
        ) {
            val rm = getSystemService(RoleManager::class.java)
            @Suppress("DEPRECATION")
            startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), 5)
        }
        list += Step(
            "Telefon și microfon", "Pentru întrebarea de la final și pentru înregistrarea apelurilor suspecte.",
            Setup.has(this, Manifest.permission.READ_PHONE_STATE) && Setup.has(this, Manifest.permission.RECORD_AUDIO), false
        ) {
            requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG, Manifest.permission.RECORD_AUDIO), 3)
        }
        list += Step(
            "Ajutor la înregistrarea apelurilor", "Opțional. Fără el, multe telefoane nu lasă nicio aplicație să audă apelul.",
            Setup.helperOn(this), true
        ) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        return list
    }

    private fun refresh() {
        val list = stepList()
        val left = list.count { !it.done && !it.optional }
        status.text = if (left == 0) "Grivei vă păzește" else "Mai aveți $left ${if (left == 1) "pas" else "pași"}"
        status.setTextColor(if (left == 0) UI.GREEN else UI.AMBER)
        steps.removeAllViews()
        for (s in list) steps.addView(stepRow(s), UI.full().apply { bottomMargin = dp(10) })
        if (!Setup.listenerOn(this) || !Setup.helperOn(this)) {
            val hint = UI.card(this, UI.tint(UI.AMBER, 18), null)
            hint.addView(UI.text(this, "Dacă un comutator este gri și nu se poate porni: deschideți Informații aplicație, apăsați pe cele trei puncte din colț și alegeți „Permiteți setările restricționate”.", 15f, UI.INK))
            hint.addView(UI.gap(this, 10))
            hint.addView(UI.button(this, "Informații aplicație", false, UI.AMBER) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            }, UI.full())
            steps.addView(hint, UI.full())
        }
        history.removeAllViews()
        val h = Store.history(this).take(15)
        if (h.isEmpty()) history.addView(UI.text(this, "Încă nu am verificat nimic.", 16f, UI.MUTED).apply { setPadding(dp(4), 0, 0, 0) })
        for (e in h) history.addView(historyRow(e), UI.full().apply { bottomMargin = dp(8) })
    }

    private fun stepRow(s: Step) = UI.card(this).apply {
        val top = UI.row(this@MainActivity)
        val txt = UI.column(this@MainActivity)
        txt.addView(UI.text(this@MainActivity, s.title, 18f, UI.INK, true))
        txt.addView(UI.text(this@MainActivity, s.desc, 15f, UI.MUTED))
        top.addView(txt, UI.weight())
        if (s.done) {
            top.addView(UI.badge(this@MainActivity, "legitim", 34))
        }
        addView(top, UI.full())
        if (!s.done) {
            addView(UI.gap(this@MainActivity, 12))
            addView(UI.button(this@MainActivity, if (s.optional) "Pornește (opțional)" else "Pornește", !s.optional) { s.action() }, UI.full())
        }
    }

    private fun historyRow(e: Entry) = UI.card(this).apply {
        val r = UI.row(this@MainActivity)
        r.addView(UI.badge(this@MainActivity, e.verdict, 40).apply {
            (layoutParams as LinearLayout.LayoutParams).marginEnd = dp(14)
        })
        val col = UI.column(this@MainActivity)
        val who = if (e.sender.isBlank()) e.source else "${e.source} · ${if (NumberDb.looksLikeNumber(e.sender)) NumberDb.pretty(e.sender) else e.sender}"
        col.addView(UI.text(this@MainActivity, UI.titleOf(e.verdict), 17f, UI.colorOf(e.verdict), true))
        col.addView(UI.text(this@MainActivity, who, 15f, UI.INK).apply { maxLines = 1 })
        col.addView(UI.text(this@MainActivity, DateUtils.getRelativeTimeSpanString(e.time).toString(), 14f, UI.MUTED))
        r.addView(col, UI.weight())
        addView(r, UI.full())
        setOnClickListener { startActivity(Intent(this@MainActivity, ResultActivity::class.java).putExtra("t", e.time)) }
        UI.pressable(this)
    }

    private fun paste() {
        val cm = getSystemService(ClipboardManager::class.java)
        val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!t.isNullOrBlank()) msgIn.setText(t)
    }

    private fun checkMessage(text: String) {
        if (text.trim().length < 12) {
            msgIn.error = "Scrieți sau lipiți un mesaj mai lung."
            return
        }
        checkBtn.isEnabled = false
        checkBtn.text = "Verific…"
        Checker.check(this, "Verificare", "", text, notify = false) { e ->
            runOnUiThread {
                checkBtn.isEnabled = true
                checkBtn.text = "Verifică mesajul"
                if (e == null) {
                    msgIn.error = "Nu am putut verifica acum. Verificați internetul."
                } else {
                    if (e.verdict == "frauda") Voice.alert(this, "Atenție! Acesta este un mesaj de înșelătorie.", true)
                    startActivity(Intent(this, ResultActivity::class.java).putExtra("t", e.time).putExtra("speak", true))
                }
            }
        }
    }

    private fun lookupNumber() {
        val raw = numIn.text.toString()
        numOut.removeAllViews()
        if (raw.count { it.isDigit() } < 6) {
            numIn.error = "Scrieți numărul de telefon."
            return
        }
        val info = NumberDb.lookup(this, raw)
        numOut.addView(UI.gap(this, 16))
        val r = UI.row(this)
        r.addView(UI.badge(this, info.verdict, 44).apply { (layoutParams as LinearLayout.LayoutParams).marginEnd = dp(12) })
        val title = when (info.verdict) {
            "frauda" -> "Înșelătorie raportată"
            "suspect" -> "Fiți atenți"
            "legitim" -> "Pare în regulă"
            else -> "Număr necunoscut"
        }
        r.addView(UI.text(this, "$title\n${NumberDb.pretty(info.number)}", 18f, UI.colorOf(info.verdict), true), UI.weight())
        numOut.addView(r)
        numOut.addView(UI.gap(this, 8))
        for (s in info.reasons()) numOut.addView(UI.text(this, "•  $s", 16f))
        numOut.addView(UI.gap(this, 12))
        val two = UI.row(this)
        two.addView(UI.button(this, "Raportează", false, UI.RED) {
            NumberDb.report(this, raw, true)
            lookupNumber()
        }, UI.weight().apply { marginEnd = dp(10) })
        two.addView(UI.button(this, "E în regulă", false, UI.GREEN) {
            NumberDb.report(this, raw, false)
            lookupNumber()
        }, UI.weight())
        numOut.addView(two, UI.full())
        UI.enter(numOut)
        if (info.verdict == "frauda") UI.hop(logo)
    }

    private fun handleShare(i: Intent?) {
        if (i?.action != Intent.ACTION_SEND) return
        val t = i.getStringExtra(Intent.EXTRA_TEXT) ?: return
        msgIn.setText(t)
        msgIn.gravity = Gravity.TOP or Gravity.START
        checkMessage(t)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refresh()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        refresh()
    }
}
