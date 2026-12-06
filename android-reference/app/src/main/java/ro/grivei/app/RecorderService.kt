package ro.grivei.app

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

class RecorderService : Service() {
    companion object {
        const val START = "ro.grivei.START"
        const val STOP = "ro.grivei.STOP"
        @Volatile
        var running = false
        private const val MAX_MS = 15 * 60 * 1000L
    }

    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var number = ""
    private var peak = 0
    private val handler = Handler(Looper.getMainLooper())
    private val pool = Executors.newSingleThreadExecutor()

    private val sampler = object : Runnable {
        override fun run() {
            val r = recorder ?: return
            try {
                peak = maxOf(peak, r.maxAmplitude)
            } catch (e: Exception) {
            }
            handler.postDelayed(this, 500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            finish()
        } else {
            begin(intent?.getStringExtra("num") ?: Store.callNumber(this) ?: "")
        }
        return START_NOT_STICKY
    }

    private fun foreground(text: String) {
        val stop = PendingIntent.getService(this, 2, Intent(this, RecorderService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, Alerts.CH_REC)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Grivei ascultă apelul")
            .setContentText(text)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Oprește", stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(7, n)
    }

    private fun begin(num: String) {
        if (recorder != null) return
        foreground("Puneți telefonul pe difuzor. La final vă spun ce am auzit.")
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return
        }
        number = num
        Alerts.cancel(this, Alerts.ID_CALL)
        try {
            val am = getSystemService(AudioManager::class.java)
            if (am.mode == AudioManager.MODE_IN_CALL && Build.VERSION.SDK_INT < 31) {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = true
            }
        } catch (e: Exception) {
        }
        val f = File(cacheDir, "apel_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else @Suppress("DEPRECATION") MediaRecorder()
        try {
            r.setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioChannels(1)
            r.setAudioSamplingRate(16000)
            r.setAudioEncodingBitRate(32000)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
        } catch (e: Exception) {
            r.release()
            stopSelf()
            return
        }
        recorder = r
        file = f
        peak = 0
        running = true
        handler.postDelayed(sampler, 500)
        handler.postDelayed({ finish() }, MAX_MS)
    }

    private fun finish() {
        handler.removeCallbacksAndMessages(null)
        val r = recorder
        val f = file
        recorder = null
        file = null
        running = false
        if (r == null || f == null) {
            stopSelf()
            return
        }
        try {
            r.stop()
        } catch (e: Exception) {
        }
        r.release()
        Store.clearCall(this)
        val silent = peak < 300
        if (silent || f.length() < 4000) {
            f.delete()
            Store.saveCallResult(this, JSONObject()
                .put("num", number).put("verdict", "necunoscut")
                .put("explicatie", "Telefonul nu ne-a lăsat să auzim apelul.")
                .put("pas", "Data viitoare porniți difuzorul și ajutorul Grivei din setări.")
                .put("transcriere", "").put("fraze", JSONArray()))
            if (number.isNotBlank()) Alerts.survey(this, number)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        foreground("Verific ce s-a spus în apel…")
        pool.execute {
            try {
                val res = Api.analyzeCall(f, number)
                res.put("num", number)
                Store.saveCallResult(this, res)
                val v = res.optString("verdict", "suspect")
                val explain = res.optString("explicatie")
                val step = res.optString("pas")
                Store.addHistory(this, Entry(System.currentTimeMillis(), "Apel", number,
                    res.optString("transcriere"), v, explain, step))
                if (v == "frauda" && number.isNotBlank()) NumberDb.report(this, number, true, res.optString("categorie").ifBlank { null })
                Alerts.callResult(this, v, explain, step)
            } catch (e: Exception) {
                if (number.isNotBlank()) Alerts.survey(this, number)
            } finally {
                f.delete()
                handler.post {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        recorder?.let {
            try {
                it.stop()
            } catch (e: Exception) {
            }
            it.release()
        }
        recorder = null
        running = false
        super.onDestroy()
    }
}
