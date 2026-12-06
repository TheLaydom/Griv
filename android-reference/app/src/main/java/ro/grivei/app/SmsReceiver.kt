package ro.grivei.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.util.concurrent.atomic.AtomicInteger

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!Store.flag(c, "watch_msg", true)) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(i) ?: return
        val groups = msgs.filterNotNull().groupBy { it.originatingAddress ?: "" }
        if (groups.isEmpty()) return
        val pending = goAsync()
        val left = AtomicInteger(groups.size)
        for ((from, parts) in groups) {
            val text = parts.joinToString("") { it.messageBody ?: "" }
            Checker.check(c, "SMS", from, text) {
                if (left.decrementAndGet() == 0) pending.finish()
            }
        }
    }
}
