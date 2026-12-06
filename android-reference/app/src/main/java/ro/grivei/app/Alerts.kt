package ro.grivei.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

object Alerts {
    const val CH_ALERT = "alerte"
    const val CH_CALL = "apeluri"
    const val CH_REC = "inregistrare"
    const val ID_CALL = 4100
    const val ID_SURVEY = 4200

    private const val ACCENT = 0xFFC2410C.toInt()

    fun channels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_ALERT, "Avertizări", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Mesaje și emailuri suspecte"
            setSound(null, null)
            enableVibration(true)
        })
        nm.createNotificationChannel(NotificationChannel(CH_CALL, "Apeluri", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Apeluri de la numere raportate"
            setSound(null, null)
            enableVibration(true)
        })
        nm.createNotificationChannel(NotificationChannel(CH_REC, "Înregistrare apel", NotificationManager.IMPORTANCE_LOW))
    }

    private fun canPost(c: Context) = Build.VERSION.SDK_INT < 33 ||
        c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun notify(c: Context, id: Int, n: Notification) {
        if (canPost(c)) c.getSystemService(NotificationManager::class.java).notify(id, n)
    }

    private fun activity(c: Context, code: Int, i: Intent) =
        PendingIntent.getActivity(c, code, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun recordAction(c: Context, number: String): Notification.Action {
        val i = Intent(c, RecorderService::class.java).setAction(RecorderService.START).putExtra("num", number)
        val pi = PendingIntent.getForegroundService(c, 31, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Action.Builder(null, "Înregistrează apelul", pi).build()
    }

    fun message(c: Context, e: Entry) {
        val fraud = e.verdict == "frauda"
        val title = if (fraud) "${e.source}: este o înșelătorie" else "${e.source}: fiți atenți"
        val pi = activity(c, (e.time % 100000).toInt(), Intent(c, ResultActivity::class.java).putExtra("t", e.time))
        val n = Notification.Builder(c, CH_ALERT)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(e.explain)
            .setStyle(Notification.BigTextStyle().bigText(e.explain + "\n\n" + e.step))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_RECOMMENDATION)
            .build()
        notify(c, (e.time % 100000).toInt(), n)
        val say = if (fraud) "Atenție! Acest mesaj este o înșelătorie. ${e.step}" else "Atenție, acest mesaj este suspect. ${e.step}"
        Voice.alert(c, say, fraud)
    }

    fun incoming(c: Context, info: NumInfo) {
        val v = info.verdict
        val loud = v == "frauda" || v == "suspect"
        val title = when (v) {
            "frauda" -> "Nu răspundeți: număr raportat"
            "suspect" -> "Apel suspect"
            else -> "Număr necunoscut"
        }
        val text = info.reasons().first()
        val full = Intent(c, CallActivity::class.java).putExtra("num", info.number)
        val b = Notification.Builder(c, if (loud) CH_CALL else CH_REC)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(ACCENT)
            .setContentTitle("$title · ${NumberDb.pretty(info.number)}")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(info.reasons().joinToString("\n")))
            .setContentIntent(activity(c, 30, full))
            .setAutoCancel(true)
            .setTimeoutAfter(5 * 60 * 1000L)
            .addAction(recordAction(c, info.number))
            .setCategory(Notification.CATEGORY_CALL)
        if (loud) b.setFullScreenIntent(activity(c, 29, full), true)
        notify(c, ID_CALL, b.build())
        if (v == "frauda") Voice.alert(c, "Atenție! Acest număr a fost raportat pentru înșelătorie. Nu răspundeți.", true)
        else if (v == "suspect") Voice.alert(c, "Atenție, acest apel este suspect.", false)
    }

    fun survey(c: Context, number: String) {
        val pi = activity(c, 40, Intent(c, ResultActivity::class.java).putExtra("survey", number))
        val n = Notification.Builder(c, CH_CALL)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(ACCENT)
            .setContentTitle("Cum a fost apelul de la ${NumberDb.pretty(number)}?")
            .setContentText("Apăsați aici și spuneți-ne dacă a fost o înșelătorie.")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        notify(c, ID_SURVEY, n)
    }

    fun callResult(c: Context, verdict: String, explain: String, step: String) {
        val pi = activity(c, 41, Intent(c, ResultActivity::class.java).putExtra("call", true))
        val title = when (verdict) {
            "frauda" -> "Apelul a fost o înșelătorie"
            "suspect" -> "Apelul a fost suspect"
            else -> "Apelul pare în regulă"
        }
        val n = Notification.Builder(c, CH_CALL)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(explain)
            .setStyle(Notification.BigTextStyle().bigText("$explain\n\n$step"))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        notify(c, ID_SURVEY, n)
        when (verdict) {
            "frauda" -> Voice.alert(c, "Atenție! Apelul pe care l-ați avut a fost o înșelătorie. $step", true)
            "suspect" -> Voice.alert(c, "Apelul pe care l-ați avut pare suspect. $step", false)
        }
    }

    fun cancel(c: Context, id: Int) = c.getSystemService(NotificationManager::class.java).cancel(id)
}
