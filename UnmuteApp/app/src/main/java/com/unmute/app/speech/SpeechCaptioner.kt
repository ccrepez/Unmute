package com.unmute.app.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class SpeechCaptioner(
    context: Context,
    private val onPartial: (String) -> Unit,
    private val onSentence: (String) -> Unit,
    private val onStatus: (String) -> Unit,
) {
    private val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    private val handler = Handler(Looper.getMainLooper())
    private val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    private var active = false

    init {
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        recognizer.setRecognitionListener(listener())
    }

    fun start() {
        active = true
        recognizer.startListening(intent)
    }

    fun stop() {
        active = false
        handler.removeCallbacksAndMessages(null)
        recognizer.stopListening()
        onStatus("Berhenti")
    }

    fun release() {
        active = false
        handler.removeCallbacksAndMessages(null)
        recognizer.destroy()
    }

    private fun restart(delayMs: Long) {
        if (!active) {
            return
        }
        handler.postDelayed({
            if (active) {
                recognizer.startListening(intent)
            }
        }, delayMs)
    }

    private fun firstResult(bundle: Bundle): String? {
        val results = bundle.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (results == null || results.isEmpty()) {
            return null
        }
        val text = results[0]
        if (text.isBlank()) {
            return null
        }
        return text
    }

    private fun handleError(error: Int) {
        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
            restart(150)
        } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
            active = false
            onStatus("Izin mikrofon belum diberikan")
        } else if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
            onStatus("Internet bermasalah, mencoba lagi...")
            restart(1000)
        } else {
            onStatus("Error $error, mencoba lagi...")
            recognizer.cancel()
            restart(500)
        }
    }

    private fun listener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onStatus("Mendengarkan...")
            }

            override fun onPartialResults(partialResults: Bundle) {
                val text = firstResult(partialResults)
                if (text != null) {
                    onPartial(text)
                }
            }

            override fun onResults(results: Bundle) {
                val text = firstResult(results)
                if (text != null) {
                    onSentence(text)
                }
                restart(150)
            }

            override fun onError(error: Int) {
                handleError(error)
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }
}
