package com.xan.aiassist

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.xan.aiassist.databinding.ActivityMainBinding
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var voice: VoiceHelper
    private var brain: PyObject? = null
    private var listening = false

    companion object {
        const val REQ_MIC = 101
        const val TAG = "XanAI"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        // 1) Python + ai_brain — jangan crash kalau gagal
        try {
            if (!Python.isStarted()) {
                Python.start(AndroidPlatform(this))
            }
            brain = Python.getInstance().getModule("ai_brain")
            b.statusText.text = "Python siap."
        } catch (t: Throwable) {
            Log.e(TAG, "Python init failed", t)
            b.statusText.text = "Python gagal: ${t.message}"
            brain = null
        }

        // 2) Voice/TTS — jangan crash kalau service TTS nggak ada
        try {
            voice = VoiceHelper(this)
            voice.onSpeakStart = { runOnUiThread { BotAnim.speaking(b.botAnim) } }
            voice.onSpeakEnd = { runOnUiThread { BotAnim.idle(b.botAnim) } }
            voice.init {
                runOnUiThread {
                    b.statusText.text = "Halo! Tekan tombol, lalu ngomong."
                    try { voice.speak("Halo, saya asisten A I kamu.") } catch (_: Throwable) {}
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Voice init failed", t)
            b.statusText.text = "Voice gagal: ${t.message}"
        }

        b.btnTalk.setOnClickListener { onTalkClick() }
        ensureMic()
    }

    private fun ensureMic() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_MIC && grantResults.isNotEmpty()
            && grantResults[0] != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Mic ditolak — suara tidak bisa dipakai", Toast.LENGTH_LONG).show()
        }
    }

    private fun onTalkClick() {
        if (::voice.isInitialized) {
            if (listening) {
                voice.stopListen()
                listening = false
                b.btnTalk.text = getString(R.string.btn_talk)
                BotAnim.idle(b.botAnim)
                b.statusText.text = getString(R.string.hint_idle)
                return
            }
            try { voice.stopSpeak() } catch (_: Throwable) {}
        }

        listening = true
        b.btnTalk.text = getString(R.string.btn_stop)
        BotAnim.listening(b.botAnim)
        b.statusText.text = "Mendengar…"
        b.partialText.text = ""

        try {
            voice.listen(
                onPartial = { txt -> b.partialText.text = txt },
                onResult = { txt ->
                    listening = false
                    b.btnTalk.text = getString(R.string.btn_talk)
                    b.partialText.text = ""
                    if (txt.isBlank()) {
                        b.statusText.text = "Tidak terdengar, coba lagi."
                        BotAnim.idle(b.botAnim)
                    } else {
                        processCommand(txt)
                    }
                },
                onError = { err ->
                    listening = false
                    b.btnTalk.text = getString(R.string.btn_talk)
                    b.statusText.text = err
                    BotAnim.idle(b.botAnim)
                }
            )
        } catch (t: Throwable) {
            listening = false
            b.statusText.text = "STT error: ${t.message}"
            BotAnim.idle(b.botAnim)
        }
    }

    private fun processCommand(text: String) {
        b.statusText.text = "Memproses: \"$text\""
        BotAnim.speaking(b.botAnim)

        Thread {
            val result = try {
                val py = brain
                if (py == null) {
                    "{\"action\":\"reply\",\"text\":\"Python module tidak tersedia.\"}"
                } else {
                    py.callAttr("handle", text).toString()
                }
            } catch (t: Throwable) {
                Log.e(TAG, "handle() failed", t)
                "{\"action\":\"reply\",\"text\":\"Error: ${t.message}\"}"
            }
            runOnUiThread { handleResult(result) }
        }.start()
    }

    private fun handleResult(result: String) {
        try {
            val cmd = JSONObject(result)
            when (cmd.optString("action")) {
                "open_app" -> {
                    val pkg = cmd.getString("package")
                    val name = cmd.optString("name", pkg)
                    val ok = AppLauncher.launch(this, pkg)
                    val reply = if (ok) "Membuka $name" else "Aplikasi $name tidak ditemukan"
                    b.statusText.text = reply
                    safeSpeak(reply)
                }
                "open_url" -> {
                    val url = cmd.getString("url")
                    AppLauncher.openUrl(this, url)
                    b.statusText.text = "Membuka halaman…"
                    safeSpeak("Membuka halaman")
                }
                "reply" -> {
                    val t = cmd.optString("text", "…")
                    b.resultText.text = t
                    b.statusText.text = "Selesai"
                    safeSpeak(t)
                }
                else -> {
                    b.resultText.text = result
                    safeSpeak(result.take(300))
                }
            }
        } catch (t: Throwable) {
            b.resultText.text = result
            b.statusText.text = "Selesai"
            safeSpeak(result.take(300))
        }
        BotAnim.idle(b.botAnim)
    }

    private fun safeSpeak(text: String) {
        try {
            if (::voice.isInitialized) voice.speak(text)
        } catch (_: Throwable) {}
    }

    override fun onDestroy() {
        try { if (::voice.isInitialized) voice.destroy() } catch (_: Throwable) {}
        super.onDestroy()
    }
}
