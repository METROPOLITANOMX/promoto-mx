package com.example.core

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

private const val TAG = "VoiceManager"

class VoiceManager(
    context: Context,
    private val onTranscript: (String, Boolean) -> Unit, // (text, isSingleShotJefa)
    private val onListeningStateChanged: (Boolean) -> Unit,
    private val onVoiceError: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isContinuousEngineer = false
    private var isSingleShotJefa = false
    private var isTtsSpeaking = false

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("es", "ES"))
                isTtsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isTtsSpeaking = true
                        mainHandler.post { pauseListeningInternal() }
                    }

                    override fun onDone(utteranceId: String?) {
                        isTtsSpeaking = false
                        mainHandler.postDelayed({
                            if (isContinuousEngineer && !isSingleShotJefa) {
                                startListeningInternal()
                            }
                        }, 350L)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isTtsSpeaking = false
                        mainHandler.postDelayed({
                            if (isContinuousEngineer && !isSingleShotJefa) {
                                startListeningInternal()
                            }
                        }, 350L)
                    }
                })
            }
        }
    }

    fun startEngineerContinuous() {
        isContinuousEngineer = true
        isSingleShotJefa = false
        if (!isTtsSpeaking) {
            startListeningInternal()
        }
    }

    fun stopEngineerContinuous() {
        isContinuousEngineer = false
        isSingleShotJefa = false
        pauseListeningInternal()
        onListeningStateChanged(false)
    }

    fun triggerJefaSingleShot() {
        val wasContinuous = isContinuousEngineer
        isSingleShotJefa = true
        pauseListeningInternal()
        mainHandler.postDelayed({
            startListeningInternal(restoreContinuousAfter = wasContinuous)
        }, 200L)
    }

    fun speak(text: String) {
        if (!isTtsReady || text.isBlank()) return
        isTtsSpeaking = true
        pauseListeningInternal()
        val params = Bundle()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "mx_v2_tts_${System.currentTimeMillis()}")
    }

    private fun startListeningInternal(restoreContinuousAfter: Boolean = isContinuousEngineer) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                onVoiceError("Reconocimiento de voz no disponible en este dispositivo.")
                onListeningStateChanged(false)
                return@post
            }
            try {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onListeningStateChanged(true)
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        onListeningStateChanged(false)
                    }

                    override fun onError(error: Int) {
                        onListeningStateChanged(false)
                        if (isSingleShotJefa) {
                            isSingleShotJefa = false
                            if (restoreContinuousAfter && !isTtsSpeaking) {
                                mainHandler.postDelayed({ startListeningInternal() }, 500L)
                            }
                            return
                        }
                        // Avoid aggressive beeping loops on silence/no match
                        if (isContinuousEngineer && !isTtsSpeaking &&
                            (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                        ) {
                            mainHandler.postDelayed({
                                if (isContinuousEngineer && !isTtsSpeaking) {
                                    startListeningInternal()
                                }
                            }, 900L)
                        } else if (error != SpeechRecognizer.ERROR_CLIENT && error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                            Log.w(TAG, "SpeechRecognizer error code=$error")
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        onListeningStateChanged(false)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val transcript = matches?.firstOrNull().orEmpty().trim()
                        val wasJefa = isSingleShotJefa
                        if (transcript.isNotEmpty()) {
                            TransponderFeedback.triggerVoiceConfirm()
                            onTranscript(transcript, wasJefa)
                        }
                        if (wasJefa) {
                            isSingleShotJefa = false
                            if (restoreContinuousAfter && !isTtsSpeaking) {
                                mainHandler.postDelayed({ startListeningInternal() }, 700L)
                            }
                        } else if (isContinuousEngineer && !isTtsSpeaking) {
                            mainHandler.postDelayed({
                                if (isContinuousEngineer && !isTtsSpeaking) {
                                    startListeningInternal()
                                }
                            }, 500L)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                onListeningStateChanged(false)
            }
        }
    }

    private fun pauseListeningInternal() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            onListeningStateChanged(false)
        }
    }

    fun release() {
        isContinuousEngineer = false
        isSingleShotJefa = false
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (_: Exception) {
            }
        }
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (_: Exception) {
        }
    }
}
