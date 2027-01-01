package com.xan.aiassist

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.*

class VoiceHelper(private val ctx: Context) {

    private var tts: TextToSpeech? = null
    private var stt: SpeechRecognizer? = null
    private var ttsReady = false

    var onSpeakStart: (() -> Unit)? = null
    var onSpeakEnd: (() -> Unit)? = null

    fun init(onReady: () -> Unit) {
        tts = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("id", "ID"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.US
                }
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { onSpeakStart?.invoke() }
                    override fun onDone(utteranceId: String?) { onSpeakEnd?.invoke() }
                    @Deprecated("") override fun onError(utteranceId: String?) { onSpeakEnd?.invoke() }
                })
                ttsReady = true
                onReady()
            }
        }
    }

    fun speak(text: String) {
        if (!ttsReady) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ai_${System.currentTimeMillis()}")
    }

    fun stopSpeak() { tts?.stop() }

    fun listen(
        onPartial: (String) -> Unit,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopListen()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            onError("Speech recognizer tidak tersedia")
            return
        }
        stt = SpeechRecognizer.createSpeechRecognizer(ctx).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rms: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(e: Int, p: Bundle?) {}
                override fun onError(e: Int) {
                    onError(when (e) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Tidak terdengar, coba lagi"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Timeout"
                        SpeechRecognizer.ERROR_AUDIO -> "Audio error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mic ditolak"
                        else -> "STT error $e"
                    })
                }
                override fun onResults(r: Bundle?) {
                    val list = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    onResult(list?.firstOrNull() ?: "")
                }
                override fun onPartialResults(r: Bundle?) {
                    val list = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    list?.firstOrNull()?.let { onPartial(it) }
                }
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        stt?.startListening(intent)
    }

    fun stopListen() {
        stt?.stopListening()
        stt?.destroy()
        stt = null
    }

    fun destroy() {
        stopListen()
        tts?.shutdown()
    }
}
