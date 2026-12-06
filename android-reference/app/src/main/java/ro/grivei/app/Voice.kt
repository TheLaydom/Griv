package ro.grivei.app

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

object Voice {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null

    fun alert(c: Context, text: String, bark: Boolean) {
        val app = c.applicationContext
        main.post {
            if (bark && Store.flag(app, "bark", true)) {
                val mp = MediaPlayer.create(
                    app, R.raw.bark,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                    0
                )
                if (mp == null) {
                    say(app, text)
                } else {
                    mp.setOnCompletionListener {
                        it.release()
                        say(app, text)
                    }
                    mp.start()
                }
            } else {
                say(app, text)
            }
        }
    }

    fun say(c: Context, text: String) {
        if (text.isBlank() || !Store.flag(c, "voice", true)) return
        val app = c.applicationContext
        main.post {
            tts?.shutdown()
            var engine: TextToSpeech? = null
            engine = TextToSpeech(app) { status ->
                val e = engine ?: return@TextToSpeech
                if (status != TextToSpeech.SUCCESS) {
                    e.shutdown()
                    return@TextToSpeech
                }
                e.language = Locale("ro", "RO")
                e.setSpeechRate(0.9f)
                e.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        main.post { if (tts === e) { e.shutdown(); tts = null } }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        main.post { if (tts === e) { e.shutdown(); tts = null } }
                    }
                })
                e.speak(text, TextToSpeech.QUEUE_FLUSH, null, "grivei")
            }
            tts = engine
        }
    }
}
