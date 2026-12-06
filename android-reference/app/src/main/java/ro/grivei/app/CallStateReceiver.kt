package ro.grivei.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager

class CallStateReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        when (i.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                val raw = i.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: return
                val info = NumberDb.lookup(c, raw)
                if (Store.callNumber(c) == info.number) return
                Store.setCall(c, info.number, info.verdict)
                if (info.verdict != "legitim" && !Setup.screeningOn(c)) Alerts.incoming(c, info)
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                if (Store.callNumber(c) != null) Store.setAnswered(c)
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                Alerts.cancel(c, Alerts.ID_CALL)
                if (RecorderService.running) {
                    c.startService(Intent(c, RecorderService::class.java).setAction(RecorderService.STOP))
                    return
                }
                val num = Store.callNumber(c) ?: return
                val v = Store.callVerdict(c)
                val answered = Store.answered(c)
                Store.clearCall(c)
                if (answered && (v == "frauda" || v == "suspect" || v == "necunoscut")) Alerts.survey(c, num)
            }
        }
    }
}
