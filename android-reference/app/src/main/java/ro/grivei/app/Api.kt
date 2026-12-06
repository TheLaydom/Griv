package ro.grivei.app

import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Api {
    private const val BASE = "https://grivei-api.vercel.app/api/"

    private fun call(path: String, payload: JSONObject?, timeout: Int = 60000): JSONObject {
        val con = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            con.connectTimeout = minOf(timeout, 15000)
            con.readTimeout = timeout
            con.setRequestProperty("Content-Type", "application/json")
            if (payload != null) {
                con.requestMethod = "POST"
                con.doOutput = true
                con.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = con.responseCode
            val stream = if (code in 200..299) con.inputStream else con.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: "{}"
            if (code !in 200..299) throw IOException("HTTP $code")
            return JSONObject(text)
        } finally {
            con.disconnect()
        }
    }

    fun classify(text: String, sender: String): JSONObject =
        call("check", JSONObject().put("text", text).put("sender", sender))

    fun number(raw: String): JSONObject =
        call("number?n=" + URLEncoder.encode(raw, "UTF-8"), null, 3000)

    fun report(raw: String, fraud: Boolean, cat: String?) {
        val o = JSONObject().put("number", raw).put("fraud", fraud)
        if (cat != null) o.put("cat", cat)
        call("report", o, 10000)
    }

    fun analyzeCall(audio: File, number: String): JSONObject {
        val data = Base64.encodeToString(audio.readBytes(), Base64.NO_WRAP)
        return call("call", JSONObject().put("audio", data).put("mime", "audio/mp4").put("number", number), 120000)
    }
}
