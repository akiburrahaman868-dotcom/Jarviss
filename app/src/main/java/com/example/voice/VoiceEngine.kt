package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceEngine"

/**
 * Coordinates real Android SpeechRecognizer (with live partial transcripts and RMS amplitude)
 * and Android TextToSpeech on the main looper for real-time two-way voice conversation.
 */
class VoiceEngine(
    private val context: Context,
    private val onListeningStarted: () -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onRmsLevelChanged: (Float) -> Unit,
    private val onSpeechError: (String, Boolean) -> Unit,
    private val onSpeakingStarted: () -> Unit,
    private val onSpeakingFinished: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isListeningInternal = false
    private var pendingSpeech: Triple<String, String, Pair<Float, Float>>? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { onSpeakingStarted() }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post { onSpeakingFinished() }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post { onSpeakingFinished() }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post { onSpeakingFinished() }
                        }
                    })
                    pendingSpeech?.let { (text, lang, ratePitch) ->
                        pendingSpeech = null
                        speak(text, lang, ratePitch.first, ratePitch.second)
                    }
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context.applicationContext)

    fun startListening(languageCode: String) {
        mainHandler.post {
            stopSpeakingOnly()

            if (!isSpeechRecognitionAvailable()) {
                onSpeechError(
                    "Speech recognition service is unavailable on this device. You can still type in chat or HUD.",
                    false
                )
                return@post
            }

            try {
                destroyRecognizer()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListeningInternal = true
                        onListeningStarted()
                    }

                    override fun onBeginningOfSpeech() {
                        onRmsLevelChanged(0.25f)
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        // Typical rmsdB ranges roughly from -2 to 12 dB
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                        onRmsLevelChanged(normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        isListeningInternal = false
                        onRmsLevelChanged(0f)
                    }

                    override fun onError(error: Int) {
                        isListeningInternal = false
                        onRmsLevelChanged(0f)
                        val isNoSpeechTimeout = error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                            SpeechRecognizer.ERROR_CLIENT -> "Voice cancelled."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network required for speech recognition."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap speak or try again."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Microphone is busy. Please retry."
                            SpeechRecognizer.ERROR_SERVER -> "Speech server unavailable."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                            else -> "Speech recognition error ($error)."
                        }
                        if (error != SpeechRecognizer.ERROR_CLIENT) {
                            onSpeechError(message, isNoSpeechTimeout)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        isListeningInternal = false
                        onRmsLevelChanged(0f)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val transcript = matches?.firstOrNull()?.trim().orEmpty()
                        if (transcript.isNotBlank()) {
                            onFinalResult(transcript)
                        } else {
                            onSpeechError("Didn't catch that. Please try speaking again.", true)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            onPartialResult(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                }

                recognizer.startListening(intent)
            } catch (e: Exception) {
                isListeningInternal = false
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                onSpeechError(e.localizedMessage ?: "Could not start microphone.", false)
            }
        }
    }

    fun speak(
        text: String,
        languageCode: String,
        rate: Float = 0.98f,
        pitch: Float = 1.0f
    ) {
        val cleanText = text.replace("*", "").replace("#", "").trim()
        if (cleanText.isBlank()) {
            onSpeakingFinished()
            return
        }

        mainHandler.post {
            if (!ttsReady) {
                pendingSpeech = Triple(cleanText, languageCode, rate to pitch)
                return@post
            }
            try {
                val engine = tts ?: return@post
                val locale = Locale.forLanguageTag(languageCode)
                val availability = engine.setLanguage(locale)
                if (availability == TextToSpeech.LANG_MISSING_DATA ||
                    availability == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    // Fallback gracefully to base language or English
                    val baseLocale = Locale.forLanguageTag(languageCode.substringBefore("-"))
                    val baseAvail = engine.setLanguage(baseLocale)
                    if (baseAvail == TextToSpeech.LANG_MISSING_DATA ||
                        baseAvail == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine.setLanguage(Locale.US)
                    }
                }
                engine.setSpeechRate(rate.coerceIn(0.6f, 1.6f))
                engine.setPitch(pitch.coerceIn(0.7f, 1.4f))
                val utteranceId = UUID.randomUUID().toString()
                engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            } catch (e: Exception) {
                Log.e(TAG, "TTS speak failed", e)
                onSpeakingFinished()
            }
        }
    }

    fun stopSpeakingOnly() {
        mainHandler.post {
            try {
                tts?.stop()
            } catch (e: Exception) {
                Log.w(TAG, "TTS stop warning", e)
            }
        }
    }

    fun stopAll() {
        mainHandler.post {
            isListeningInternal = false
            onRmsLevelChanged(0f)
            destroyRecognizer()
            try {
                tts?.stop()
            } catch (e: Exception) {
                Log.w(TAG, "TTS stop warning", e)
            }
        }
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "SpeechRecognizer cleanup warning", e)
        } finally {
            speechRecognizer = null
        }
    }

    fun release() {
        mainHandler.post {
            destroyRecognizer()
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (e: Exception) {
                Log.w(TAG, "TTS shutdown warning", e)
            } finally {
                tts = null
                ttsReady = false
            }
        }
    }
}
