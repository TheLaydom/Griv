package ro.grivei.app

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService

class Screening : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        Thread { screen(details) }.start()
    }

    private fun screen(details: Call.Details) {
        val response = CallResponse.Builder()
        val incoming = Build.VERSION.SDK_INT < 29 || details.callDirection == Call.Details.DIRECTION_INCOMING
        val raw = details.handle?.schemeSpecificPart.orEmpty()
        if (incoming && raw.isNotBlank()) {
            val info = NumberDb.lookupOnline(this, raw)
            Store.setCall(this, info.number, info.verdict)
            if (info.verdict == "frauda" && Store.flag(this, "block", false)) {
                response.setDisallowCall(true).setRejectCall(true).setSkipNotification(false)
                Store.addHistory(this, Entry(System.currentTimeMillis(), "Apel blocat", info.number,
                    info.reasons().joinToString(" "), "frauda", info.reasons().first(), "Grivei a respins apelul."))
            } else if (info.verdict != "legitim") {
                Alerts.incoming(this, info)
            }
        }
        respondToCall(details, response.build())
    }
}
