package ro.grivei.app

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotifListener : NotificationListenerService() {
    private val sms = setOf(
        "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms",
        "com.android.messaging", "com.oneplus.mms", "com.miui.mms", "com.xiaomi.mms"
    )
    private val chat = setOf(
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "com.facebook.orca",
        "com.viber.voip", "org.thoughtcrime.securesms"
    )
    private val mail = setOf(
        "com.google.android.gm", "com.google.android.gm.lite", "com.microsoft.office.outlook",
        "com.yahoo.mobile.client.android.mail", "com.samsung.android.email.provider", "ch.protonmail.android"
    )
    private val summary = Regex("""^\d+\s+(mesaje|mesaj|messages|message|new|noi|e-?mailuri)""", RegexOption.IGNORE_CASE)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val pkg = sbn.packageName
        val source = when {
            pkg in sms -> "SMS"
            pkg in mail -> "Email"
            pkg in chat -> if (pkg.startsWith("com.whatsapp")) "WhatsApp" else "Mesaj"
            n.category == Notification.CATEGORY_EMAIL -> "Email"
            n.category == Notification.CATEGORY_MESSAGE -> "Mesaj"
            else -> return
        }
        if (source == "Email" && !Store.flag(this, "watch_mail", true)) return
        if (source != "Email" && !Store.flag(this, "watch_msg", true)) return
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = lastMessage(ex)
            ?: ex.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n")
            ?: ex.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: return
        if (summary.containsMatchIn(body.trim())) return
        val sub = ex.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val text = if (source == "Email" && sub.isNotBlank() && !body.contains(title)) "De la: $title\n$body" else body
        Checker.check(this, source, title, text)
    }

    @Suppress("DEPRECATION")
    private fun lastMessage(ex: Bundle): String? {
        val arr = ex.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return null
        val b = arr.lastOrNull() as? Bundle ?: return null
        return b.getCharSequence("text")?.toString()
    }
}
